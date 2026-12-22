package teddy.director.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.SectionUpdateTracker;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import teddy.director.client.DirectorClient;
import teddy.director.client.screen.DirectorScreen;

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
        if (!DirectorClient.shouldRenderScene) {
            original.call(instance);
            return;
        }

        if (DirectorClient.renderingLevelCustom && !DirectorClient.renderingUsingRenderCam)
            original.call(instance);
    }
}
