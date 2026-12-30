package teddy.director.client.mixin.custom_render;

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
import teddy.director.client.recording.RenderClock;
import teddy.director.client.rendering.RenderCamera;
import teddy.director.client.rendering.RenderState;
import teddy.director.client.screen.Freecam;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Unique private RenderTarget director$renderTarget;

    @Shadow @Final private RenderTarget mainRenderTarget;
    @Shadow @Final private GlobalSettingsUniform globalSettingsUniform;
    @Shadow @Final private GameRenderState gameRenderState;
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private Lightmap lightmap;
    @Shadow @Final private FogRenderer fogRenderer;
    @Shadow @Final private RenderBuffers renderBuffers;
    @Shadow @Final private CrossFrameResourcePool resourcePool;

    @Shadow public abstract void renderLevel(DeltaTracker deltaTracker);
    @Shadow public abstract void resize(int width, int height);
    @Shadow public abstract RenderTarget mainRenderTarget();
    @Shadow public abstract void update(DeltaTracker deltaTracker);
    @Shadow public abstract void extract(DeltaTracker deltaTracker, boolean advanceGameTime);

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void director$render(final DeltaTracker deltaTracker, final boolean advanceGameTime, CallbackInfo ci) {
        RenderState renderState = DirectorClient.renderState;
        if (!renderState.shouldRenderScene) return;

        long deltaMs = DirectorClient.isRenderingMovie()
                ? Math.round((1 / (double) RenderClock.fps) * 1000)
                : Math.round(deltaTracker.getRealtimeDeltaTicks() * 50f);

        DirectorClient.getScenePlaybackController().frame(deltaMs);

        renderState.renderingLevelCustom = true;

        RenderCamera renderCam = renderState.renderCamera;
        if (renderCam != null && (renderCam.active || DirectorClient.isRenderingMovie())) {
            renderCam.updateMcCam(minecraft);

            SkyRendererAccessor skyRenderer = (SkyRendererAccessor) minecraft.levelRenderer.skyRenderer();
            skyRenderer.director$setRenderTarget(renderState.renderCamera.getRenderTarget());

            director$renderUsingRenderCamera(deltaTracker, renderCam, renderState);

            renderCam.fixRenderTargetAlpha();
            skyRenderer.director$setRenderTarget(mainRenderTarget());
        }

        if (DirectorClient.isRenderingMovie()) {
            director$clearRenderTarget(mainRenderTarget());
        }
        else  {
            Freecam.update(minecraft);

            director$customRender(deltaTracker);
        }

        renderState.renderingLevelCustom = false;

        ci.cancel();
    }

    @Inject(method = "mainRenderTarget", at = @At("HEAD"), cancellable = true)
    private void director$overrideRenderTarget(CallbackInfoReturnable<RenderTarget> cir) {
        if (director$renderTarget == null)
            director$renderTarget = mainRenderTarget;

        cir.setReturnValue(director$renderTarget);
    }

    @Unique
    private void director$renderUsingRenderCamera(final DeltaTracker deltaTracker, RenderCamera cam, RenderState renderState) {
        renderState.renderingUsingRenderCam = true;

        director$renderTarget = cam.getRenderTarget();
        director$customRender(deltaTracker);
        if (DirectorClient.isRenderingMovie())
            DirectorClient.getRecorder().captureFrame(cam);

        director$renderTarget = mainRenderTarget;

        renderState.renderingUsingRenderCam = false;
    }

    @Unique
    private void director$customRender(final DeltaTracker deltaTracker) {
        update(deltaTracker);
        extract(deltaTracker, true);

        WindowRenderState windowRenderState = gameRenderState.windowRenderState;
        if (windowRenderState.width != mainRenderTarget.width || windowRenderState.height != mainRenderTarget.height) {
            resize(windowRenderState.width, windowRenderState.height);
        }

        director$clearRenderTarget(mainRenderTarget());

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

    @Unique
    private void director$clearRenderTarget(RenderTarget target) {
        RenderSystem.getDevice()
                .createCommandEncoder()
                .clearColorAndDepthTextures(
                        target.getColorTexture(),
                        gameRenderState.guiRenderState.clearColorOverride,
                        target.getDepthTexture(),
                        0.0
                );
    }
}
