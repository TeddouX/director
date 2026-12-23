package teddy.director.client.data.track;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import teddy.director.client.data.TimelineData;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TrackRegistry {
    private static final Map<String, TrackFactory> TYPES = new HashMap<>();
    private static List<String> ALL_IDS = new ArrayList<>();

    public static void register(String id, TrackFactory factory) {
        TYPES.put(id, factory);
    }

    public static JsonObject write(AbstractTrack<?> track, Gson gson) {
        JsonObject obj = new JsonObject();
        obj.addProperty("type", track.getTypeID());
        track.save(obj, gson);

        return obj;
    }

    public static AbstractTrack<?> read(JsonObject obj, Gson gson, TimelineData parentTimeline) throws IOException {
        String id = obj.get("type").getAsString();
        TrackFactory factory = getTrackFactory(id);
        AbstractTrack<?> track = factory.create(parentTimeline);

        track.load(obj, gson);

        return track;
    }

    public static TrackFactory getTrackFactory(String name) throws IOException {
        TrackFactory factory = TYPES.get(name);
        if (factory == null)
            throw new IOException("Unknown track type: " + name);

        return factory;
    }

    public static List<String> getAllTrackTypeIDs() {
        return ALL_IDS;
    }

    private static void registrationFinished() {
        ALL_IDS = new ArrayList<>(TYPES.keySet());
    }

    @FunctionalInterface
    public interface TrackFactory {
        AbstractTrack<?> create(TimelineData parentTimeline);
    }

    static {
        register(DummyModelPartPosTrack.TYPE_ID, DummyModelPartPosTrack::new);
        register(DummyModelPartRotTrack.TYPE_ID, DummyModelPartRotTrack::new);
        register(CameraPositionTrack.TYPE_ID, CameraPositionTrack::new);
        register(CameraRotationTrack.TYPE_ID, CameraRotationTrack::new);
        register(PlayerPathTrack.TYPE_ID, PlayerPathTrack::new);
        register(BlockStateTrack.TYPE_ID, BlockStateTrack::new);
        register(DummyPositionTrack.TYPE_ID, DummyPositionTrack::new);

        registrationFinished();
    }
}
