package teddy.director.client.data.track.property;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import imgui.ImGui;
import imgui.flag.ImGuiWindowFlags;
import imgui.type.ImBoolean;
import org.jspecify.annotations.Nullable;
import teddy.director.client.data.track.AbstractTarget;
import teddy.director.client.screen.window.timeline.TimelineWindow;

import java.io.*;
import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public abstract class AbstractPropertyTrack<T> {
    protected static final long MS_PER_TICK = 1000/20;

    private final ImBoolean keyframeWindowOpen = new ImBoolean(false);
    protected final AbstractTarget parentContainer;
    private final TrackType type;
    private final TreeMap<Long, Keyframe> keyframes = new TreeMap<>();
    private final UpdateFunction<T> updateFunction;
    private final Function<Keyframe, Boolean> additionalDraw;
    private Supplier<T> defaultValSupplier;
    public boolean used = false;

    protected AbstractPropertyTrack(
            TrackType type,
            AbstractTarget parentContainer,
            UpdateFunction<T> updateFunction,
            Function<Keyframe, Boolean> additionalDraw,
            Supplier<T> defaultValSupplier
    ) {
        this.type = type;
        this.parentContainer = parentContainer;
        this.updateFunction = updateFunction;
        this.additionalDraw = additionalDraw;
        this.defaultValSupplier = defaultValSupplier;
    }

    public JsonObject save(Gson gson) throws IOException {
        JsonObject obj = new JsonObject();
        obj.addProperty("used", used);
        obj.addProperty("num_keyframes", keyframes.size());

        if (keyframes.isEmpty())
            return obj;

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(bytes)))) {
            for (Keyframe kf : keyframes.values()) {
                out.writeLong(kf.ms);
                saveKeyframe(kf, out);
            }
        }

        obj.addProperty("keyframesB64", Base64.getEncoder().encodeToString(bytes.toByteArray()));

        return obj;
    }

    public void load(JsonObject obj, Gson gson) throws IOException {
        keyframes.clear();

        used = obj.has("used") ? obj.get("used").getAsBoolean() : false;

        int numKeyframes = obj.has("num_keyframes") ? obj.get("num_keyframes").getAsInt() : 0;
        if (numKeyframes == 0)
            return;

        String keyframesB64 = obj.has("keyframesB64") ? obj.get("keyframesB64").getAsString() : "";
        byte[] b64 = Base64.getDecoder().decode(keyframesB64);
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(new ByteArrayInputStream(b64))))) {
            for (int i = 0; i < numKeyframes; i++) {
                long kfMs = in.readLong();
                Keyframe kf = loadKeyframe(kfMs, in);
                keyframes.put(kf.ms, kf);
            }
        }
    }

    public AbstractPropertyTrack<T> defaultValSupplier(Supplier<T> f) {
        defaultValSupplier = f;
        return this;
    }

    protected abstract void saveKeyframe(Keyframe kf, DataOutputStream out) throws IOException;

    protected abstract Keyframe loadKeyframe(long kfMs, DataInputStream in) throws IOException;

    protected Keyframe createKeyframe(long ms) {
        return new Keyframe(ms, defaultValSupplier.get());
    }

    public boolean keyframeHasDuration() {
        return false;
    }

    public long getKeyframeDurationMs(AbstractPropertyTrack<?>.Keyframe kf) {
        return -1;
    }

    public void createAndAddKeyframe(long ms) {
        Keyframe kf = createKeyframe(ms);
        keyframes.put(kf.ms, kf);
    }

    public void deleteKeyframe(AbstractPropertyTrack<?>.Keyframe kf) {
        keyframes.remove(kf.ms);
    }

    public void openKeyframeWindow() {
        keyframeWindowOpen.set(true);
    }

    public void drawKeyframeWindow(long kfMs) {
        if (!keyframeWindowOpen.get()) return;

        ImGui.begin("Edit Keyframe", keyframeWindowOpen, ImGuiWindowFlags.NoFocusOnAppearing);

        ImGui.separatorText("Edit Keyframe");

        long[] pKfMs = new long[]{ kfMs };
        boolean dirty = false;
        if (ImGui.dragScalar("Millisecond", pKfMs, 20, 0, Integer.MAX_VALUE)) {
            kfMs = moveKeyframe(kfMs, pKfMs[0]);
            dirty = true;
        }

        Keyframe kf = getKeyframes().get(kfMs);
        String name = getType().getName();
        ImGui.separatorText("Edit %s".formatted(name));

        drawKeyframeEditData(kf);

        ImGui.separator();
        dirty |= additionalDraw.apply(kf);

        if (dirty) callUpdateFunction(kfMs);

        ImGui.end();
    }

    public long moveKeyframe(long fromMs, long toMs) {
        Keyframe kf = getKeyframes().get(fromMs);
        if (kf == null) return -1;

        if (shouldSnapToTicks()) {
            long remainder = Math.floorMod(toMs, MS_PER_TICK);
            toMs = remainder > MS_PER_TICK / 2
                    ? toMs - remainder + MS_PER_TICK
                    : toMs - remainder;
        }

        if (fromMs == toMs) return -1;

        getKeyframes().remove(fromMs);
        if (getKeyframes().containsKey(toMs)) {
            long off = shouldSnapToTicks() ? MS_PER_TICK : 1;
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

    public long getLastKeyframeMs() {
        if (keyframes.isEmpty()) return 0;
        else return keyframes.lastKey();
    }

    protected abstract void drawKeyframeEditData(Keyframe kf);

    public void callUpdateFunction(long ms) {
        if (updateFunction == null) return;
        updateFunction.update(ms, this);
    }

    public boolean shouldSnapToTicks() {
        return false;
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

    public class Keyframe {
        public long ms;
        public T value;

        @SuppressWarnings("unused") // It is used by GSON
        public Keyframe() {}

        public Keyframe(long ms, T value) {
            this.ms = ms;
            this.value = value;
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
    public interface UpdateFunction<T> {
        void update(long ms, AbstractPropertyTrack<T> track);
    }
}
