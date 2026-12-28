package teddy.director.client.data.track;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import imgui.ImGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.BlockChangesData;
import teddy.director.client.data.TimelineData;
import teddy.director.client.data.track.property.AbstractPropertyTrack;
import teddy.director.client.data.track.property.SetBlockStateTrack;
import teddy.director.client.data.track.property.TrackType;
import teddy.director.client.screen.Freecam;
import teddy.director.client.screen.window.timeline.TimelineWindow;
import teddy.director.client.utils.imgui.ImGuiColors;
import teddy.director.client.utils.imgui.ImGuiRendering;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BlockStateTarget extends AbstractTarget {
    public static final String ID = "block_state";

    private BlockChangesData cachedBlockChanges = new BlockChangesData();
    private int lastAppliedTick = -1;

    public BlockStateTarget(TimelineData parentTimeline) {
        super(parentTimeline);
    }

    @Override
    public String getID() {
        return ID;
    }

    @Override
    protected List<AbstractPropertyTrack<?>> initProperties() {
        return List.of(
                new SetBlockStateTrack(TrackType.SET_BLOCK_STATE, this,
                        (ms, _) -> updateSetBlockState(ms),
                        (kf, _) -> {
                            boolean dirty = drawOutlineAndGizmo(kf);
                            if (ImGui.button("Copy freecam pos")) {
                                kf.value.blockPos = new BlockPos(
                                        (int) Math.floor(Freecam.pos.x),
                                        (int) Math.floor(Freecam.pos.y),
                                        (int) Math.floor(Freecam.pos.z)
                                );
                                dirty = true;
                            }

                            if (dirty)
                                computeBlockChangesData(kf, kf.ms);

                            return dirty;
                        },
                        this::computeBlockChangesData
                ).shouldSnapToTicks(true)
        );
    }

    @Override
    public void load(JsonObject obj, Gson gson) throws IOException {
        super.load(obj, gson);

        computeAllBlockChangesData();
    }

    private void computeAllBlockChangesData() {
        ClientLevel level = Minecraft.getInstance().level;
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (level == null || server == null) return;

        cachedBlockChanges = new BlockChangesData();

        Map<BlockPos, BlockState> changedBlockStates = new HashMap<>();
        SetBlockStateTrack track = (SetBlockStateTrack) getTracks().getFirst();
        for (SetBlockStateTrack.Keyframe keyframe : track.getKeyframes().values()) {
            int kfTick = msToTick(keyframe.ms);

            BlockState lookupBS = changedBlockStates.get(keyframe.value.blockPos);
            // Have we already changed this block ? If not default to the BlockState on the client
            BlockState old = lookupBS == null ? level.getBlockState(keyframe.value.blockPos) : lookupBS;
            cachedBlockChanges.unorderedBSInsert(
                    kfTick,
                    level.dimension(),
                    keyframe.value.blockPos,
                    old,
                    keyframe.value.blockState
            );

            changedBlockStates.put(keyframe.value.blockPos, keyframe.value.blockState);
        }
    }

    private void computeBlockChangesData(SetBlockStateTrack.Keyframe kf, long oldMs) {
        ClientLevel level = Minecraft.getInstance().level;
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (level == null || server == null) return;

        int tick = msToTick(kf.ms);

        int oldTick = msToTick(oldMs);
        int idx = cachedBlockChanges.firstIndexAtOrAfter(oldTick);
        // There was no change at that tick
        if (idx >= cachedBlockChanges.changes.size()) {
            cachedBlockChanges.unorderedBSInsert(
                    tick,
                    level.dimension(),
                    kf.value.blockPos,
                    level.getBlockState(kf.value.blockPos),
                    kf.value.blockState
            );

            return;
        }

        DirectorClient.getBsPlaybackController().undoAllChanges(cachedBlockChanges);

        // Remove old change
        cachedBlockChanges.changes.remove(idx);

        // Add new block change
        BlockState stateSavedBefore = cachedBlockChanges.getStateSavedBefore(tick, kf.value.blockPos);
        cachedBlockChanges.unorderedBSInsert(
                tick,
                level.dimension(),
                kf.value.blockPos,
                stateSavedBefore == null ? level.getBlockState(kf.value.blockPos) : stateSavedBefore,
                kf.value.blockState
        );

        lastAppliedTick = -1;
        update(TimelineWindow.playhead.getMs());
    }

    private void updateSetBlockState(long ms) {
        if (cachedBlockChanges == null) return;

        int tick = msToTick(ms);
        boolean changed = DirectorClient.getBsPlaybackController().tickTo(tick, cachedBlockChanges, false, lastAppliedTick);
        if (changed)
            lastAppliedTick = tick;
    }

    private boolean drawOutlineAndGizmo(SetBlockStateTrack.Keyframe kf) {
        ImGuiRendering.drawBlockOutline(kf.value.blockPos, ImGuiColors.BLOCK_SELECTED);

        Vec3 blockCenter = new Vec3(kf.value.blockPos).add(0.5);
        if (!Freecam.isInFront(blockCenter))
            return false;

        Matrix4f newModel = ImGuiRendering.drawTGizmo(
                Freecam.viewMat.get(new float[16]),
                Freecam.projMat.get(new float[16]),
                Freecam.getModelMat(blockCenter)
        );

        if (newModel == null)
            return false;

        kf.value.blockPos = BlockPos.containing(ImGuiRendering.getTranslation(newModel, Freecam.pos));
        return true;
    }
}
