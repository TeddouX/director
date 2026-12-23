package teddy.director.client.data.track;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import imgui.ImGui;
import imgui.ImVec4;
import imgui.type.ImBoolean;
import imgui.type.ImString;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import teddy.director.client.data.SceneData;
import teddy.director.client.data.TimelineData;
import teddy.director.client.screen.window.timeline.TimelineWindow;
import teddy.director.client.utils.Named;
import teddy.director.client.utils.imgui.ImGuiColors;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

public abstract class AbstractTrack<T extends AbstractKeyframe> extends Named {
    protected static final long MS_PER_TICK = 1000/20;
    protected static final float SECOND_PER_TICK = 1f/20;

    private int keyframeColor = ImGuiColors.randomLightColor();
    private UUID uuid = UUID.randomUUID();
    protected long lastKeyframeMs = 0;
    private final ImBoolean windowOpen = new ImBoolean(false);
    private final TimelineData parentTimeline;

    private TreeMap<Long, T> keyframes = new TreeMap<>();

    private final ImString trackNameImString = new ImString();

    public AbstractTrack(TimelineData parentTimeline) {
        super("");
        this.parentTimeline = parentTimeline;
    }

    public abstract String getTypeID();

    public void save(JsonObject obj, Gson gson) {
        obj.addProperty("uuid", uuid.toString());
        obj.addProperty("name", name);
        obj.addProperty("last_kf_ms", lastKeyframeMs);
        obj.addProperty("kf_color", keyframeColor);
        obj.add("keyframes", gson.toJsonTree(keyframes));
    }

    public void load(JsonObject obj, Gson gson) {
        this.uuid = obj.has("uuid") ? UUID.fromString(obj.get("uuid").getAsString()) : UUID.randomUUID();
        this.name = obj.has("name") ? obj.get("name").getAsString() : "Unnamed Track";
        this.lastKeyframeMs = obj.has("last_kf_ms") ? obj.get("last_kf_ms").getAsLong() : 0;
        this.keyframeColor = obj.has("kf_color") ? obj.get("kf_color").getAsInt() : 0xFFFFFFFF;

        Type kfClass = ((ParameterizedType) getClass().getGenericSuperclass()).getActualTypeArguments()[0];
        Type keyframesTy = TypeToken
                .getParameterized(TreeMap.class, Long.class, kfClass)
                .getType();

        JsonElement kfElement = obj.get("keyframes");
        if (kfElement != null) {
            this.keyframes = gson.fromJson(kfElement, keyframesTy);
            for (T kf : keyframes.values()) {
                kf.setParentTrack(this);
                kf.updateInputs();
            }
        }
    }

    public abstract void update(long ms);

    public abstract @NonNull T createKeyframe(long ms);

    public boolean isInvalid() {
        return false;
    }

    public String getInvalidReason() {
        return "";
    }

    public final void addKeyframe(long ms, T kf) {
        getKeyframes().put(ms, kf);
        computeLastKeyframeMs();
    }

    public final void deleteKeyframe(AbstractKeyframe kf) {
        getKeyframes().remove(kf.ms);
    }

    public TreeMap<Long, T> getKeyframes() {
        return keyframes;
    }

    public long moveKeyframe(long fromMs, long toMs) {
        T kf = getKeyframes().get(fromMs);
        if (kf == null) return -1;

        boolean snapToTicks = kf.snapToTicks();
        if (snapToTicks) {
            long remainder = Math.floorMod(toMs, MS_PER_TICK);
            toMs = remainder > MS_PER_TICK / 2
                    ? toMs - remainder + MS_PER_TICK
                    : toMs - remainder;
        }

        if (fromMs == toMs) return -1;

        getKeyframes().remove(fromMs);
        if (getKeyframes().containsKey(toMs)) {
            long off = snapToTicks ? MS_PER_TICK : 1;
            toMs = toMs > fromMs
                    ? toMs + off  // Moving from left to right
                    : toMs - off; // Moving from right to left
        }

        kf.ms = toMs;
        getKeyframes().put(toMs, kf);

        update(TimelineWindow.playhead.getMs());

        return toMs;
    }

    public void computeLastKeyframeMs() {
        long last = 0;
        for (T kf : getKeyframes().values()) {
            long ms = kf.getDurationMs() <= 0 ? kf.ms : kf.getEndMs();
            if (ms > last)
                last = ms;
        }
        lastKeyframeMs = last;
    }

    protected final @Nullable KeyframePair<T> getKeyframesAround(long ms) {
        Map.Entry<Long, T> lower  = getKeyframes().floorEntry(ms);
        Map.Entry<Long, T> higher = getKeyframes().ceilingEntry(ms);

        if (lower == null && higher == null) return null;

        return new KeyframePair<>(
                lower == null ? null : lower.getValue(),
                higher == null ? null : higher.getValue()
        );
    }

    protected final @Nullable KeyframePair<T> getKeyframesAroundNoNulls(long ms) {
        Map.Entry<Long, T> lower  = getKeyframes().floorEntry(ms);
        Map.Entry<Long, T> higher = getKeyframes().ceilingEntry(ms);

        if (lower == null && higher == null) return null;

        return new KeyframePair<>(
                lower == null ? higher.getValue() : lower.getValue(),
                higher == null ? lower.getValue() : higher.getValue()
        );
    }

    protected final @Nullable T getKeyframeBeforeOrAt(long ms) {
        Map.Entry<Long, T> lower = getKeyframes().floorEntry(ms);
        if (lower == null) return null;
        return lower.getValue();
    }

    protected final float getLerpCoeff(T before, T after, long curr) {
        long dBefAf = after.ms - before.ms;
        long dBefCurr = curr - before.ms;

        float x = dBefAf == 0 ? 1f : (float) dBefCurr / dBefAf;
        return Math.clamp(x, 0f, 1f);
    }

    protected static int msToTick(long ms) {
        return (int)(ms / MS_PER_TICK);
    }

    public void openEditWindow() {
        windowOpen.set(true);
        trackNameImString.set(name);
    }

    public boolean isEditWindowOpen() {
        return windowOpen.get();
    }

    public final void drawEditWindow() {
        if (!windowOpen.get()) return;

        ImGui.begin("Edit Track: \"%s\"###%s".formatted(name, uuid.toString()), windowOpen);

        ImGui.separatorText("Track Info");
        ImGui.inputText("Name", trackNameImString);
        name = trackNameImString.get();

        ImGui.text("Type: %s".formatted(getTypeID()));
        ImGui.text("UUID: %s".formatted(uuid.toString()));

        ImGui.separatorText("Keyframes");

        ImVec4 colVec = ImGui.colorConvertU32ToFloat4(keyframeColor);
        float[] colFloats = new float[]{ colVec.x, colVec.y, colVec.z };
        ImGui.colorEdit3("Keyframe color", colFloats);
        keyframeColor = ImGui.colorConvertFloat4ToU32(colFloats[0], colFloats[1], colFloats[2], 1);

        drawEditWindowContents();

        ImGui.end();
    }

    public void drawEditWindowContents() {}

    public final int getKeyframeColor() {
        return keyframeColor;
    }

    public final long getLastKeyframeMs() {
        return lastKeyframeMs;
    }

    public final UUID getUUID() {
        return uuid;
    }

    public TimelineData getParentTimeline() {
        return parentTimeline;
    }

    public SceneData getParentScene() {
        return getParentTimeline().getParentScene();
    }
}

