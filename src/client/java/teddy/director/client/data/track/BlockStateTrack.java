package teddy.director.client.data.track;

import imgui.ImGui;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.NonNull;
import teddy.director.client.screen.Freecam;
import teddy.director.client.utils.imgui.BlockStateSelector;

public class BlockStateTrack extends AbstractTrack<BlockStateTrack.Keyframe> {
    public static final String TYPE_ID = "block_state";

    @Override
    public String getTypeID() {
        return TYPE_ID;
    }

    @Override
    public void update(long ms) {
        Keyframe kf = getKeyframeBefore(ms);
        if (kf == null) return;


    }

    @Override
    public @NonNull Keyframe createKeyframe(long ms) {
        Keyframe kf = new Keyframe(ms);
        addKeyframe(ms, kf);
        return kf;
    }

    public static class Keyframe extends AbstractKeyframe {
        private final transient BlockStateSelector bsSelector = new BlockStateSelector("Select block state");
        private final transient int[] blockPosInput = new int[3];

        public BlockPos pos = BlockPos.ZERO;
        public BlockState bs = Blocks.STONE.defaultBlockState();

        public Keyframe() {}

        public Keyframe(long ms) {
            super(ms);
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
            boolean changed = ImGui.inputScalarN("Block Pos", blockPosInput, 3);
            if (changed)
                pos = new BlockPos(blockPosInput[0], blockPosInput[1], blockPosInput[2]);

            if (ImGui.button("Copy freecam pos")) {
                pos = new BlockPos(
                        (int) Math.floor(Freecam.pos.x),
                        (int) Math.floor(Freecam.pos.y),
                        (int) Math.floor(Freecam.pos.z)
                );

                updateInputs();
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

            if (bsSelector.draw())
                bs = bsSelector.getSelected();
        }

        @Override
        public boolean snapToTicks() {
            return true;
        }
    }
}
