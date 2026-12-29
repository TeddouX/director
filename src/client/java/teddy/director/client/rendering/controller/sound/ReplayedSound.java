package teddy.director.client.rendering.controller.sound;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.valueproviders.ConstantFloat;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.SoundData;

public class ReplayedSound extends AbstractSoundInstance implements TickableSoundInstance {
    private final Identifier file;
    private final SoundData soundData;
    private boolean stopped = false;

    public ReplayedSound(SoundData data) {
        super(Identifier.parse(data.soundPath), SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());

        this.file = getIdentifier();
        this.soundData = data;

        SoundData.Frame firstFrame = data.getFirstFrame();
        x = firstFrame.x();
        y = firstFrame.y();
        z = firstFrame.z();

        volume = firstFrame.volume();
        pitch = firstFrame.pitch();
    }

    // Called so we can initialize the sound before it gets played
    @Override
    public @Nullable WeighedSoundEvents resolve(@NonNull SoundManager soundManager) {
        this.sound = new Sound(
                file,
                ConstantFloat.of(1f),
                ConstantFloat.of(1f),
                1,
                Sound.Type.FILE,
                false,
                false,
                16 // TODO
        );

        return new WeighedSoundEvents(file, null);
    }

    @Override
    public boolean isStopped() {
        return stopped;
    }

    @Override
    public void tick() {
        long now = DirectorClient.getScenePlaybackController().getCurrMs();

        SoundData.Frame current = null;
        for (SoundData.Frame f : soundData.frames) {
            if (f.tick() > now) break;
            current = f;
        }

        if (current != null) {
            x = current.x();
            y = current.y();
            z = current.z();

            volume = current.volume();
            pitch = current.pitch();
        }

        if (now > soundData.frames.getLast().tick())
            stopped = false;
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }
}
