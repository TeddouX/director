package teddy.director.client.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.TextureFilteringMethod;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.GlobalSettingsUniform;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.state.GameRenderState;
import net.minecraft.client.renderer.state.WindowRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import teddy.director.client.DirectorClient;
import teddy.director.client.mixin.access.SkyRendererAccessor;
import teddy.director.client.rendering.RenderCamera;
import teddy.director.client.rendering.RenderClock;
import teddy.director.client.rendering.ScenePlaybackController;
import teddy.director.client.screen.DirectorScreen;
import teddy.director.client.screen.Freecam;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow @Final private RenderTarget mainRenderTarget;
    @Shadow @Final private GlobalSettingsUniform globalSettingsUniform;
    @Shadow @Final private GameRenderState gameRenderState;
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private Lightmap lightmap;
    @Shadow @Final private FogRenderer fogRenderer;
    @Shadow @Final private RenderBuffers renderBuffers;
    @Shadow @Final private CrossFrameResourcePool resourcePool;

    @Shadow public abstract void renderLevel(DeltaTracker deltaTracker);
    @Shadow public abstract void extract(DeltaTracker deltaTracker, boolean advanceGameTime);
    @Shadow public abstract void update(DeltaTracker deltaTracker);
    @Shadow public abstract void resize(int width, int height);
    @Shadow public abstract RenderTarget mainRenderTarget();


    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void director$render(final DeltaTracker deltaTracker, final boolean advanceGameTime, CallbackInfo ci) {
        if (!DirectorScreen.active) return;

        DirectorClient.freezeCulling = true;

        RenderCamera renderCam = DirectorClient.renderCamera;
        if (renderCam != null && (renderCam.active || DirectorClient.renderingMovie)) {
            renderCam.updateMcCam(minecraft);

            DirectorClient.renderingUsingRenderCam = true;

            SkyRendererAccessor skyRenderer = (SkyRendererAccessor) minecraft.levelRenderer.skyRenderer();
            skyRenderer.director$setRenderTarget(DirectorClient.renderCamera.getRenderTarget());

            try {
                director$renderUsingRenderCamera(deltaTracker, renderCam);
            } finally {
                DirectorClient.renderingUsingRenderCam = false;

                renderCam.fixRenderTargetAlpha();
            }

            skyRenderer.director$setRenderTarget(mainRenderTarget());
        }

        Freecam.update(minecraft);
        director$renderLevelShort(deltaTracker);

        DirectorClient.freezeCulling = false;

        long deltaMs = DirectorClient.renderingMovie
                ? Math.round((1 / (double) RenderClock.fps) * 1000)
                : Math.round(deltaTracker.getRealtimeDeltaTicks() * 50f);

        ScenePlaybackController.frame(deltaMs);

        ci.cancel();
    }

    @Inject(method = "mainRenderTarget", at = @At("HEAD"), cancellable = true)
    private void director$overrideRenderTarget(CallbackInfoReturnable<RenderTarget> cir) {
        if (DirectorClient.renderingUsingRenderCam) {
            RenderCamera renderCam = DirectorClient.renderCamera;
            if (renderCam != null)
                cir.setReturnValue(renderCam.getRenderTarget());

            return;
        }

        cir.setReturnValue(this.mainRenderTarget);
    }

    @Unique
    private void director$renderUsingRenderCamera(final DeltaTracker deltaTracker, RenderCamera cam) {
        director$renderLevelShort(deltaTracker);
        if (DirectorClient.renderingMovie)
            DirectorClient.recorder.captureFrame(cam);
    }

    @Unique
    private void director$renderLevelShort(final DeltaTracker deltaTracker) {
        if (!DirectorClient.renderingUsingRenderCam) {
            update(deltaTracker);
            extract(deltaTracker, true);
        }

        WindowRenderState windowRenderState = gameRenderState.windowRenderState;
        if (windowRenderState.width != mainRenderTarget.width || windowRenderState.height != mainRenderTarget.height) {
            resize(windowRenderState.width, windowRenderState.height);
        }

        RenderSystem.getDevice()
                .createCommandEncoder()
                .clearColorAndDepthTextures(
                        mainRenderTarget().getColorTexture(),
                        gameRenderState.guiRenderState.clearColorOverride,
                        mainRenderTarget().getDepthTexture(),
                        0.0
                );

        globalSettingsUniform
                .update(
                        windowRenderState.width,
                        windowRenderState.height,
                        gameRenderState.optionsRenderState.glintStrength,
                        minecraft.level == null ? 0L : minecraft.level.getGameTime(),
                        deltaTracker,
                        gameRenderState.optionsRenderState.menuBackgroundBlurriness,
                        gameRenderState.levelRenderState.cameraRenderState.pos,
                        gameRenderState.optionsRenderState.textureFiltering == TextureFilteringMethod.RGSS
                );

        if (minecraft.level != null) {
            lightmap.render(gameRenderState.lightmapRenderState);
            renderLevel(deltaTracker);
        }

        fogRenderer.endFrame();
        RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(mainRenderTarget().getDepthTexture(), 0.0);
        renderBuffers.endFrame();
        resourcePool.endFrame();
        minecraft.levelRenderer.cloudRenderer().endFrame();
    }
}
