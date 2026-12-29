package teddy.director.client.playback.sound;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

public class EventSound extends AbstractSoundInstance {
    protected EventSound(Identifier soundEvent, Vec3 pos, float pitch, float volume) {
        super(soundEvent, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());

        this.x = pos.x();
        this.y = pos.y();
        this.z = pos.z();

        this.pitch = pitch;
        this.volume = volume;
    }
}
