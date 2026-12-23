package teddy.director.client.data;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.NotNull;
import teddy.director.Director;
import teddy.director.client.data.track.AbstractTrack;
import teddy.director.client.data.track.TrackRegistry;
import teddy.director.client.utils.Named;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TimelineData extends Named {
    private static final String SAVE_FILE_NAME = "timeline_data.json";
    private static final String SAVE_FOLDER_NAME = "timelines";

    private SceneData parentScene;

    public UUID uuid;
    public List<AbstractTrack<?>> tracks = new ArrayList<>();

    public TimelineData() {
        super("");
    }

    public TimelineData(String name) {
        super(name);

        this.uuid = UUID.randomUUID();
    }

    public void save(Path sceneFolderPath, Gson gson) throws IOException {
        Path timelineFolderPath = getSaveFolderPath(sceneFolderPath, uuid);
        Path saveFile = getSaveFilePath(sceneFolderPath, uuid);

        Files.createDirectories(timelineFolderPath);

        SaveData saveData = new SaveData();
        saveData.name = name;
        saveData.uuid = uuid;

        for (AbstractTrack<?> track : tracks) {
            Path trackFile = timelineFolderPath.resolve(track.getUUID().toString() + ".json");

            JsonObject obj = new JsonObject();
            try {
                obj = TrackRegistry.write(track, gson);
            } catch (Exception e) {
                Director.LOGGER.error("Error while saving track \"{}\"", track.name, e);
            }
            finally {
                Files.writeString(trackFile, gson.toJson(obj));
                saveData.trackUUIDs.add(track.getUUID());
            }
        }

        Files.writeString(saveFile, gson.toJson(saveData));
    }

    public static TimelineData load(Path sceneFolderPath, UUID uuid, Gson gson, @NotNull SceneData parentScene) throws IOException {
        Path timelineFolderPath = getSaveFolderPath(sceneFolderPath, uuid);
        Path saveFile = getSaveFilePath(sceneFolderPath, uuid);
        TimelineData timelineData = new TimelineData();

        try (Reader reader = Files.newBufferedReader(saveFile)) {
            SaveData saveData = gson.fromJson(reader, SaveData.class);
            timelineData.parentScene = parentScene;
            timelineData.uuid = saveData.uuid;
            timelineData.name = saveData.name;

            for (UUID trackUUID : saveData.trackUUIDs) {
                Path trackFile = timelineFolderPath.resolve(trackUUID.toString() + ".json");
                JsonObject obj = JsonParser.parseReader(Files.newBufferedReader(trackFile)).getAsJsonObject();
                AbstractTrack<?> track = TrackRegistry.read(obj, gson, timelineData);

                timelineData.tracks.add(track);
            }
        }

        return timelineData;
    }

    public long getLastKeyframeMs() {
        long longest = 0;
        for (AbstractTrack<?> track : tracks) {
            track.computeLastKeyframeMs();
            if (track.getLastKeyframeMs() > longest)
                longest = track.getLastKeyframeMs();
        }
        return longest;
    }

    private static Path getSaveFolderPath(Path sceneFolderPath, UUID uuid) {
        return sceneFolderPath.resolve(SAVE_FOLDER_NAME).resolve(uuid.toString());
    }

    private static Path getSaveFilePath(Path sceneFolderPath, UUID uuid) {
        return getSaveFolderPath(sceneFolderPath, uuid).resolve(SAVE_FILE_NAME);
    }

    public void setParentScene(SceneData scene) {
        parentScene = scene;
    }

    public SceneData getParentScene() {
        return parentScene;
    }

    static class SaveData {
        String name;
        UUID uuid;
        List<UUID> trackUUIDs = new ArrayList<>();
    }
}
