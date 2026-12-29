package teddy.director.client.data;

import com.google.gson.Gson;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import teddy.director.client.data.sound.SoundRecordingData;
import teddy.director.client.entity.DirectorLivingEntity;
import teddy.director.client.mixin.access.LivingEntityAccessor;
import teddy.director.client.utils.Compression;

import java.io.IOException;
import java.io.Reader;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

public class PlayerPathData {
    private static final int PATH_DATA_VERSION = 0;
    private static final String SAVE_FOLDER_NAME = "baked_player_paths";

    public @Nullable BlockChangesData blockChangesData = null;
    public @Nullable SoundRecordingData soundRecordingData = null;
    public List<Tick> ticks = new ArrayList<>();
    public String name = "Unnamed";
    public UUID uuid = UUID.randomUUID();

    public PlayerPathData() {}

    public PlayerPathData(String name) {
        this.name = name;
    }

    public int lengthTicks() {
        return ticks.size();
    }

    public void savePlayerTransform(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) return;

        ticks.add(new Tick(
                player.position(),
                player.getXRot(),
                player.yBodyRot,
                player.yHeadRot,
                ((LivingEntityAccessor)player).director$getCurrentSwingDuration(),
                player.isCrouching(), ((DirectorLivingEntity) player).director$swungThisTick()
        ));
    }

    public boolean isEmpty() {
        return ticks.isEmpty();
    }

    public void save(Path sceneFolderPath, Gson gson) throws IOException {
        Files.createDirectories(getSaveFolderPath(sceneFolderPath));

        SaveData saveData = new SaveData();
        saveData.version = PATH_DATA_VERSION;
        saveData.name = name;
        saveData.uuid = uuid;
        saveData.numPositions = ticks.size();

        byte[] compressedTickBytes = Compression.compress(ticksToBytes(ticks));
        saveData.positionsB64 = Base64.getEncoder().encodeToString(compressedTickBytes);

        if (blockChangesData != null) saveData.blockChangesDataB64 = blockChangesData.save();
        if (soundRecordingData != null) saveData.soundsDataB64 = soundRecordingData.save();

        Files.writeString(getSaveFilePath(sceneFolderPath, uuid), gson.toJson(saveData));
    }

    public static PlayerPathData load(Path sceneFolderPath, UUID uuid, Gson gson) throws IOException {
        PlayerPathData data = new PlayerPathData();
        Path saveFilePath = getSaveFilePath(sceneFolderPath, uuid);

        try (Reader reader = Files.newBufferedReader(saveFilePath)) {
            SaveData saveData = gson.fromJson(reader, SaveData.class);
            data.uuid = saveData.uuid;
            data.name = saveData.name;

            String base64 = saveData.positionsB64;
            byte[] compressed = Base64.getDecoder().decode(base64);
            ByteBuffer decompressed = ByteBuffer.wrap(Compression.decompress(compressed));
            data.ticks = ticksFromBytes(decompressed, saveData.numPositions, saveData.version);

            if (saveData.blockChangesDataB64 != null && !saveData.blockChangesDataB64.isEmpty())
                data.blockChangesData = BlockChangesData.load(saveData.blockChangesDataB64);

            if (saveData.soundsDataB64 != null && !saveData.soundsDataB64.isEmpty())
                data.soundRecordingData = SoundRecordingData.load(saveData.soundsDataB64);
        }

        return data;
    }

    private static byte[] ticksToBytes(List<Tick> ticks) {
        ByteBuffer buf = ByteBuffer.allocate(ticks.size() * Tick.SIZE);
        for (Tick tick : ticks)
            tick.write(buf);
        return buf.array();
    }

    private static List<Tick> ticksFromBytes(ByteBuffer buf, int numTicks, int version) {
        List<Tick> ticks = new ArrayList<>();
        for (int i = 0; i < numTicks; i++) {
            if (buf.remaining() < Tick.SIZE)
                break;

            ticks.add(Tick.fromBytes(buf, version));
        }

        return ticks;
    }

    private static String getSaveFileName(UUID uuid) {
        return uuid.toString() + ".json";
    }

    private static Path getSaveFolderPath(Path sceneFolderPath) {
        return sceneFolderPath.resolve(SAVE_FOLDER_NAME);
    }

    private static Path getSaveFilePath(Path sceneFolderPath, UUID uuid) {
        return getSaveFolderPath(sceneFolderPath).resolve(getSaveFileName(uuid));
    }

    public record Tick(
            Vec3 pos,
            float xRot,
            float yBodyRot,
            float yHeadRot,
            int currentSwingDuration,
            boolean sneaking, boolean swung
    ) {
        public static final int SIZE = 3 * Float.BYTES + 3 * Short.BYTES + Short.BYTES + 1;

        public void write(ByteBuffer buf) {
            buf.putFloat((float)pos.x)
                    .putFloat((float)pos.y)
                    .putFloat((float)pos.z);

            buf.putShort(packAngle(xRot))
                    .putShort(packAngle(yBodyRot))
                    .putShort(packAngle(yHeadRot));

            buf.putShort((short)currentSwingDuration);

            buf.put((byte) ((sneaking ? 0b001 : 0) | (swung ? 0b100 : 0)));
        }

        public static Tick fromBytes(ByteBuffer buf, @SuppressWarnings("unused") int version) {
            Vec3 pos = new Vec3(buf.getFloat(), buf.getFloat(), buf.getFloat());
            float xRot = unpackAngle(buf.getShort());
            float yBodyRot = unpackAngle(buf.getShort());
            float yHeadRot = unpackAngle(buf.getShort());
            int currentSwingDuration = buf.getShort();
            byte flags = buf.get();

            return new Tick(
                    pos,
                    xRot, yBodyRot, yHeadRot,
                    currentSwingDuration,
                    (flags & 0b001) != 0, (flags & 0b100) != 0
            );
        }

        private static short packAngle(float degrees) {
            return (short) Math.round(degrees * (65536f / 360f));
        }

        private static float unpackAngle(short packed) {
            return packed * (360f / 65536f);
        }
    }

    static class SaveData {
        int version;
        String name;
        UUID uuid;
        int numPositions;
        String positionsB64;
        String blockChangesDataB64;
        String soundsDataB64;
    }
}
