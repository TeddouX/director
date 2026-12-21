package teddy.director.client.data;

import com.google.gson.Gson;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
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
    private static final String SAVE_FOLDER_NAME = "baked_player_paths";

    public @Nullable BlockChangesData blockChangesData = null;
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
                player.isCrouching(), player.isSprinting()
        ));
    }

    public void save(Path sceneFolderPath, Gson gson) throws IOException {
        Files.createDirectories(getSaveFolderPath(sceneFolderPath));

        SaveData saveData = new SaveData();
        saveData.name = name;
        saveData.uuid = uuid;
        saveData.numPositions = ticks.size();

        byte[] compressedTickBytes = Compression.compress(ticksToBytes(ticks));
        saveData.positionsB64 = Base64.getEncoder().encodeToString(compressedTickBytes);

        if (blockChangesData != null)
            saveData.blockChangesDataB64 = blockChangesData.save();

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
            data.ticks = ticksFromBytes(decompressed, saveData.numPositions);

            if (saveData.blockChangesDataB64 != null)
                data.blockChangesData = BlockChangesData.load(saveData.blockChangesDataB64);
        }

        return data;
    }

    private static byte[] ticksToBytes(List<Tick> ticks) {
        ByteBuffer buf = ByteBuffer.allocate(ticks.size() * Tick.SIZE);
        for (Tick tick : ticks)
            tick.write(buf);
        return buf.array();
    }

    private static List<Tick> ticksFromBytes(ByteBuffer buf, int numTicks) {
        List<Tick> ticks = new ArrayList<>();
        for (int i = 0; i < numTicks; i++) {
            if (buf.remaining() < Tick.SIZE)
                break;

            ticks.add(Tick.fromBytes(buf));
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
            boolean sneaking, boolean sprinting
    ) {
        public static final int SIZE = 3 * Float.BYTES + 3 * Float.BYTES + 1;

        public void write(ByteBuffer buf) {
            buf.putFloat((float)pos.x).putFloat((float)pos.y).putFloat((float)pos.z);
            buf.putFloat(xRot).putFloat(yBodyRot).putFloat(yHeadRot);
            buf.put((byte) ((sneaking ? 0b01 : 0) | (sprinting ? 0b10 : 0)));
        }

        public static Tick fromBytes(ByteBuffer buf) {
            Vec3 pos = new Vec3(buf.getFloat(), buf.getFloat(), buf.getFloat());
            float xRot = buf.getFloat();
            float yBodyRot = buf.getFloat();
            float yHeadRot = buf.getFloat();
            byte flags = buf.get();
            return new Tick(pos, xRot, yBodyRot, yHeadRot, (flags & 0b01) != 0, (flags & 0b10) != 0);
        }
    }

    static class SaveData {
        String name;
        UUID uuid;
        int numPositions;
        String positionsB64;
        String blockChangesDataB64;
    }
}
