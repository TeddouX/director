package teddy.director.client.mixin.limit_framerate;

import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import teddy.director.client.recording.RenderClock;

@Mixin(DeltaTracker.Timer.class)
public abstract class DeltaTrackerMixin {
    @ModifyVariable(
            method = "advanceGameTime(J)I",
            at = @At("HEAD"),
            argsOnly = true,
            name = "currentMs"
    )
    private long director$overrideAdvanceTime(long currentMs) {
        return RenderClock.active ? RenderClock.nowMs() : currentMs;
    }
}
