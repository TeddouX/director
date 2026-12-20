package teddy.director.client.data.track;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class TrackRegistry {
    private static final Map<String, Supplier<? extends AbstractTrack<?>>> TYPES = new HashMap<>();
    private static List<String> ALL_IDS = new ArrayList<>();

    public static void register(String id, Supplier<? extends AbstractTrack<?>> factory) {
        TYPES.put(id, factory);
    }

    public static JsonObject write(AbstractTrack<?> track, Gson gson) {
        JsonObject obj = new JsonObject();
        obj.addProperty("type", track.getTypeID());
        track.save(obj, gson);

        return obj;
    }

    public static AbstractTrack<?> read(JsonObject obj, Gson gson) {
        String id = obj.get("type").getAsString();
        Supplier<? extends AbstractTrack<?>> factory = getTrackFactory(id);
        AbstractTrack<?> track = factory.get();

        track.load(obj, gson);

        return track;
    }

    public static Supplier<? extends AbstractTrack<?>> getTrackFactory(String name) {
        Supplier<? extends AbstractTrack<?>> factory = TYPES.get(name);
        if (factory == null)
            throw new JsonParseException("Unknown track type: " + name);

        return factory;
    }

    public static List<String> getAllTrackTypeIDs() {
        return ALL_IDS;
    }

    private static void registrationFinished() {
        ALL_IDS = new ArrayList<>(TYPES.keySet());
    }

    static {
        register(DummyModelPartPosTrack.TYPE_ID, DummyModelPartPosTrack::new);
        register(DummyModelPartRotTrack.TYPE_ID, DummyModelPartRotTrack::new);
        register(CameraPositionTrack.TYPE_ID, CameraPositionTrack::new);
        register(CameraRotationTrack.TYPE_ID, CameraRotationTrack::new);
        register(PlayerPathTrack.TYPE_ID, PlayerPathTrack::new);
        register(SavedBlockChangesTrack.TYPE_ID, SavedBlockChangesTrack::new);

        registrationFinished();
    }
}
