package teddy.director.client.rendering;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import teddy.director.client.data.BakedBlockStateChangesData;

public class BlockStatePlaybackController {
    private static MinecraftServer server;
    private static boolean recording = false;
    private static BakedBlockStateChangesData data = null;
    private static int startTick = -1;

    public static void onBlockStateChange(ServerLevel level, BlockPos pos, BlockState oldBS, BlockState newBS) {
        if (!recording || server == null) return;
        data.saveBSChange(server.getTickCount() - startTick, level.dimension(), pos, oldBS, newBS);
    }

    public static void startRecording(MinecraftServer serv, String name) {
        recording = true;
        server = serv;
        data = new BakedBlockStateChangesData(name);
        startTick = server.getTickCount();
    }

    public static BakedBlockStateChangesData stopRecording() {
        if (!recording) return null;
        recording = false;
        startTick = -1;

        return data;
    }

    public static void undoAllRecordedChanges() {
        for (int i = data.changes.size() - 1; i >= 0; i--) {
            BakedBlockStateChangesData.Change change = data.changes.get(i);
            server.getLevel(change.dim()).setBlock(
                    change.pos(),
                    change.oldBS(),
                    Block.UPDATE_IMMEDIATE | Block.UPDATE_CLIENTS
            );
        }

        data = null;
    }
}
