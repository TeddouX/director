package teddy.director.client.mixin.model_part;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import teddy.director.client.DirectorClient;
import teddy.director.client.entity.rendering.DirectorLivingEntityRenderState;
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

        if (!(state instanceof DirectorLivingEntityRenderState access))
            return;

        DummyEntityAnimationState animState = access.director$getAnimState();
        if (animState == null || animState.partPositions == null || animState.partRotations == null)
            return;

        Map<String, ModelPart> partLookup = ModelPartLookup.getModelParts(model);
        animState.partPositions.forEach((path, transform) -> {
            ModelPart part = partLookup.get(path);
            if (part == null) return;

            Vec3 p = transform.pos();
            if (transform.useOffset()) {
                part.x += (float)p.x();
                part.y += (float)p.y();
                part.z += (float)p.z();
            }
            else {
                part.x = (float)p.x();
                part.y = (float)p.y();
                part.z = (float)p.z();
            }
        });

        animState.partRotations.forEach((path, transform) -> {
            ModelPart part = partLookup.get(path);
            if (part == null) return;

            Vec3 p = transform.pos();
            if (transform.useOffset()) {
                part.xRot += (float)p.x();
                part.yRot += (float)p.y();
                part.zRot += (float)p.z();
            }
            else {
                part.xRot = (float)p.x();
                part.yRot = (float)p.y();
                part.zRot = (float)p.z();
            }
        });
    }
}
