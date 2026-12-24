package teddy.director.client.data.temp;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import imgui.ImGui;

import java.util.TreeMap;

public abstract class AbstractPropertyTrack<T> {
    private final TrackType type;
    private final TreeMap<Long, Keyframe> keyframes = new TreeMap<>();
    private UpdateFunction<T> updateFunction;

    protected AbstractPropertyTrack(TrackType type) {
        this.type = type;
    }

    public void save(JsonObject obj, Gson gson) {

    }

    public void load(JsonObject obj, Gson gson) {

    }

    protected abstract void saveKeyframe(Keyframe kf);
    protected abstract Keyframe loadKeyframe();

    public TreeMap<Long, Keyframe> getKeyframes() {
        return keyframes;
    }

    public TrackType getType() {
        return type;
    }

    public void drawKeyframeWindow(long kfMs) {
        ImGui.begin("Keyframe Window");
        drawKeyframeWindowCustom(getKeyframes().get(kfMs));
        ImGui.end();
    }

    public abstract void drawKeyframeWindowCustom(Keyframe kf);

    public AbstractPropertyTrack<T> setUpdateFunction(UpdateFunction<T> updateFunction) {
       this.updateFunction = updateFunction;
       return this;
    }

    public void callUpdateFunction(long ms) {
        updateFunction.update(ms, this);
    }

    public class Keyframe {
        public long ms;
        public T value;
    }

    @FunctionalInterface
    public interface UpdateFunction<T> {
        void update(long ms, AbstractPropertyTrack<T> track);
    }
}
