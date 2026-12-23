package teddy.director.client.data.track;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import imgui.ImDrawList;
import imgui.ImGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.BlockChangesData;
import teddy.director.client.data.TimelineData;
import teddy.director.client.screen.Freecam;
import teddy.director.client.screen.window.timeline.TimelineWindow;
import teddy.director.client.utils.imgui.BlockStateSelector;
import teddy.director.client.utils.imgui.ImGuiColors;
import teddy.director.client.utils.imgui.ImGuiRendering;

import java.util.HashMap;
import java.util.Map;

public class BlockStateTrack extends AbstractTrack<BlockStateTrack.Keyframe> {
    public static final String TYPE_ID = "block_state";

    private BlockChangesData cachedBlockChanges = null;
    private int lastAppliedTick = -1;

    public BlockStateTrack(TimelineData parentTimeline) {
        super(parentTimeline);
    }

    @Override
    public String getTypeID() {
        return TYPE_ID;
    }

    @Override
    public void load(JsonObject obj, Gson gson) {
        super.load(obj, gson);

        computeBlockChangesData();
    }

    @Override
    public void update(long ms) {
        if (cachedBlockChanges == null) return;

        int tick = msToTick(ms);
        boolean changed = DirectorClient.getBsPlaybackController().tickTo(tick, cachedBlockChanges, false, lastAppliedTick);
        if (changed)
            lastAppliedTick = tick;
    }

    @Override
    public @NonNull Keyframe createKeyframe(long ms) {
        Keyframe kf = new Keyframe(ms, this);
        addKeyframe(ms, kf);
        return kf;
    }

    @Override
    public long moveKeyframe(long fromMs, long toMs) {
        toMs = super.moveKeyframe(fromMs, toMs);
        // We didn't move it
        if (toMs < 0) return -1;

        Keyframe moved = getKeyframeBeforeOrAt(toMs);
        if (moved == null)
            return toMs;

        computeBlockChangesData(moved, fromMs);

        return toMs;
    }

    private void computeBlockChangesData() {
        ClientLevel level = Minecraft.getInstance().level;
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (level == null || server == null) return;

        ServerLevel serverLevel = server.getLevel(level.dimension());
        if (serverLevel == null) return;

        cachedBlockChanges = new BlockChangesData();

        Map<BlockPos, BlockState> changedBlockStates = new HashMap<>();
        for (Keyframe keyframe : getKeyframes().values()) {
            int kfTick = msToTick(keyframe.ms);

            BlockState lookupBS = changedBlockStates.get(keyframe.pos);
            // Have we already changed this block ? If not default to the BlockState on the server
            BlockState old = lookupBS == null ? serverLevel.getBlockState(keyframe.pos) : lookupBS;
            cachedBlockChanges.unorderedBSInsert(
                    kfTick,
                    level.dimension(),
                    keyframe.pos,
                    old,
                    keyframe.bs
            );

            changedBlockStates.put(keyframe.pos, keyframe.bs);
        }
    }

    private void computeBlockChangesData(Keyframe kf, long oldMs) {
        ClientLevel level = Minecraft.getInstance().level;
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (level == null || server == null) return;

        ServerLevel serverLevel = server.getLevel(level.dimension());
        if (serverLevel == null) return;

        int tick = msToTick(kf.ms);

        int oldTick = msToTick(oldMs);
        int idx = cachedBlockChanges.firstIndexAtOrAfter(oldTick);
        // There was no change at that tick
        if (idx >= cachedBlockChanges.changes.size()) {
            cachedBlockChanges.unorderedBSInsert(
                    tick,
                    level.dimension(),
                    kf.pos,
                    serverLevel.getBlockState(kf.pos),
                    kf.bs
            );

            return;
        }

        DirectorClient.getBsPlaybackController().undoAllChanges(cachedBlockChanges);

        // Remove old change
        cachedBlockChanges.changes.remove(idx);

        // Add new block change
        BlockState stateSavedBefore = cachedBlockChanges.getStateSavedBefore(tick, kf.pos);
        cachedBlockChanges.unorderedBSInsert(
                tick,
                level.dimension(),
                kf.pos,
                stateSavedBefore == null ? serverLevel.getBlockState(kf.pos) : stateSavedBefore,
                kf.bs
        );

        lastAppliedTick = -1;
        update(TimelineWindow.playhead.getMs());
    }

    private void computeBlockChangesData(Keyframe kf) {
        computeBlockChangesData(kf, kf.ms);
    }

    public static class Keyframe extends AbstractKeyframe {
        private final transient BlockStateSelector bsSelector = new BlockStateSelector("Select block state");
        private final transient int[] blockPosInput = new int[3];

        public BlockPos pos = BlockPos.ZERO;
        public BlockState bs = Blocks.STONE.defaultBlockState();

        public Keyframe() {}

        public Keyframe(long ms, BlockStateTrack parent) {
            super(ms, parent);
        }

        @Override
        public void updateInputs() {
            bsSelector.setSelected(bs);

            blockPosInput[0] = pos.getX();
            blockPosInput[1] = pos.getY();
            blockPosInput[2] = pos.getZ();
        }

        @Override
        protected void drawImGuiWindowContents() {
            ImGui.separatorText("Edit Block State");

            boolean dirty = false;
            boolean changed = ImGui.dragInt3("Block Pos", blockPosInput);

            dirty |= changed;
            if (changed)
                pos = new BlockPos(blockPosInput[0], blockPosInput[1], blockPosInput[2]);

            if (ImGui.button("Copy freecam pos")) {
                pos = new BlockPos(
                        (int) Math.floor(Freecam.pos.x),
                        (int) Math.floor(Freecam.pos.y),
                        (int) Math.floor(Freecam.pos.z)
                );

                updateInputs();
                dirty = true;
            }

            ImGui.separator();
            if (bs != null) {
                String bsString = bs.toString();
                bsString = bsString.replace("Block{", "");
                bsString = bsString.replace("}", "");
                bsString = bsString.replace("[", "[\n\t\t");
                bsString = bsString.replace(",", ",\n\t\t");
                bsString = bsString.replace("]", "\n\t]");

                ImGui.text("Selected block state:\n\t%s".formatted(bsString));
                ImGui.separator();
            }


            if (ImGui.button("Change selected block state..."))
                bsSelector.open();

            if (bsSelector.draw()) {
                bs = bsSelector.getSelected();
                dirty = true;
            }

            if (dirty) {
                BlockStateTrack parent = (BlockStateTrack)getParentTrack();
                parent.computeBlockChangesData(this);

                TimelineWindow.playhead.setMs(ms);
            }

            drawOutlineAndGizmo();
        }

        @Override
        public boolean snapToTicks() {
            return true;
        }

        private void drawOutlineAndGizmo() {
            ImGuiRendering.drawBlockOutline(pos, ImGuiColors.BLOCK_SELECTED);

            ImDrawList dl = ImGui.getBackgroundDrawList();

            Vec3 middle = new Vec3(pos).add(0.5);
            ImGuiRendering.drawLine3D(dl, middle, middle.add(0.5, 0, 0), ImGuiColors.GIZMO_X, 2);
            ImGuiRendering.drawLine3D(dl, middle, middle.add(0, 0.5, 0), ImGuiColors.GIZMO_Y, 2);
            ImGuiRendering.drawLine3D(dl, middle, middle.add(0, 0, 0.5), ImGuiColors.GIZMO_Z, 2);
        }
    }
}
