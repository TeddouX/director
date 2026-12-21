package teddy.director.client.mixin;

import net.minecraft.client.renderer.SectionOcclusionGraph;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import teddy.director.client.DirectorClient;
import teddy.director.client.screen.DirectorScreen;

@Mixin(SectionOcclusionGraph.class)
public abstract class SectionOcclusionGraphMixin {
    @Inject(method = "consumeFrustumUpdate", at = @At("HEAD"), cancellable = true)
    private void director$stopConsumingFrustumUpdate(CallbackInfoReturnable<Boolean> cir) {
        if (!DirectorScreen.active) return;

        if (!DirectorClient.renderingLevelCustom || DirectorClient.renderingUsingRenderCam)
            cir.cancel();
    }
}
