package teddy.director.client.rendering;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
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
        for (int i = data.changes.size() - 1; i >= 0; i--) {
            SavedBlockChangesData.Change change = data.changes.get(i);
            server.getLevel(change.dim()).setBlock(
                    change.pos(),
                    change.oldBS(),
                    Block.UPDATE_IMMEDIATE | Block.UPDATE_CLIENTS
            );
        }
    }

    public static void applyChange(SavedBlockChangesData.Change change) {
        server.getLevel(change.dim()).setBlock(
                change.pos(),
                change.newBS(),
                Block.UPDATE_IMMEDIATE | Block.UPDATE_CLIENTS
        );
    }
}
