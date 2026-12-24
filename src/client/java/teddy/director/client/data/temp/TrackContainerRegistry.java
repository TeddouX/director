package teddy.director.client.data.temp;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import teddy.director.client.data.TimelineData;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TrackContainerRegistry {
    private static final Map<String, TrackContainerFactory> TYPES = new HashMap<>();
    private static List<String> ALL_IDS = new ArrayList<>();

    public static void register(String id, TrackContainerFactory factory) {
        TYPES.put(id, factory);
    }

    public static JsonObject write(AbstractTracksContainer container, Gson gson) throws IOException {
        JsonObject obj = new JsonObject();
        obj.addProperty("type", container.getID());
        container.save(obj, gson);

        return obj;
    }

    public static AbstractTracksContainer read(JsonObject obj, Gson gson, TimelineData parentTimeline) throws IOException {
        String id = obj.get("type").getAsString();
        TrackContainerFactory factory = getTrackFactory(id);
        AbstractTracksContainer track = factory.create(parentTimeline);

        track.load(obj, gson);

        return track;
    }

    public static TrackContainerFactory getTrackFactory(String name) throws IOException {
        TrackContainerFactory factory = TYPES.get(name);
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
    public interface TrackContainerFactory {
        AbstractTracksContainer create(TimelineData parentTimeline);
    }

    static {
        register(CameraTracksContainer.ID, CameraTracksContainer::new);

        registrationFinished();
    }
}
