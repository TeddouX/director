package teddy.director.client.mixin.emergency_save;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import teddy.director.client.DirectorClient;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(
            method = "emergencySave",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/util/MemoryReserve;release()V",
                    shift = At.Shift.AFTER
            )
    )
    private void director$saveMovieOnCrash(CallbackInfo ci) {
        if (!DirectorClient.isActive()) return;

        try {
            if (DirectorClient.currentMovie != null)
                DirectorClient.currentMovie.save();
        } catch (Throwable _) {
        }
    }
}
