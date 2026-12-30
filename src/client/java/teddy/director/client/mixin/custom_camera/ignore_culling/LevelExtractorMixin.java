package teddy.director.client.mixin.custom_camera.ignore_culling;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.SectionUpdateTracker;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import teddy.director.client.DirectorClient;
import teddy.director.client.rendering.RenderState;

@Mixin(LevelExtractor.class)
public abstract class LevelExtractorMixin {
    @WrapOperation(
            method = "extract(Lnet/minecraft/client/DeltaTracker;Lnet/minecraft/client/Camera;F)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/SectionUpdateTracker$SectionDirtyState;setNotDirty()V"
            )
    )
    private void director$skipSetNotDirty(
            SectionUpdateTracker.SectionDirtyState instance,
            Operation<Void> original
    ) {
        RenderState renderState = DirectorClient.renderState;
        if (!renderState.shouldRenderScene) {
            original.call(instance);
            return;
        }

        boolean shouldDirty = DirectorClient.isRenderingMovie()
                ? renderState.renderingUsingRenderCam
                : !renderState.renderingUsingRenderCam;

        if (renderState.renderingLevelCustom && shouldDirty)
            original.call(instance);
    }
}
