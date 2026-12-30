package teddy.director.client.mixin.custom_camera.ignore_culling;

import net.minecraft.client.renderer.SectionOcclusionGraph;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import teddy.director.client.DirectorClient;
import teddy.director.client.rendering.RenderState;

@Mixin(SectionOcclusionGraph.class)
public abstract class SectionOcclusionGraphMixin {
    @Inject(method = "consumeFrustumUpdate", at = @At("HEAD"), cancellable = true)
    private void director$stopConsumingFrustumUpdate(CallbackInfoReturnable<Boolean> cir) {
        RenderState renderState = DirectorClient.renderState;
        if (!renderState.shouldRenderScene) return;

        if (!renderState.renderingLevelCustom || renderState.renderingUsingRenderCam)
            cir.cancel();
    }
}
