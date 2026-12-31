package teddy.director.client.mixin.environment_override;

import net.minecraft.client.ClientClockManager;
import net.minecraft.core.Holder;
import net.minecraft.world.clock.WorldClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import teddy.director.client.DirectorClient;
import teddy.director.client.playback.EnvironmentState;

@Mixin(ClientClockManager.class)
public abstract class ClientClockManagerMixin {
    @Inject(method = "getTotalTicks", at = @At("RETURN"), cancellable = true)
    private void director$setTimeOfDay(Holder<WorldClock> definition, CallbackInfoReturnable<Long> cir) {
        EnvironmentState state = DirectorClient.getEnvironmentState();
        if (DirectorClient.renderState.shouldRenderScene)
            cir.setReturnValue(state.timeOverride);
    }
}
