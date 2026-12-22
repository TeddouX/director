package teddy.director.client.data;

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
import java.util.*;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public class BlockChangesData {
    private static final short DATA_VERSION = 1;

    public List<Change> changes = new ArrayList<>();
    public List<BreakProgress> breakProgresses = new ArrayList<>();

    public BlockChangesData() {}

    public int lengthTicks() {
        return changes.getLast().tick;
    }

    public void saveBSChange(
            int tick,
            ResourceKey<Level> dim,
            BlockPos pos,
            BlockState oldBS, BlockState newBS
    ) {
        changes.add(new Change(tick, dim, pos, oldBS, newBS, null, null));
    }

    public void saveBreakProgress(int tick, int id, BlockPos pos, ResourceKey<Level> dim, int progress) {
        breakProgresses.add(new BreakProgress(tick, id, pos, dim, progress));
    }

    public void unorderedBSInsert(int tick, ResourceKey<Level> dim, BlockPos pos, BlockState oldBS, BlockState newBS) {
        changes.add(firstIndexAfter(tick), new Change(tick, dim, pos, oldBS, newBS, null, null));
    }

    public String save() throws IOException {
        byte[] compressedTickBytes = Compression.compress(getBytes());
        return Base64.getEncoder().encodeToString(compressedTickBytes);
    }

    public static BlockChangesData load(String base64) throws IOException {
        byte[] compressed = Base64.getDecoder().decode(base64);
        return fromBytes(Compression.decompress(compressed));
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

    public int firstIndexAtOrAfter(int tick) {
        return firstIndexAfter(tick - 1);
    }

    public @Nullable BlockState getStateSavedBefore(int tick, BlockPos pos) {
        int firstIdx = firstIndexAtOrAfter(tick);
        if (firstIdx == changes.size()) return null;

        BlockState oldest = null;
        for (int i = firstIdx; i >= 0; i--) {
            Change changeAt = changes.get(i);
            if (!changeAt.pos().equals(pos)) continue;

            oldest = changeAt.oldBS;
        }

        return oldest;
    }

    private byte[] getBytes() throws IOException {
        // Build lookup tables
        Map<BlockState, Integer> bsIndex = new LinkedHashMap<>();
        Map<ResourceKey<Level>, Byte> dimIndex = new LinkedHashMap<>();
        for (Change c : changes) {
            bsIndex.putIfAbsent(c.oldBS(), bsIndex.size());
            bsIndex.putIfAbsent(c.newBS(), bsIndex.size());
            dimIndex.putIfAbsent(c.dim(), (byte)dimIndex.size());
        }

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(bytes)))) {
            out.writeShort(DATA_VERSION);

            // Block state lookup table
            out.writeInt(bsIndex.size());
            for (BlockState state : bsIndex.keySet()) {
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
                out.writeInt(bsIndex.get(change.oldBS()));
                out.writeInt(bsIndex.get(change.newBS()));

                int blockEntityFlags = (change.oldBE() != null ? 0b01 : 0) | (change.newBE() != null ? 0b10 : 0);
                out.writeByte(blockEntityFlags);
                if (change.oldBE() != null) NbtIo.write(change.oldBE(), out);
                if (change.newBE() != null) NbtIo.write(change.newBE(), out);
            }

            out.writeInt(breakProgresses.size());
            for (BreakProgress stage : breakProgresses) {
                out.writeInt(stage.tick());
                out.writeInt(stage.id());
                out.writeLong(stage.pos().asLong());
                out.writeByte(dimIndex.get(stage.dim()));
                // Progress is tiny
                out.writeByte((byte)stage.progress());
            }
        }

        return bytes.toByteArray();
    }

    private static BlockChangesData fromBytes(byte[] bytes) throws IOException {
        try (DataInputStream in =
                     new DataInputStream(
                             new BufferedInputStream(
                                     new GZIPInputStream(
                                             new ByteArrayInputStream(bytes)))))
        {
            @SuppressWarnings("unused")
            short version = in.readShort();

            BlockChangesData data = new BlockChangesData();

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
            data.changes = new ArrayList<>(numChanges);
            for (int i = 0; i < numChanges; i++) {
                int tick = in.readInt();
                ResourceKey<Level> dim = dims.get(in.readUnsignedByte());
                BlockPos pos = BlockPos.of(in.readLong());
                BlockState oldBS = blockStates[in.readInt()];
                BlockState newBS = blockStates[in.readInt()];

                byte flags = in.readByte();
                CompoundTag oldBE = (flags & 0b01) != 0 ? NbtIo.read(in) : null;
                CompoundTag newBE = (flags & 0b10) != 0 ? NbtIo.read(in) : null;

                data.changes.add(new Change(tick, dim, pos, oldBS, newBS, oldBE, newBE));
            }

            int numBreakStages = in.readInt();
            data.breakProgresses = new ArrayList<>(numBreakStages);
            for (int i = 0; i < numBreakStages; i++) {
                int tick = in.readInt();
                int id = in.readInt();
                BlockPos pos = BlockPos.of(in.readLong());
                ResourceKey<Level> dim = dims.get(in.readUnsignedByte());
                int progress = in.readByte();

                data.breakProgresses.add(new BreakProgress(tick, id, pos, dim, progress));
            }

            return data;
        }
    }

    public record Change(
            int tick,
            ResourceKey<Level> dim,
            BlockPos pos,
            BlockState oldBS, BlockState newBS,
            @Nullable CompoundTag oldBE, @Nullable CompoundTag newBE
    ) { }

    public record BreakProgress(
            int tick, int id, BlockPos pos, ResourceKey<Level> dim, int progress
    ) { }
}
