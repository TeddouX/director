package teddy.director.client.mixin.hide_player;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import teddy.director.client.DirectorClient;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void director$hidePlayer(
            E entity,
            Frustum culler,
            double camX, double camY, double camZ,
            CallbackInfoReturnable<Boolean> cir
    ) {
        boolean shouldRender = !DirectorClient.renderState.shouldRenderScene || DirectorClient.inGameHUD.isOpen();
        if (entity.getType() == EntityTypes.PLAYER && !shouldRender)
            cir.setReturnValue(false);
    }
}
