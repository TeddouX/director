package teddy.director.client.data;

import com.google.gson.Gson;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.Reader;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public class BakedPlayerPathData {
    private static final String SAVE_FOLDER_NAME = "baked_player_paths";

    public List<Tick> ticks = new ArrayList<>();
    public String name = "Unnamed";
    public UUID uuid = UUID.randomUUID();

    public BakedPlayerPathData() {}

    public BakedPlayerPathData(String name) {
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

    private byte[] ticksToBytes() throws IOException {
        ByteBuffer buf = ByteBuffer.allocate(ticks.size() * Tick.SIZE);
        for (Tick tick : ticks)
            tick.write(buf);
        return compress(buf.array());
    }

    private static List<Tick> ticksFromBytes(ByteBuffer buf) {
        List<Tick> ticks = new ArrayList<>(buf.remaining() / Tick.SIZE);
        while (buf.remaining() >= Tick.SIZE)
            ticks.add(Tick.fromBytes(buf));
        return ticks;
    }

    static private byte[] compress(byte[] data) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (GZIPOutputStream gz = new GZIPOutputStream(out)) {
            gz.write(data);
        }
        return out.toByteArray();
    }

    static private byte[] decompress(byte[] data) throws IOException {
        try (GZIPInputStream gz = new GZIPInputStream(new ByteArrayInputStream(data))) {
            return gz.readAllBytes();
        }
    }

    public void save(Path sceneFolderPath, Gson gson) throws IOException {
        Files.createDirectories(getSaveFolderPath(sceneFolderPath));

        SaveData saveData = new SaveData();
        saveData.name = name;
        saveData.uuid = uuid;
        saveData.positionsB64 = Base64.getEncoder().encodeToString(ticksToBytes());

        Files.writeString(getPath(sceneFolderPath, uuid), gson.toJson(saveData));
    }

    public static BakedPlayerPathData load(Path sceneFolderPath, UUID uuid, Gson gson) throws IOException {
        BakedPlayerPathData data = new BakedPlayerPathData();
        Path saveFilePath = getPath(sceneFolderPath, uuid);

        try (Reader reader = Files.newBufferedReader(saveFilePath)) {
            SaveData saveData = gson.fromJson(reader, SaveData.class);
            data.uuid = saveData.uuid;
            data.name = saveData.name;

            String base64 = saveData.positionsB64;
            byte[] compressed = Base64.getDecoder().decode(base64);
            data.ticks = ticksFromBytes(ByteBuffer.wrap(decompress(compressed)));
        }

        return data;
    }

    private static String getFileName(UUID uuid) {
        return uuid.toString() + ".json";
    }

    private static Path getSaveFolderPath(Path sceneFolderPath) {
        return sceneFolderPath.resolve(SAVE_FOLDER_NAME);
    }

    private static Path getPath(Path sceneFolderPath, UUID uuid) {
        return getSaveFolderPath(sceneFolderPath).resolve(getFileName(uuid));
    }

    public record Tick(
            Vec3 pos,
            float xRot,
            float yBodyRot,
            float yHeadRot,
            boolean sneaking, boolean sprinting
    ) {
        public static final int SIZE = 3 * Double.BYTES + 3 * Float.BYTES + 1;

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
        String positionsB64;
        String name;
        UUID uuid;
    }
}
