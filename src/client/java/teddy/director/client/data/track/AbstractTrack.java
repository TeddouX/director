package teddy.director.client.data.track;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import imgui.ImGui;
import imgui.ImVec4;
import imgui.type.ImBoolean;
import imgui.type.ImString;
import org.jspecify.annotations.Nullable;
import teddy.director.client.utils.Named;
import teddy.director.client.utils.imgui.ImGuiColors;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

public abstract class AbstractTrack<T extends AbstractKeyframe> extends Named {
    private int keyframeColor = ImGuiColors.randomLightColor();
    private UUID uuid = UUID.randomUUID();
    private long lastKeyframeMs = 0;
    private final ImBoolean windowOpen = new ImBoolean(false);

    private TreeMap<Long, T> keyframes = new TreeMap<>();

    private final ImString trackNameImString = new ImString();

    public AbstractTrack() {
        super("");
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

    public abstract T createKeyframe(long ms);

    public final void addKeyframe(long ms, T kf) {
        getKeyframes().put(ms, kf);
        kf.setParentTrack(this);

        if (ms > lastKeyframeMs)
            lastKeyframeMs = ms;
    }

    public final void deleteKeyframe(AbstractKeyframe kf) {
        getKeyframes().remove(kf.ms);
    }

    public TreeMap<Long, T> getKeyframes() {
        return keyframes;
    }

    public final void moveKeyframe(long fromMs, long toMs) {
        if (fromMs == toMs) return;

        T kf = getKeyframes().remove(fromMs);
        if (kf == null) return;

        T toKf = getKeyframes().get(toMs);
        if (toKf != null)
            toMs = toMs > fromMs
                    ? toMs + 1  // Moving from left to right
                    : toMs - 1; // Moving from right to left

        kf.ms = toMs;
        getKeyframes().put(toMs, kf);
    }

    public final void computeLastKeyframeMs() {
        long last = 0;
        for (T kf : getKeyframes().values())
            if (kf.ms > last)
                last = kf.ms;
        lastKeyframeMs = last;
    }

    protected final @Nullable KeyframePair<T> getKeyframesAround(long ms) {
        if (getKeyframes().isEmpty())
            return null;

        Map.Entry<Long, T> lower  = getKeyframes().floorEntry(ms);
        Map.Entry<Long, T> higher = getKeyframes().ceilingEntry(ms);

        if (lower == null && higher == null)
            return null;

        if (lower == null) lower = higher;
        if (higher == null) higher = lower;

        return new KeyframePair<>(lower.getValue(), higher.getValue());
    }

    protected final float getLerpCoeff(KeyframePair<T> keyframes, long curr) {
        T before = keyframes.before();
        T after = keyframes.after();

        long dBefAf = after.ms - before.ms;
        long dBefCurr = curr - before.ms;

        float x = dBefAf == 0 ? 0f : (float) dBefCurr / dBefAf;
        return Math.clamp(x, 0f, 1f);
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

    public int getKeyframeColor() {
        return keyframeColor;
    }

    public long getLastKeyframeMs() {
        return lastKeyframeMs;
    }

    public UUID getUUID() {
        return uuid;
    }
}

