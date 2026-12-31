package teddy.director.client.mixin.environment_override;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import teddy.director.client.DirectorClient;
import teddy.director.client.playback.EnvironmentState;

@Mixin(LightmapRenderStateExtractor.class)
public abstract class LightmapRenderStateExtractorMixin {
    @Inject(method = "extract", at = @At("RETURN"))
    private void director$refreshLightmap(LightmapRenderState renderState, float partialTicks, CallbackInfo ci) {
        ClientLevel level = Minecraft.getInstance().level;
        EnvironmentState environmentState = DirectorClient.getEnvironmentState();
        if (level == null || !DirectorClient.renderState.shouldRenderScene || !environmentState.lightmapDirty)
            return;

        Vec3 pos = Minecraft.getInstance().gameRenderer.mainCamera().position();
        EnvironmentAttributeSystem attributes = level.environmentAttributes();
        attributes.invalidateTickCache();

        if (environmentState.skyFactor >= 0f)
            renderState.skyFactor = environmentState.skyFactor;
        else
            renderState.skyFactor = attributes.getDimensionValue(EnvironmentAttributes.SKY_LIGHT_FACTOR);

        renderState.skyLightColor = ARGB.vector3fFromRGB24(attributes.getValue(EnvironmentAttributes.SKY_LIGHT_COLOR, pos));
        renderState.needsUpdate = true;

        boolean renderingFreecam = DirectorClient.renderState.renderingLevelCustom && !DirectorClient.renderState.renderingUsingRenderCam;
        // Only set it to be not dirty when rendering the freecam
        environmentState.lightmapDirty = !renderingFreecam;
    }
}
