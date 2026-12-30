package teddy.director.client.mixin.custom_camera;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import teddy.director.client.DirectorClient;
import teddy.director.client.rendering.DirectorCamera;
import teddy.director.client.rendering.RenderState;
import teddy.director.client.screen.Freecam;
import teddy.director.client.rendering.Rotation2D;

@Mixin(Camera.class)
public abstract class CameraMixin implements DirectorCamera {
    @Unique private boolean director$overrideTransform = false;
    @Unique private Vec3 director$pos = Vec3.ZERO;
    @Unique private Rotation2D director$rot = Rotation2D.zero();

    @Shadow protected abstract void setPosition(Vec3 position);
    @Shadow protected abstract void setRotation(final float yRot, final float xRot);

    @WrapOperation(
            method = "update",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Camera;alignWithEntity(F)V"
            )
    )
    private void director$setPosAndRot(Camera self, float partialTicks, Operation<Void> original) {
        if (director$overrideTransform) {
            setRotation(director$rot.getYawDeg(), director$rot.getPitchDeg());
            setPosition(director$pos);

            director$overrideTransform = false;
        }
        else {
            original.call(self, partialTicks);
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void director$captureProjMat(CameraRenderState cameraState, float cameraEntityPartialTicks, CallbackInfo ci) {
        RenderState renderState = DirectorClient.renderState;
        if (!renderState.renderingUsingRenderCam) {
            Freecam.projMat = cameraState.projectionMatrix;
            Freecam.viewMat = cameraState.viewRotationMatrix;
        }

        if (cameraState.smartCull)
            cameraState.smartCull = !renderState.shouldRenderScene;
    }

    @Override
    public void director$setRotation(Rotation2D rot) {
        director$rot = rot;
    }

    @Override
    public void director$setPosition(Vec3 pos) {
        director$pos = pos;
    }

    @Override
    public void director$overrideTransform() {
        director$overrideTransform = true;
    }
}
