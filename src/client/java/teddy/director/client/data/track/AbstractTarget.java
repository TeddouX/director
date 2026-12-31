package teddy.director.client.data.track;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import imgui.ImGui;
import imgui.type.ImBoolean;
import net.minecraft.world.phys.Vec3;
import teddy.director.client.data.SceneData;
import teddy.director.client.data.TimelineData;
import teddy.director.client.data.track.property.AbstractPropertyTrack;
import teddy.director.client.data.track.property.TrackType;
import teddy.director.client.rendering.Rotation2D;
import teddy.director.client.screen.window.timeline.TimelineWindow;
import teddy.director.client.utils.Named;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

public abstract class AbstractTarget extends Named {
    protected final ImBoolean editWindowOpen = new ImBoolean(false);
    private UUID uuid = UUID.randomUUID();
    private final TimelineData parentTimeline;
    private final List<AbstractPropertyTrack<?>> propertyTracks;

    public AbstractTarget(TimelineData parentTimeline) {
        super("Unnamed");

        this.propertyTracks = initProperties();
        this.parentTimeline = parentTimeline;
    }

    public abstract String getID();

    protected abstract List<AbstractPropertyTrack<?>> initProperties();

    public boolean isValid() {
        return true;
    }

    public String getInvalidReason() {
        return "No reason";
    }

    public void openEditWindow() {
        editWindowOpen.set(true);
    }

    public void drawEditWindow() {
        if (!hasEditWindow()) return;
        if (!editWindowOpen.get()) return;

        ImGui.begin("Edit \"%s\"###%s".formatted(name, getUUID().toString()), editWindowOpen);
        drawEditWindowContents();
        ImGui.end();
    }

    protected void drawEditWindowContents() {}

    public boolean hasEditWindow() {
        return false;
    }

    public void save(JsonObject obj, Gson gson) throws IOException {
        obj.addProperty("uuid", uuid.toString());
        obj.addProperty("name", name);

        JsonArray propArray = new JsonArray();
        for (AbstractPropertyTrack<?> propertyTrack : propertyTracks) {
            JsonObject trackObj = propertyTrack.save(gson);
            trackObj.addProperty("type", propertyTrack.getType().ordinal());
            propArray.add(trackObj);
        }

        obj.add("prop_tracks", propArray);
    }

    public void load(JsonObject obj, Gson gson) throws IOException {
        if (obj.has("uuid")) uuid = UUID.fromString(obj.get("uuid").getAsString());
        if (obj.has("name")) name = obj.get("name").getAsString();

        JsonArray propArray = obj.getAsJsonArray("prop_tracks");
        for (int i = 0; i < propArray.size(); i++) {
            JsonObject trackObj = propArray.get(i).getAsJsonObject();
            TrackType trackType = TrackType.values()[trackObj.get("type").getAsInt()];

            for (AbstractPropertyTrack<?> track : propertyTracks) {
                if (track.getType() == trackType)
                    propertyTracks.get(i).load(trackObj, gson);
            }
        }
    }

    public void update(long ms) {
        for (AbstractPropertyTrack<?> track : propertyTracks) {
            if (track.isUsed())
                track.callUpdateFunction(ms);
        }
    }

    public long getLastKeyframeMs() {
        long last = 0;
        for (AbstractPropertyTrack<?> propertyTrack : propertyTracks) {
            long lastKfMs = propertyTrack.getLastKeyframeMs();
            if (lastKfMs > last)
                last = lastKfMs;
        }
        return last;
    }

    static protected double getEaseCoeff(long currMs, AbstractPropertyTrack<?>.Keyframe before, AbstractPropertyTrack<?>.Keyframe after) {
        if (before == after) return 1;

        double x = (double) (currMs - before.ms) / (after.ms - before.ms);
        return Math.clamp(x, 0, 1);
    }

    protected void refreshScene(long ms) {
        TimelineWindow.playhead.setMs(ms);
        for (AbstractPropertyTrack<?> track : propertyTracks.reversed())
            track.callUpdateFunction(ms);
    }

    protected static int msToTick(long ms) {
        return (int) (((float) ms / 1000) * 20);
    }

    public UUID getUUID() {
        return uuid;
    }

    public List<AbstractPropertyTrack<?>> getTracks() {
        return propertyTracks;
    }

    public TimelineData parentTimeline() {
        return parentTimeline;
    }

    public SceneData parentScene() {
        return parentTimeline().parentScene();
    }

    @SuppressWarnings("unchecked")
    protected static <T> T ease(long ms, AbstractPropertyTrack<T>.KeyframePair keyframes) {
        AbstractPropertyTrack<T>.Keyframe before = keyframes.getBefore();
        AbstractPropertyTrack<T>.Keyframe after = keyframes.getAfter();

        if (before.value instanceof Float beforeF) {
            float afterF = (float) after.value;
            return (T) Float.valueOf((float) before.easing.apply(
                    getEaseCoeff(ms, before, after),
                    before.easingParam1, before.easingParam2,
                    beforeF, afterF
            ));
        }
        else if (before.value instanceof Integer beforeI) {
            int afterI = (int) after.value;
            return (T) Integer.valueOf((int) before.easing.apply(
                    getEaseCoeff(ms, before, after),
                    before.easingParam1, before.easingParam2,
                    beforeI, afterI
            ));
        }
        else if (before.value instanceof Vec3 beforeV3) {
            Vec3 afterV3 = (Vec3) after.value;
            return (T) before.easing.apply(
                    getEaseCoeff(ms, before, after),
                    before.easingParam1, before.easingParam2,
                    beforeV3, afterV3
            );
        }
        else if (before.value instanceof Rotation2D beforeR2D) {
            Rotation2D afterR2D = (Rotation2D) after.value;
            return (T) before.easing.apply(
                    getEaseCoeff(ms, before, after),
                    before.easingParam1, before.easingParam2,
                    beforeR2D, afterR2D
            );
        }

        throw new IllegalStateException("Unsupported keyframe by AbstractTarget.ease, value: " + before.value);
    }
}
