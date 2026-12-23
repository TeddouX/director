package teddy.director.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import teddy.director.client.DirectorClient;
import teddy.director.client.entity.rendering.Director$LivingEntityRenderState;
import teddy.director.client.entity.rendering.DummyEntityAnimationState;
import teddy.director.client.entity.rendering.ModelPartLookup;

import java.util.Map;

@Mixin(ModelFeatureRenderer.class)
public abstract class ModelFeatureRendererMixin<S> {
    @WrapOperation(
            method = "prepareModel",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/model/Model;setupAnim(Ljava/lang/Object;)V"
            )
    )
    private void director$applyTransforms(Model<?> model, S state, Operation<Void> original) {
        original.call(model, state);

        if (!DirectorClient.renderState.shouldRenderScene) return;

        if (!(state instanceof Director$LivingEntityRenderState access))
            return;

        DummyEntityAnimationState animState = access.director$getAnimState();
        if (animState == null || animState.partPositions == null || animState.partRotations == null)
            return;

        Map<String, ModelPart> partLookup = ModelPartLookup.getModelParts(model);
        animState.partPositions.forEach((path, pos) -> {
            ModelPart part = partLookup.get(path);
            if (part == null) return;

            part.x = (float)pos.x();
            part.y = (float)pos.y();
            part.z = (float)pos.z();
        });

        animState.partRotations.forEach((path, rot) -> {
            ModelPart part = partLookup.get(path);
            if (part == null) return;

            part.xRot += (float)rot.x();
            part.yRot += (float)rot.y();
            part.zRot += (float)rot.z();
        });
    }
}
