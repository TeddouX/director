package teddy.director.client.data;

import com.google.gson.*;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import teddy.director.Director;
import teddy.director.client.DirectorClient;
import teddy.director.client.recording.SceneRecorder;
import teddy.director.client.screen.window.LogsWindow;
import teddy.director.client.utils.Named;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

public class MovieData extends Named {
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(Vec3.class, (JsonSerializer<Vec3>) (v, _, _) -> {
                JsonObject o = new JsonObject();
                o.addProperty("x", v.x);
                o.addProperty("y", v.y);
                o.addProperty("z", v.z);

                return o;
            })
            .registerTypeAdapter(Vec3.class, (JsonDeserializer<Vec3>) (json, _, _) -> {
                JsonObject o = json.getAsJsonObject();

                return new Vec3(
                        o.get("x").getAsDouble(),
                        o.get("y").getAsDouble(),
                        o.get("z").getAsDouble()
                );
            })
            .registerTypeAdapter(BlockState.class, (JsonSerializer<BlockState>)(bs, _, _) -> {
                JsonObject o = new JsonObject();
                o.addProperty("str", BlockStateParser.serialize(bs));

                return o;
            })
            .registerTypeAdapter(BlockState.class, (JsonDeserializer<BlockState>) (json, _, _) -> {
                JsonObject o = json.getAsJsonObject();

                String blockStateStr = o.get("str").getAsString();
                try {
                    return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, blockStateStr, false).blockState();
                } catch (CommandSyntaxException e) {
                    LogsWindow.addLog(LogsWindow.Level.WARN, "Failed to load block state: %s".formatted(blockStateStr));
                    return Blocks.AIR.defaultBlockState();
                }
            })
            .create();

    private static final String MOVIE_DATA_SAVE_FILE_NAME = "movie_data.json";
    private static final String MOVIE_SAVE_DIR_NAME = "movies";

    private static List<SaveData> CACHED_SAVE_DATA = new ArrayList<>();

    public UUID uuid;
    public List<SceneData> scenes = new ArrayList<>();
    public Map<UUID, SkinData> skins = new LinkedHashMap<>();
    public SceneRecorder.Settings recordingSettings = new SceneRecorder.Settings(defaultExportFolder());

    public MovieData() {
        super("");
    }

    public MovieData(String name) {
        super(name);

        this.uuid = UUID.randomUUID();
    }

    private static Path rootSaveDir() {
        return DirectorClient.rootDir().resolve(MOVIE_SAVE_DIR_NAME);
    }

    public void save() throws IOException {
        Path movieSaveDir = rootSaveDir().resolve(uuid.toString());
        Files.createDirectories(movieSaveDir);

        clearDir(movieSaveDir);

        Path movieDataSaveFile = movieSaveDir.resolve(MOVIE_DATA_SAVE_FILE_NAME);

        SaveData saveData = new SaveData();
        saveData.name = name;
        saveData.uuid = uuid;
        saveData.recordingSettings = recordingSettings;
        saveData.skins = skins;

        for (SceneData sceneData : scenes) {
            try {
                sceneData.save(movieSaveDir, GSON);
            } catch (Exception e) {
                Director.LOGGER.error("Error while saving scene \"{}\"", sceneData.name, e);
            }
            finally {
                SaveData.TinySceneData tinySceneData = new SaveData.TinySceneData();
                tinySceneData.name = sceneData.name;
                tinySceneData.uuid = sceneData.uuid;

                saveData.scenes.add(tinySceneData);
            }
        }

        Files.writeString(movieDataSaveFile, GSON.toJson(saveData));
    }

    public static MovieData load(UUID movieUUID) throws IOException {
        Path saveDir = rootSaveDir().resolve(movieUUID.toString());
        Path movieDataSaveFile = saveDir.resolve(MOVIE_DATA_SAVE_FILE_NAME);
        SaveData saveData = loadSaveData(movieDataSaveFile);

        MovieData movieData = new MovieData();
        movieData.uuid = saveData.uuid;
        movieData.name = saveData.name;
        movieData.skins = saveData.skins;
        movieData.recordingSettings = saveData.recordingSettings;

        for (SaveData.TinySceneData tinySceneData : saveData.scenes) {
            SceneData sceneData = SceneData.load(saveDir, tinySceneData.uuid, GSON);
            movieData.scenes.add(sceneData);
        }

        Director.LOGGER.info("Loaded movie \"{}\"", movieData.name);

        return movieData;
    }

    public static List<SaveData> listAllSavedMovies(boolean refreshCache) {
        if (!refreshCache && !CACHED_SAVE_DATA.isEmpty())
            return CACHED_SAVE_DATA;

        List<SaveData> saveData = new ArrayList<>();

        File[] movieDirs = rootSaveDir().toFile().listFiles((file, _) -> file.isDirectory());
        if (movieDirs == null)
            return saveData;

        for (File movieDir : movieDirs) {
            Path movieSaveFile = movieDir.toPath().resolve(MOVIE_DATA_SAVE_FILE_NAME);

            try {
                saveData.add(loadSaveData(movieSaveFile));
            }
            catch (IOException _) {}
        }

        CACHED_SAVE_DATA = saveData;
        return CACHED_SAVE_DATA;
    }

    private static SaveData loadSaveData(Path movieDataSaveFile) throws IOException {
        try (Reader reader = Files.newBufferedReader(movieDataSaveFile)) {
            return GSON.fromJson(reader, SaveData.class);
        }
    }

    private static void clearDir(Path dir) throws IOException {
        try (Stream<Path> paths = Files.walk(dir)) {
            paths.sorted(Comparator.reverseOrder())
                    .filter(p -> !p.equals(dir))
                    .forEach(p -> {
                        try {
                            Files.delete(p);
                        } catch (IOException e) {
                            throw new UncheckedIOException(e);
                        }
                    });
        }
    }

    public static String defaultExportFolder() {
        return DirectorClient.rootDir()
                .resolve("renders")
                .toString();
    }

    public List<SkinData> getOrderedSkins() {
        return new ArrayList<>(skins.values());
    }

    public long getTotalLengthMs() {
        long res = 0;
        for (SceneData scene : scenes)
            res += scene.getLastKeyframeMs();
        return res;
    }

    public static class SaveData {
        public static class TinySceneData {
            public String name;
            public UUID uuid;
        }

        public String name;
        public UUID uuid;
        public List<TinySceneData> scenes = new ArrayList<>();
        public Map<UUID, SkinData> skins = new HashMap<>();
        public SceneRecorder.Settings recordingSettings = new SceneRecorder.Settings();
    }
}
