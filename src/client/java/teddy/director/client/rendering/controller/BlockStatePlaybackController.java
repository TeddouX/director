package teddy.director.client.rendering.controller;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import teddy.director.client.data.BlockChangesData;

public class BlockStatePlaybackController {
    private static Minecraft mc;
    private static MinecraftServer server;
    private static boolean recording = false;
    private static BlockChangesData data = null;
    private static int startTick = -1;

    public static void init() {
        mc = Minecraft.getInstance();

        ClientPlayConnectionEvents.JOIN.register((_, _, client) -> server = client.getSingleplayerServer());
        ClientPlayConnectionEvents.DISCONNECT.register((_, _) -> server = null);
    }

    public static void onBlockStateChange(ServerLevel level, BlockPos pos, BlockState oldBS, BlockState newBS) {
        if (!recording || server == null) return;
        data.saveBSChange(server.getTickCount() - startTick, level.dimension(), pos, oldBS, newBS);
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

    public static void undoAllRecordedChanges() {
        undoAllChanges(data);
        data = null;
    }

    public static void undoAllChanges(BlockChangesData data) {
        for (BlockChangesData.Change change : data.changes)
            undoChange(change);
    }

    public static void undoChange(BlockChangesData.Change change) {
        doChange(change, false, false);
    }

    public static void applyChange(BlockChangesData.Change change, boolean doEffects) {
        doChange(change, true, doEffects);
    }

    private static void doChange(BlockChangesData.Change change, boolean forward, boolean doEffects) {
        BlockState from = forward ? change.oldBS() : change.newBS();
        BlockState to = forward ? change.newBS() : change.oldBS();

        ClientLevel level = mc.level;
        if (level == null) return;

        level.setBlock(
                change.pos(),
                to,
                Block.UPDATE_IMMEDIATE | Block.UPDATE_CLIENTS
        );

        if (doEffects && !from.isAir() && from.getBlock() != to.getBlock())
            level.levelEvent(2001, change.pos(), Block.getId(from));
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
                undoChange(data.changes.get(i));
        }

        return true;
    }
}
