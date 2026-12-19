package teddy.director.client.rendering;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import teddy.director.client.data.BakedBlockStateData;

public class BlockStatePlaybackController {
    private static MinecraftServer server;
    private static boolean recording = false;
    private static BakedBlockStateData data = null;
    private static int startTick = -1;

    public static void onBlockStateChange(ServerLevel level, BlockPos pos, BlockState oldBS, BlockState newBS) {
        if (!recording || server == null) return;
        data.saveBSChange(server.getTickCount() - startTick, pos, oldBS, newBS);
    }

    public static void startRecording(MinecraftServer serv, String name) {
        recording = true;
        server = serv;
        data = new BakedBlockStateData(name);
        startTick = server.getTickCount();
    }

    public static BakedBlockStateData stopRecording() {
        if (!recording) return null;
        recording = false;
        startTick = -1;

        return data;
    }

    public static void undoAllRecordedChanges() {
        
    }
}
