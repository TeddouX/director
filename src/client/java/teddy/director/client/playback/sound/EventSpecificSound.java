package teddy.director.client.playback.sound;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public class EventSpecificSound extends AbstractSoundInstance {
    protected EventSpecificSound(Sound sound, Vec3 pos, float pitch, float volume) {
        super(sound.getPath(), SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());

        this.sound = sound;
        this.x = pos.x();
        this.y = pos.y();
        this.z = pos.z();

        this.pitch = pitch;
        this.volume = volume;
    }

    @Override
    public @Nullable WeighedSoundEvents resolve(@NonNull SoundManager soundManager) {
        return new WeighedSoundEvents(getIdentifier(), null);
    }
}
