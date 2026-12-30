package teddy.director.client.mixin.custom_skin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import teddy.director.client.DirectorClient;
import teddy.director.client.entity.DummyEntity;

@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
    @Inject(
            method = "getTextureLocation(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)Lnet/minecraft/resources/Identifier;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void director$overrideSkin(AvatarRenderState state, CallbackInfoReturnable<Identifier> cir) {
        if (!DirectorClient.renderState.shouldRenderScene) return;

        ClientLevel level = Minecraft.getInstance().level;
        if (level == null)
            return;

        Entity entity = level.getEntity(state.id);
        if (!(entity instanceof DummyEntity dummyEntity))
            return;

        Identifier texture = DirectorClient.getSkinsController().getOverride(dummyEntity.data.skinUUID);
        if (texture != null)
            cir.setReturnValue(texture);
    }
}
