package teddy.director.client.data.track;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import teddy.director.client.data.TimelineData;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TargetRegistry {
    private static final Map<String, TargetFactory> TYPES = new HashMap<>();
    private static List<String> ALL_IDS = new ArrayList<>();

    public static void register(String id, TargetFactory factory) {
        TYPES.put(id, factory);
    }

    public static JsonObject write(AbstractTarget container, Gson gson) throws IOException {
        JsonObject obj = new JsonObject();
        obj.addProperty("type", container.getID());
        container.save(obj, gson);

        return obj;
    }

    public static AbstractTarget read(JsonObject obj, Gson gson, TimelineData parentTimeline) throws IOException {
        String id = obj.get("type").getAsString();
        TargetFactory factory = getTrackFactory(id);
        AbstractTarget track = factory.create(parentTimeline);

        track.load(obj, gson);

        return track;
    }

    public static TargetFactory getTrackFactory(String name) throws IOException {
        TargetFactory factory = TYPES.get(name);
        if (factory == null)
            throw new IOException("Unknown track type: " + name);

        return factory;
    }

    public static List<String> getAllTargetTypeIDs() {
        return ALL_IDS;
    }

    private static void registrationFinished() {
        ALL_IDS = new ArrayList<>(TYPES.keySet());
    }

    @FunctionalInterface
    public interface TargetFactory {
        AbstractTarget create(TimelineData parentTimeline);
    }

    static {
        register(CameraTarget.ID, CameraTarget::new);
        register(DummyModelPartTarget.ID, DummyModelPartTarget::new);
        register(DummyTarget.ID, DummyTarget::new);
        register(BlockStateTarget.ID, BlockStateTarget::new);
        register(SoundTarget.ID, SoundTarget::new);
        register(SceneEnvironmentTarget.ID, SceneEnvironmentTarget::new);

        registrationFinished();
    }
}
