package teddy.director.client.data;

import com.google.gson.Gson;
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
    public Map<UUID, BakedPlayerPathData> bakedPlayerPaths = new LinkedHashMap<>();
    public Map<UUID, BakedBlockStateData> bakedBlockStateChanges = new LinkedHashMap<>();

    public SceneData() {
        super("");
    }

    public SceneData(String name) {
        super(name);
        this.uuid = UUID.randomUUID();
    }

    public void save(Path saveDir, Gson gson) throws IOException {
        Path folderPath = saveDir.resolve(uuid.toString());
        Path saveFilePath = folderPath.resolve(SAVE_FILE_NAME);

        Files.createDirectories(folderPath);

        SaveData saveData = new SaveData();
        saveData.name = name;
        saveData.uuid = uuid;
        saveData.dummies = dummies;
        saveData.camera = camera;

        for (TimelineData timelineData : timelines) {
            timelineData.save(folderPath, gson);
            saveData.timelines.add(new SaveData.TinyTimelineData(timelineData.name, timelineData.uuid));
        }

        for (BakedPlayerPathData playerPath : bakedPlayerPaths.values()) {
            playerPath.save(folderPath, gson);
            saveData.playerPaths.add(new SaveData.TinyPlayerPathData(playerPath.name, playerPath.uuid));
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

            for (SaveData.TinyTimelineData tinyTimelineData : saveData.timelines) {
                TimelineData timelineData = TimelineData.load(sceneFolderPath, tinyTimelineData.uuid, gson);
                sceneData.timelines.add(timelineData);
            }

            for (SaveData.TinyPlayerPathData tiny : saveData.playerPaths) {
                BakedPlayerPathData pathData = BakedPlayerPathData.load(sceneFolderPath, tiny.uuid, gson);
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

    public void addPlayerPath(BakedPlayerPathData path) {
        bakedPlayerPaths.put(path.uuid, path);
    }

    public List<BakedPlayerPathData> getOrderedPaths() {
        return new ArrayList<>(bakedPlayerPaths.values());
    }

    static class SaveData {
        record TinyTimelineData(String name, UUID uuid) {}
        record TinyPlayerPathData(String name, UUID uuid) {}

        String name;
        UUID uuid;
        Map<UUID, DummyData> dummies = new HashMap<>();
        List<TinyTimelineData> timelines = new ArrayList<>();
        List<TinyPlayerPathData> playerPaths = new ArrayList<>();
        CameraData camera;
    }
}
