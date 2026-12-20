package teddy.director.client.data;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class BakedBlockStateData {
    public UUID uuid;
    public String name;
    public List<Change> changes = new ArrayList<>();

    public BakedBlockStateData(String name) {
        this.name = name;
    }

    public void saveBSChange(int tick, ResourceKey<Level> dim, BlockPos pos, BlockState oldBS, BlockState newBS) {
        changes.add(new Change(tick, dim, pos, oldBS, newBS, null, null));
    }

    public void save() {

    }

    public static void load() {
        
    }

    public record Change(
            int tick,
            ResourceKey<Level> dim,
            BlockPos pos,
            BlockState oldBS, BlockState newBS,
            @Nullable CompoundTag oldBE, @Nullable CompoundTag newBE
    ) { }
}
