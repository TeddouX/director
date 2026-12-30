package teddy.director.client.mixin.environment_override;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import teddy.director.client.DirectorClient;
import teddy.director.client.playback.EnvironmentState;

@Mixin(Level.class)
public abstract class LevelMixin {
    @Inject(method = "getRainLevel", at = @At("HEAD"), cancellable = true)
    private void director$overrideRain(float a, CallbackInfoReturnable<Float> cir) {
        EnvironmentState state = DirectorClient.getEnvironmentState();
        if (DirectorClient.renderState.shouldRenderScene && (Object) this instanceof ClientLevel)
            cir.setReturnValue(state.rain);
    }

    @Inject(method = "getThunderLevel", at = @At("HEAD"), cancellable = true)
    private void director$overrideThunder(float a, CallbackInfoReturnable<Float> cir) {
        EnvironmentState state = DirectorClient.getEnvironmentState();
        if (DirectorClient.renderState.shouldRenderScene && (Object) this instanceof ClientLevel)
            cir.setReturnValue(state.thunder);
    }
}
