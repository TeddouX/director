package teddy.director.client.data;

import com.google.gson.Gson;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import teddy.director.client.utils.Compression;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public class SavedBlockChangesData {
    private static final String SAVE_FOLDER_NAME = "baked_blockstate_changes";

    public UUID uuid = UUID.randomUUID();
    public String name = "Unnamed";
    public List<Change> changes = new ArrayList<>();

    public SavedBlockChangesData() {}

    public SavedBlockChangesData(String name) {
        this.name = name;
    }

    public int lengthTicks() {
        return changes.getLast().tick;
    }

    public void saveBSChange(int tick, ResourceKey<Level> dim, BlockPos pos, BlockState oldBS, BlockState newBS) {
        changes.add(new Change(
                tick,
                dim,
                pos,
                oldBS, newBS,
                null, null
        ));
    }

    public void save(Path sceneFolderPath, Gson gson) throws IOException {
        Files.createDirectories(getSaveFolderPath(sceneFolderPath));

        SaveData saveData = new SaveData();
        saveData.name = name;
        saveData.uuid = uuid;

        byte[] compressedTickBytes = Compression.compress(changesToBytes(changes));
        saveData.changesB64 = Base64.getEncoder().encodeToString(compressedTickBytes);

        Files.writeString(getSaveFilePath(sceneFolderPath, uuid), gson.toJson(saveData));
    }

    public static SavedBlockChangesData load(Path sceneFolderPath, UUID uuid, Gson gson) throws IOException {
        SavedBlockChangesData data = new SavedBlockChangesData();
        Path saveFilePath = getSaveFilePath(sceneFolderPath, uuid);

        try (Reader reader = Files.newBufferedReader(saveFilePath)) {
            SaveData saveData = gson.fromJson(reader, SaveData.class);
            data.uuid = saveData.uuid;
            data.name = saveData.name;

            String base64 = saveData.changesB64;
            byte[] compressed = Base64.getDecoder().decode(base64);
            data.changes = changesFromBytes(Compression.decompress(compressed));
        }

        return data;
    }

    public int firstIndexAfter(int tick) {
        int lo = 0, hi = changes.size();
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (changes.get(mid).tick() <= tick) lo = mid + 1;
            else hi = mid;
        }

        return lo;
    }

    private static byte[] changesToBytes(Collection<Change> changes) throws IOException {
        // Build lookup tables
        Map<BlockState, Integer> index = new LinkedHashMap<>();
        Map<ResourceKey<Level>, Integer> dimIndex = new LinkedHashMap<>();
        for (Change c : changes) {
            index.putIfAbsent(c.oldBS(), index.size());
            index.putIfAbsent(c.newBS(), index.size());
            dimIndex.putIfAbsent(c.dim(), dimIndex.size());
        }

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(bytes)))) {
            // Block state lookup table
            out.writeInt(index.size());
            for (BlockState state : index.keySet()) {
                NbtIo.write(NbtUtils.writeBlockState(state), out);
            }

            // Dimension lookup table
            out.writeInt(dimIndex.size());
            for (ResourceKey<Level> dim : dimIndex.keySet()) {
                out.writeUTF(dim.identifier().toString());
            }

            out.writeInt(changes.size());
            for (Change change : changes) {
                out.writeInt(change.tick());
                out.writeByte(dimIndex.get(change.dim()));
                out.writeLong(change.pos().asLong());
                out.writeInt(index.get(change.oldBS()));
                out.writeInt(index.get(change.newBS()));

                int blockEntityFlags = (change.oldBE() != null ? 0b01 : 0) | (change.newBE() != null ? 0b10 : 0);
                out.writeByte(blockEntityFlags);
                if (change.oldBE() != null) NbtIo.write(change.oldBE(), out);
                if (change.newBE() != null) NbtIo.write(change.newBE(), out);
            }
        }

        return bytes.toByteArray();
    }

    private static List<Change> changesFromBytes(byte[] bytes) throws IOException {
        try (DataInputStream in =
                     new DataInputStream(
                             new BufferedInputStream(
                                     new GZIPInputStream(
                                             new ByteArrayInputStream(bytes)))))
        {
            BlockState[] blockStates = new BlockState[in.readInt()];
            for (int i = 0; i < blockStates.length; i++) {
                blockStates[i] = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, NbtIo.read(in));
            }

            int dimCount = in.readInt();
            List<ResourceKey<Level>> dims = new ArrayList<>(dimCount);
            for (int i = 0; i < dimCount; i++) {
                String str = in.readUTF();
                dims.add(ResourceKey.create(Registries.DIMENSION, Identifier.parse(str)));
            }

            int numChanges = in.readInt();
            List<Change> changes = new ArrayList<>(numChanges);
            for (int i = 0; i < numChanges; i++) {
                int tick = in.readInt();
                ResourceKey<Level> dim = dims.get(in.readUnsignedByte());
                BlockPos pos = BlockPos.of(in.readLong());
                BlockState oldBS = blockStates[in.readInt()];
                BlockState newBS = blockStates[in.readInt()];

                byte flags = in.readByte();
                CompoundTag oldBE = (flags & 0b01) != 0 ? NbtIo.read(in) : null;
                CompoundTag newBE = (flags & 0b10) != 0 ? NbtIo.read(in) : null;

                changes.add(new Change(tick, dim, pos, oldBS, newBS, oldBE, newBE));
            }

            return changes;
        }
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

    public record Change(
            int tick,
            ResourceKey<Level> dim,
            BlockPos pos,
            BlockState oldBS, BlockState newBS,
            @Nullable CompoundTag oldBE, @Nullable CompoundTag newBE
    ) { }

    public static class SaveData {
        String name;
        UUID uuid;
        String changesB64;
    }
}
