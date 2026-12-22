package teddy.director.client.data;

import com.google.gson.Gson;
import teddy.director.Director;
import teddy.director.client.utils.Named;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class SceneData extends Named {
    private static final String SAVE_FILE_NAME = "scene_data.json";

    public UUID uuid;
    public List<TimelineData> timelines = new ArrayList<>();
    public Map<UUID, DummyData> dummies = new HashMap<>();
    public CameraData camera = new CameraData();
    public Map<UUID, PlayerPathData> bakedPlayerPaths = new LinkedHashMap<>();

    public SceneData() {
        super("");
    }

    public SceneData(String name) {
        super(name);
        this.uuid = UUID.randomUUID();
    }

    public void save(Path movieSaveDir, Gson gson) throws IOException {
        Path saveDirPath = movieSaveDir.resolve(uuid.toString());
        Path saveFilePath = saveDirPath.resolve(SAVE_FILE_NAME);

        Files.createDirectories(saveDirPath);

        SaveData saveData = new SaveData();
        saveData.name = name;
        saveData.uuid = uuid;
        saveData.dummies = dummies;
        saveData.camera = camera;

        for (TimelineData timelineData : timelines) {
            try {
                timelineData.save(saveDirPath, gson);
            } catch (Exception e) {
                Director.LOGGER.error("Error while saving timeline \"{}\"", timelineData.name, e);
            }
            finally {
                saveData.timelines.add(new SaveData.TinyIdentifier(timelineData.name, timelineData.uuid));
            }
        }

        for (PlayerPathData playerPath : bakedPlayerPaths.values()) {
            try {
                playerPath.save(saveDirPath, gson);
            } catch (Exception e) {
                Director.LOGGER.error("Error while saving player path \"{}\": {}", playerPath.name, e.toString());
            }
            finally {
                saveData.playerPaths.add(new SaveData.TinyIdentifier(playerPath.name, playerPath.uuid));
            }
        }

        Files.writeString(saveFilePath, gson.toJson(saveData));
    }

    public static SceneData load(Path saveDir, UUID uuid, Gson gson) throws IOException {
        Path sceneFolderPath = saveDir.resolve(uuid.toString());
        Path saveFilePath = sceneFolderPath.resolve(SAVE_FILE_NAME);
        SceneData sceneData = new SceneData();

        try (Reader reader = Files.newBufferedReader(saveFilePath)) {
            SaveData saveData = gson.fromJson(reader, SaveData.class);
            sceneData.uuid = uuid;
            sceneData.name = saveData.name;
            sceneData.dummies = saveData.dummies;
            sceneData.camera = saveData.camera;

            for (SaveData.TinyIdentifier tinyTimelineData : saveData.timelines) {
                TimelineData timelineData = TimelineData.load(sceneFolderPath, tinyTimelineData.uuid, gson);
                timelineData.setParentScene(sceneData);

                sceneData.timelines.add(timelineData);
            }

            for (SaveData.TinyIdentifier tiny : saveData.playerPaths) {
                PlayerPathData pathData = PlayerPathData.load(sceneFolderPath, tiny.uuid, gson);
                sceneData.bakedPlayerPaths.put(pathData.uuid, pathData);
            }
        }

        return sceneData;
    }

    public long getLastKeyframeMs() {
        long longest = 0;
        for (TimelineData timeline : timelines) {
            long timelineLast = timeline.getLastKeyframeMs();
            if (timelineLast > longest)
                longest = timelineLast;
        }
        return longest;
    }

    public void addPlayerPath(PlayerPathData path) {
        bakedPlayerPaths.put(path.uuid, path);
    }

    public List<PlayerPathData> getOrderedPaths() {
        return new ArrayList<>(bakedPlayerPaths.values());
    }

    static class SaveData {
        record TinyIdentifier(String name, UUID uuid) {}

        String name;
        UUID uuid;
        Map<UUID, DummyData> dummies = new HashMap<>();
        List<TinyIdentifier> timelines = new ArrayList<>();
        List<TinyIdentifier> playerPaths = new ArrayList<>();
        CameraData camera;
    }
}
