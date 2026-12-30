package teddy.director.client.mixin.capture_events;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import teddy.director.client.DirectorClient;

@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    @Inject(method = "destroyBlockProgress", at = @At("TAIL"))
    private void director$saveBreakProgress(int id, BlockPos pos, int progress, CallbackInfo ci) {
        DirectorClient.getBsPlaybackController().onBreakProgress((ClientLevel) (Object) this, id, pos, progress);
    }
}
