package teddy.director.client.mixin.limit_framerate;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import teddy.director.client.recording.RenderClock;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
    @Inject(method = "handleSetTime", at = @At("HEAD"), cancellable = true)
    private void ignoreTimeSync(ClientboundSetTimePacket packet, CallbackInfo ci) {
        if (RenderClock.active)
            ci.cancel();
    }
}
