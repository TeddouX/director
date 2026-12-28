package teddy.director.client.data.track.property;

import imgui.ImGui;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import teddy.director.client.data.track.AbstractTarget;
import teddy.director.client.utils.imgui.BlockStateSelector;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.function.BiConsumer;

public class SetBlockStateTrack extends AbstractPropertyTrack<SetBlockStateTrack.Value> {
    private final BlockStateSelector bsSelector = new BlockStateSelector("Select block state");
    private final BiConsumer<Keyframe, Long> onChangeFunc;

    public SetBlockStateTrack(
            TrackType type,
            AbstractTarget parentTarget,
            UpdateFunc<Value> updateFunc,
            @Nullable AdditionalDrawFunc<Value> additionalDrawFunc,
            BiConsumer<Keyframe, Long> onChangeFunc
    ) {
        super(type, parentTarget, updateFunc, additionalDrawFunc, Value::new);

        this.onChangeFunc = onChangeFunc;
    }

    @Override
    protected void saveKeyframe(Keyframe kf, DataOutputStream out) throws IOException {
        NbtIo.write(NbtUtils.writeBlockState(kf.value.blockState), out);
        out.writeLong(kf.value.blockPos.asLong());
    }

    @Override
    protected Value loadValue(DataInputStream in, int inVersion) throws IOException {
        BlockState blockState = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, NbtIo.read(in));
        BlockPos blockPos = BlockPos.of(in.readLong());
        return new Value(blockState, blockPos);
    }

    @Override
    protected boolean drawKeyframeEditData(Keyframe kf) {
        BlockPos blockPos = kf.value.blockPos;
        BlockState bs = kf.value.blockState;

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


        if (ImGui.button("Change selected block state...")) {
            bsSelector.setSelected(bs);
            bsSelector.open();
        }

        boolean dirty = false;
        if (bsSelector.draw()) {
            kf.value.blockState = bsSelector.getSelected();
            dirty = true;
        }

        ImGui.separator();

        int[] pBlockPos = new int[]{ blockPos.getX(), blockPos.getY(), blockPos.getZ() };
        boolean changed = ImGui.dragInt3("Block Pos", pBlockPos);

        dirty |= changed;
        if (changed)
            kf.value.blockPos = new BlockPos(pBlockPos[0], pBlockPos[1], pBlockPos[2]);

        if (dirty)
            onChangeFunc.accept(kf, kf.ms);

        return dirty;
    }

    @Override
    public long moveKeyframe(long fromMs, long toMs) {
        toMs = super.moveKeyframe(fromMs, toMs);

        // We didn't move it
        if (toMs < 0) return -1;

        Keyframe moved = getKeyframeBeforeOrAt(toMs);
        if (moved == null)
            return toMs;

        onChangeFunc.accept(moved, fromMs);

        return toMs;
    }

    public static class Value {
        public BlockState blockState = Blocks.STONE.defaultBlockState();
        public BlockPos blockPos = BlockPos.ZERO;

        public Value() {}

        public Value(BlockState blockState, BlockPos blockPos) {
            this.blockState = blockState;
            this.blockPos = blockPos;
        }
    }
}
