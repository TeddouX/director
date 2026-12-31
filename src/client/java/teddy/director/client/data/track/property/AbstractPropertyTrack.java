package teddy.director.client.data.track.property;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import imgui.ImDrawList;
import imgui.ImGui;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiWindowFlags;
import imgui.type.ImBoolean;
import org.jspecify.annotations.Nullable;
import teddy.director.client.data.Easing;
import teddy.director.client.data.SceneData;
import teddy.director.client.data.track.AbstractTarget;
import teddy.director.client.screen.window.timeline.TimelineWindow;
import teddy.director.client.utils.imgui.FilteredCombo;

import java.io.*;
import java.util.*;
import java.util.function.Supplier;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public abstract class AbstractPropertyTrack<T> {
    // Incremented each time an abstract property track changes something in its format
    public static final int VERSION = 1;

    protected static final long MS_PER_TICK = 1000/20;

    private static final FilteredCombo easingSelectCombo = new FilteredCombo("Easing", "Select an easing...");
    private final ImBoolean keyframeWindowOpen = new ImBoolean(false);
    protected final AbstractTarget parentTarget;
    private final TrackType type;
    private final TreeMap<Long, Keyframe> keyframes = new TreeMap<>();
    private final UpdateFunc<T> updateFunc;
    protected @Nullable AdditionalDrawFunc<T> additionalDrawFunc;

    private boolean used = false;

    private Supplier<T> defaultValSupplier;
    private boolean shouldSnapToTicks = false;

    public AbstractPropertyTrack(
            TrackType type,
            AbstractTarget parentTarget,
            UpdateFunc<T> updateFunc,
            @Nullable AdditionalDrawFunc<T> additionalDrawFunc,
            Supplier<T> defaultValSupplier
    ) {
        this.type = type;
        this.parentTarget = parentTarget;
        this.updateFunc = updateFunc;
        this.additionalDrawFunc = additionalDrawFunc;
        this.defaultValSupplier = defaultValSupplier;
    }

    public JsonObject save(Gson gson) throws IOException {
        JsonObject obj = new JsonObject();
        obj.addProperty("version", VERSION);
        obj.addProperty("used", used);
        obj.addProperty("num_keyframes", keyframes.size());

        if (keyframes.isEmpty())
            return obj;

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(bytes)))) {
            saveAdditional(out);

            for (Keyframe kf : keyframes.values()) {
                out.writeLong(kf.ms);
                out.writeByte(kf.easing.ordinal());

                if (kf.easing.isParameterized1()) {
                    out.writeFloat(kf.easingParam1);
                }
                else if (kf.easing.isParameterized2()) {
                    out.writeFloat(kf.easingParam1);
                    out.writeFloat(kf.easingParam2);
                }

                saveValue(kf.value, out);
            }
        }

        obj.addProperty("keyframesB64", Base64.getEncoder().encodeToString(bytes.toByteArray()));

        return obj;
    }

    public void load(JsonObject obj, Gson gson) throws IOException {
        keyframes.clear();

        int version = obj.has("version") ? obj.get("version").getAsInt() : VERSION;
        used = obj.has("used") ? obj.get("used").getAsBoolean() : false;
        setUsed(used);

        int numKeyframes = obj.has("num_keyframes") ? obj.get("num_keyframes").getAsInt() : 0;
        if (numKeyframes == 0)
            return;

        String keyframesB64 = obj.has("keyframesB64") ? obj.get("keyframesB64").getAsString() : "";
        byte[] b64 = Base64.getDecoder().decode(keyframesB64);
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(new ByteArrayInputStream(b64))))) {
            loadAdditional(in);

            for (int i = 0; i < numKeyframes; i++) {
                long kfMs = in.readLong();

                Easing easing = Easing.values()[in.readByte()];
                float easingParam1 = Easing.getDefaultParam1Value(easing);
                float easingParam2 = Easing.getDefaultParam2Value(easing);

                if (easing.isParameterized1()) {
                    easingParam1 = in.readFloat();
                }
                else if (easing.isParameterized2()) {
                    easingParam1 = in.readFloat();
                    easingParam2 = in.readFloat();
                }

                Keyframe kf = new Keyframe(kfMs, easing, loadValue(in, version));
                kf.easingParam1 = easingParam1;
                kf.easingParam2 = easingParam2;

                keyframes.put(kfMs, kf);
            }
        }
    }

    public AbstractPropertyTrack<T> defaultValSupplier(Supplier<T> f) {
        defaultValSupplier = f;
        return this;
    }

    public AbstractPropertyTrack<T> shouldSnapToTicks(boolean b) {
        shouldSnapToTicks = b;
        return this;
    }

    protected abstract void saveValue(T value, DataOutputStream out) throws IOException;

    protected abstract T loadValue(DataInputStream in, int inVersion) throws IOException;

    protected void saveAdditional(DataOutputStream out) throws IOException { }

    protected void loadAdditional(DataInputStream in) throws IOException { }

    protected Keyframe createKeyframe(long ms) {
        return new Keyframe(ms, Easing.DEFAULT, defaultValSupplier.get());
    }

    public boolean keyframesHaveDuration() {
        return false;
    }

    public long getKeyframeDurationMs(AbstractPropertyTrack<?>.Keyframe kf) {
        return -1;
    }

    public boolean keyframesHaveEasing() {
        return false;
    }

    public void createAndAddKeyframe(long ms) {
        Keyframe kf = createKeyframe(ms);
        addKeyframe(kf);
    }

    protected void addKeyframe(Keyframe kf) {
        keyframes.put(kf.ms, kf);
    }

    public void deleteKeyframe(AbstractPropertyTrack<?>.Keyframe kf) {
        keyframes.remove(kf.ms);
    }

    public boolean canCreateKeyframes() {
        return true;
    }

    public boolean canMoveKeyframes() {
        return true;
    }

    public void setUsed(boolean b) {
        used = b;
    }

    public boolean isUsed() {
        return used;
    }

    public void openKeyframeWindow(AbstractPropertyTrack<?>.Keyframe kf) {
        keyframeWindowOpen.set(true);
        easingSelectCombo.setSelectedItemIdx(kf.easing.ordinal());
    }

    public void drawKeyframeWindow(long kfMs) {
        if (!keyframeWindowOpen.get()) return;

        Keyframe kf = getKeyframes().get(kfMs);
        if (kf == null) {
            return;
        }

        ImGui.begin("Edit Keyframe", keyframeWindowOpen, ImGuiWindowFlags.NoFocusOnAppearing);

        ImGui.separatorText("Edit Keyframe");

        long[] pKfMs = new long[]{ kfMs };
        boolean dirty = false;
        if (ImGui.dragScalar("Millisecond", pKfMs, shouldSnapToTicks ? 1000f/20 : 20f, 0, Integer.MAX_VALUE)) {
            kfMs = moveKeyframe(kfMs, pKfMs[0]);
            dirty = true;
        }

        if (keyframesHaveEasing()) {
            ImGui.separatorText("Easing");
            Easing[] easings = Easing.values();
            int selected = easingSelectCombo.draw(easings.length, i -> easings[i].getName());
            if (selected >= 0) {
                kf.easing = easings[selected];
                kf.easingParam1 = Easing.getDefaultParam1Value(kf.easing);
                kf.easingParam2 = Easing.getDefaultParam2Value(kf.easing);
            }

            if (kf.easing.isParameterized() && ImGui.treeNode("Parameters")) {
                if (ImGui.button("Reset###1")) kf.easingParam1 = Easing.getDefaultParam1Value(kf.easing);
                ImGui.sameLine();

                float[] pParam1 = new float[]{ kf.easingParam1 };
                ImGui.dragFloat(Easing.getParam1Name(kf.easing), pParam1, 0.001f);
                kf.easingParam1 = pParam1[0];

                if (kf.easing.isParameterized2()) {
                    if (ImGui.button("Reset###2")) kf.easingParam2 = Easing.getDefaultParam2Value(kf.easing);
                    ImGui.sameLine();

                    float[] pParam2 = new float[]{ kf.easingParam2 };
                    ImGui.dragFloat(Easing.getParam2Name(kf.easing), pParam2, 0.001f);
                    kf.easingParam2 = pParam2[0];
                }

                ImGui.treePop();
            }

            if (ImGui.treeNode("Easing function preview")) {
                final int precision = 100;
                float[] values = new float[precision];

                final float plotHeight = 100f;
                float maxY = 1f;
                float minY = 0f;

                Easing.EasingFunc1 func1 = kf.easing.getFunc1();
                Easing.EasingFunc2 func2 = kf.easing.getFunc2();

                for (int i = 0; i < values.length; i++) {
                    float v = 0f;
                    if (func1 != null)
                        v = (float) func1.apply((float) i / precision, kf.easingParam1);
                    else if (func2 != null)
                        v = (float) func2.apply((float) i / precision, kf.easingParam1, kf.easingParam2);

                    maxY = Math.max(v, maxY);
                    minY = Math.min(v, minY);

                    values[i] = v;
                }

                ImDrawList dl = ImGui.getWindowDrawList();
                float x = ImGui.getCursorScreenPosX();
                float y = ImGui.getCursorScreenPosY();
                float width = ImGui.calcItemWidth();

                // Background
                dl.addRectFilled(x, y, x + width, y + plotHeight, ImGui.getColorU32(ImGuiCol.FrameBg), ImGui.getStyle().getFrameRounding());

                float padY = ImGui.getStyle().getFramePaddingY();
                float plotTop = y + padY;
                float plotBottom = y + plotHeight - padY;

                boolean drawTopLineInfo = false;
                boolean drawBottomLineInfo = false;

                // y = 0 line
                if (minY < 0f) {
                    float t = (0f - minY) / (maxY - minY);
                    float zeroY = plotBottom - t * (plotBottom - plotTop);

                    dl.addLine(x, zeroY, x + width, zeroY, ImGui.getColorU32(ImGuiCol.TextDisabled));

                    drawBottomLineInfo = true;
                }

                // y = 1 line
                if (maxY > 1f) {
                    float t = (1f - minY) / (maxY - minY);
                    float oneY = plotBottom - t * (plotBottom - plotTop);

                    dl.addLine(x, oneY, x + width, oneY, ImGui.getColorU32(ImGuiCol.TextDisabled));

                    drawTopLineInfo = true;
                }

                ImGui.pushStyleColor(ImGuiCol.PlotLines, 0xFFFFFFFF);
                ImGui.pushStyleColor(ImGuiCol.FrameBg, 0);
                ImGui.plotLines("###plot_easing_func", values, values.length, 0, "", minY, maxY, 0, plotHeight);
                ImGui.popStyleColor();
                ImGui.popStyleColor();

                if (drawTopLineInfo && drawBottomLineInfo)  ImGui.textDisabled("The top line is y = 1 and the bottom one is y = 0");
                else if (drawTopLineInfo)                   ImGui.textDisabled("The line is y = 1");
                else if (drawBottomLineInfo)                ImGui.textDisabled("The line is y = 0");

                ImGui.treePop();
            }
        }

        String name = getType().getName();
        ImGui.separatorText("Edit %s".formatted(name));

        dirty |= drawKeyframeValueEdit(kf);

        if (additionalDrawFunc != null) {
            dirty |= additionalDrawFunc.draw(kf, this);
        }

        if (dirty) callUpdateFunction(kfMs);

        ImGui.end();
    }

    public long moveKeyframe(long fromMs, long toMs) {
        Keyframe kf = getKeyframes().get(fromMs);
        if (kf == null) return -1;

        if (shouldSnapToTicks) {
            long remainder = Math.floorMod(toMs, MS_PER_TICK);
            toMs = remainder > MS_PER_TICK / 2
                    ? toMs - remainder + MS_PER_TICK
                    : toMs - remainder;
        }

        if (fromMs == toMs) return -1;

        getKeyframes().remove(fromMs);
        if (getKeyframes().containsKey(toMs)) {
            long off = shouldSnapToTicks ? MS_PER_TICK : 1;
            toMs = toMs > fromMs
                    ? toMs + off  // Moving from left to right
                    : toMs - off; // Moving from right to left
        }

        kf.ms = toMs;
        getKeyframes().put(toMs, kf);

        callUpdateFunction(TimelineWindow.playhead.getMs());

        return toMs;
    }

    public @Nullable KeyframePair getKeyframesAround(long ms) {
        Map.Entry<Long, Keyframe> lower  = getKeyframes().floorEntry(ms);
        Map.Entry<Long, Keyframe> higher = getKeyframes().ceilingEntry(ms);

        if (lower == null && higher == null) return null;
        else return new KeyframePair(
                lower == null ? higher.getValue() : lower.getValue(),
                higher == null ? lower.getValue() : higher.getValue()
        );
    }

    public final @Nullable Keyframe getKeyframeBeforeOrAt(long ms) {
        Map.Entry<Long, Keyframe> lower = getKeyframes().floorEntry(ms);
        if (lower == null) return null;
        return lower.getValue();
    }

    public long getLastKeyframeMs() {
        if (keyframes.isEmpty()) return 0;

        Keyframe lastKf = keyframes.lastEntry().getValue();
        return keyframesHaveDuration() ? lastKf.ms + getKeyframeDurationMs(lastKf) : lastKf.ms;
    }

    protected boolean drawKeyframeValueEdit(Keyframe kf) {
        return false;
    }

    public void callUpdateFunction(long ms) {
        if (updateFunc == null) return;
        updateFunc.update(ms, this);
    }

    public TreeMap<Long, Keyframe> getKeyframes() {
        return keyframes;
    }

    public List<Keyframe> getAllKeyframes() {
        return new ArrayList<>(keyframes.values());
    }

    public TrackType getType() {
        return type;
    }

    public AbstractTarget parentTarget() {
        return parentTarget;
    }

    public SceneData parentScene() {
        return parentTarget().parentScene();
    }

    public class Keyframe {
        public long ms;

        public Easing easing;
        public float easingParam1;
        public float easingParam2;

        public T value;

        @SuppressWarnings("unused") // It is used by GSON
        public Keyframe() {}

        public Keyframe(long ms, Easing easing, T value) {
            this.ms = ms;
            this.easing = easing;
            this.value = value;
        }

        public int getTick() {
            return (int)((float) ms / 1000 * 20);
        }
    }

    public class KeyframePair {
        private final Keyframe before;
        private final Keyframe after;

        public KeyframePair(Keyframe left, Keyframe right) {
            this.before = left;
            this.after = right;
        }

        public Keyframe getBefore() {
            return before;
        }

        public Keyframe getAfter() {
            return after;
        }
    }

    @FunctionalInterface
    public interface UpdateFunc<T> {
        void update(long ms, AbstractPropertyTrack<T> track);
    }

    @FunctionalInterface
    public interface AdditionalDrawFunc<T> {
        boolean draw(AbstractPropertyTrack<T>.Keyframe kf, AbstractPropertyTrack<T> track);
    }
}
