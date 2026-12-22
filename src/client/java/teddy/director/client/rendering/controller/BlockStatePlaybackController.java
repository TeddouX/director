package teddy.director.client.rendering.controller;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import teddy.director.client.data.BlockChangesData;

import java.util.HashMap;
import java.util.Map;

public class BlockStatePlaybackController {
    private static Minecraft mc;
    private static MinecraftServer server;
    private static boolean recording = false;
    private static BlockChangesData data = null;
    private static int startTick = -1;

    private static final int FAKE_ID_BASE = 0x40000000;

    public static void init() {
        mc = Minecraft.getInstance();

        ClientPlayConnectionEvents.JOIN.register((_, _, client) -> server = client.getSingleplayerServer());
        ClientPlayConnectionEvents.DISCONNECT.register((_, _) -> server = null);
    }

    public static void onBlockStateChange(
            ClientLevel level,
            BlockPos pos,
            BlockState oldBS, BlockState newBS
    ) {
        if (!recording || server == null) return;
        data.saveBSChange(getCurrTick(), level.dimension(), pos, oldBS, newBS);
    }

    public static void onBreakProgress(ClientLevel level, int id, BlockPos pos, int progress) {
        if (!recording || server == null) return;
        data.saveBreakProgress(getCurrTick(), id, pos, level.dimension(), progress);
    }

    public static void startRecording() {
        recording = true;
        data = new BlockChangesData();
        startTick = server.getTickCount();
    }

    public static BlockChangesData stopRecording() {
        if (!recording) return null;
        recording = false;
        startTick = -1;

        return data;
    }

    public static boolean isRecording() {
        return recording;
    }

    public static void undoAllRecordedChanges() {
        undoAllChanges(data);
        data = null;
    }

    public static void undoAllChanges(BlockChangesData data) {
        for (BlockChangesData.Change change : data.changes)
            undoChange(change, true);
    }

    public static void undoChange(BlockChangesData.Change change, boolean updateServer) {
        doChange(change, false, false, updateServer);
    }

    public static void applyChange(BlockChangesData.Change change, boolean doEffects) {
        doChange(change, true, doEffects, false);
    }

    private static void doChange(BlockChangesData.Change change, boolean forward, boolean doEffects, boolean updateServer) {
        BlockState from = forward ? change.oldBS() : change.newBS();
        BlockState to = forward ? change.newBS() : change.oldBS();

        ClientLevel clientLevel = mc.level;
        if (clientLevel == null) return;

        CompoundTag tag = forward ? change.newBE() : change.oldBE();
        if (updateServer) {
            server.execute(() -> {
                ServerLevel serverLevel = server.getLevel(change.dim());
                if (serverLevel == null) return;

                serverLevel.setBlock(
                        change.pos(),
                        to,
                        Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE
                );

                BlockEntity be = serverLevel.getBlockEntity(change.pos());
                if (be != null && tag != null) {
                    loadBE(be, tag, serverLevel.registryAccess());
                    be.setChanged();
                }
            });
        }

        clientLevel.setBlock(
                change.pos(),
                to,
                Block.UPDATE_IMMEDIATE
        );

        BlockEntity be = clientLevel.getBlockEntity(change.pos());
        if (be != null && tag != null)
            loadBE(be, tag, clientLevel.registryAccess());

        if (doEffects && !from.isAir() && from.getBlock() != to.getBlock())
            clientLevel.levelEvent(2001, change.pos(), Block.getId(from));
    }

    public static boolean tickTo(int tick, BlockChangesData data, boolean doEffects, int lastAppliedTick) {
        if (tick == lastAppliedTick) return false;

        int from = data.firstIndexAfter(Math.min(lastAppliedTick, tick));
        int to = data.firstIndexAfter(Math.max(lastAppliedTick, tick));

        if (tick > lastAppliedTick) {
            for (int i = from; i < to; i++)
                applyChange(data.changes.get(i), doEffects);
        }
        else {
            for (int i = to - 1; i >= from; i--)
                undoChange(data.changes.get(i), false);
        }

        applyBreakProgresses(tick, data);

        return true;
    }

    private static void applyBreakProgresses(int tick, BlockChangesData data) {
        ClientLevel level = mc.level;
        if (level == null) return;

        Map<Integer, BlockChangesData.BreakProgress> latest = new HashMap<>();
        for (BlockChangesData.BreakProgress breakProgress : data.breakProgresses) {
            if (breakProgress.tick() > tick) {
                level.destroyBlockProgress(FAKE_ID_BASE + breakProgress.id(), breakProgress.pos(), -1);
                break;
            }

            latest.put(breakProgress.id(), breakProgress);
        }

        for (BlockChangesData.BreakProgress breakProgress : latest.values()) {
            if (breakProgress.progress() < 0) {
                // Clear progress
                level.destroyBlockProgress(FAKE_ID_BASE + breakProgress.id(), breakProgress.pos(), -1);
            }
            else {
                level.destroyBlockProgress(FAKE_ID_BASE + breakProgress.id(), breakProgress.pos(), breakProgress.progress());
            }
        }
    }

    private static void loadBE(BlockEntity be, CompoundTag tag, HolderLookup.Provider registries) {
        ValueInput input = TagValueInput.create(ProblemReporter.DISCARDING, registries, tag);
        be.loadWithComponents(input);
    }

    private static int getCurrTick() {
        return server.getTickCount() - startTick;
    }
}
