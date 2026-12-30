package teddy.director.client.mixin.audio;

import net.minecraft.client.resources.sounds.SoundEventRegistration;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import teddy.director.client.playback.sound.SoundLookup;

import java.util.List;

@Mixin(targets = "net.minecraft.client.sounds.SoundManager$Preparations")
public abstract class SoundManager$PreparationsMixin {
    @Inject(method = "<init>", at = @At("HEAD"))
    private static void director$resetLookup(CallbackInfo ci) {
        SoundLookup.reset();
    }

    @Inject(method = "handleRegistration", at = @At("HEAD"))
    private void director$updateLookup(Identifier eventLocation, SoundEventRegistration soundEventRegistration, CallbackInfo ci) {
        SoundLookup.register(eventLocation, List.copyOf(soundEventRegistration.getSounds()));
    }
}
