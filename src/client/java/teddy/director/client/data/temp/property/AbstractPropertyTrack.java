package teddy.director.client.data.temp.property;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import imgui.ImGui;
import teddy.director.client.data.temp.AbstractTracksContainer;
import teddy.director.client.screen.window.timeline.TimelineWindow;

import java.io.*;
import java.util.Base64;
import java.util.TreeMap;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public abstract class AbstractPropertyTrack<T> {
    protected static final long MS_PER_TICK = 1000/20;

    protected AbstractTracksContainer parentContainer;
    private TrackType type;
    private final TreeMap<Long, Keyframe> keyframes = new TreeMap<>();
    private UpdateFunction<T> updateFunction = null;

    protected AbstractPropertyTrack(TrackType type) {
        this.type = type;
    }

    public JsonObject save(Gson gson) throws IOException {
        JsonObject obj = new JsonObject();
        obj.addProperty("type_name", type.name());
        obj.addProperty("num_keyframes", keyframes.size());

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(bytes)))) {
            for (Keyframe kf : keyframes.values())
                saveKeyframe(kf, out);
        }

        obj.addProperty("keyframesB64", Base64.getEncoder().encodeToString(bytes.toByteArray()));

        return obj;
    }

    public void load(JsonObject obj, Gson gson) throws IOException {
        String typeName = obj.has("type_name") ? obj.get("type_name").getAsString() : TrackType.POSITION.name();
        type = TrackType.valueOf(typeName);

        keyframes.clear();

        int numKeyframes = obj.has("num_keyframes") ? obj.get("num_keyframes").getAsInt() : 0;
        if (numKeyframes == 0)
            return;

        String keyframesB64 = obj.has("keyframesB64") ? obj.get("keyframesB64").getAsString() : "";
        byte[] b64 = Base64.getDecoder().decode(keyframesB64);
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(new ByteArrayInputStream(b64))))) {
            for (int i = 0; i < numKeyframes; i++) {
                Keyframe kf = loadKeyframe(in);
                keyframes.put(kf.ms, kf);
            }
        }
    }

    protected abstract void saveKeyframe(Keyframe kf, DataOutputStream out) throws IOException;
    protected abstract Keyframe loadKeyframe(DataInputStream in) throws IOException;

    public void drawKeyframeWindow(long kfMs) {
        ImGui.begin("Edit Keyframe");

        long[] ptr = new long[]{ kfMs };
        ImGui.dragScalar("Millisecond", ptr, 20, 0, Integer.MAX_VALUE);

        if (ptr[0] != kfMs)
            moveKeyframe(kfMs, ptr[0]);

        drawKeyframeWindowCustom(getKeyframes().get(kfMs));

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

    public abstract void drawKeyframeWindowCustom(Keyframe kf);

    public AbstractPropertyTrack<T> setUpdateFunction(UpdateFunction<T> updateFunction) {
       this.updateFunction = updateFunction;
       return this;
    }

    public AbstractPropertyTrack<T> setParentContainer(AbstractTracksContainer parentContainer) {
        this.parentContainer = parentContainer;
        return this;
    }

    public void callUpdateFunction(long ms) {
        if (updateFunction == null) return;
        updateFunction.update(ms, this);
    }

    protected boolean shouldSnapToTicks() {
        return false;
    }

    public TreeMap<Long, Keyframe> getKeyframes() {
        return keyframes;
    }

    public TrackType getType() {
        return type;
    }

    public class Keyframe {
        public long ms;
        public T value;

        public Keyframe() {}

        public Keyframe(long ms, T value) {
            this.ms = ms;
            this.value = value;
        }
    }

    @FunctionalInterface
    public interface UpdateFunction<T> {
        void update(long ms, AbstractPropertyTrack<T> track);
    }
}
