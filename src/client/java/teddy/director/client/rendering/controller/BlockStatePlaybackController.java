package teddy.director.client.rendering.controller;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import teddy.director.client.data.SavedBlockChangesData;

public class BlockStatePlaybackController {
    private static MinecraftServer server;
    private static boolean recording = false;
    private static SavedBlockChangesData data = null;
    private static int startTick = -1;

    private static int lastAppliedTick = -1;

    public static void init() {
        ClientPlayConnectionEvents.JOIN.register((_, _, client) -> server = client.getSingleplayerServer());
        ClientPlayConnectionEvents.DISCONNECT.register((_, _) -> server = null);
    }

    public static void onBlockStateChange(ServerLevel level, BlockPos pos, BlockState oldBS, BlockState newBS) {
        if (!recording || server == null) return;
        data.saveBSChange(server.getTickCount() - startTick, level.dimension(), pos, oldBS, newBS);
    }

    public static void startRecording(String name) {
        recording = true;
        data = new SavedBlockChangesData(name);
        startTick = server.getTickCount();
    }

    public static SavedBlockChangesData stopRecording() {
        if (!recording) return null;
        recording = false;
        startTick = -1;

        return data;
    }

    public static void undoAllRecordedChanges() {
        undoAllChanges(data);
        data = null;
    }

    public static void undoAllChanges(SavedBlockChangesData data) {
        for (SavedBlockChangesData.Change change : data.changes)
            undoChange(change);
    }

    public static void undoChange(SavedBlockChangesData.Change change) {
        doChange(change, false);
    }

    public static void applyChange(SavedBlockChangesData.Change change) {
        doChange(change, true);
    }

    private static void doChange(SavedBlockChangesData.Change change, boolean forward) {
        BlockState newBlockState = forward ? change.newBS() : change.oldBS();
        server.execute(() -> server.getLevel(change.dim()).setBlock(
            change.pos(),
            newBlockState,
            Block.UPDATE_IMMEDIATE | Block.UPDATE_CLIENTS
        ));

        Minecraft.getInstance().level.setBlock(
                change.pos(),
                newBlockState,
                Block.UPDATE_IMMEDIATE | Block.UPDATE_CLIENTS
        );
    }

    public static void tickTo(int tick, SavedBlockChangesData data) {
        if (tick == lastAppliedTick) return;

        int from = data.firstIndexAfter(Math.min(lastAppliedTick, tick));
        int to = data.firstIndexAfter(Math.max(lastAppliedTick, tick));

        if (tick > lastAppliedTick) {
            for (int i = from; i < to; i++)
                applyChange(data.changes.get(i));
        }
        else {
            for (int i = to - 1; i >= from; i--)
                undoChange(data.changes.get(i));
        }

        lastAppliedTick = tick;
    }
}
