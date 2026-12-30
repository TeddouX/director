package teddy.director.client.data.track;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.TimelineData;
import teddy.director.client.data.sound.OGGSample;
import teddy.director.client.data.track.property.AbstractPropertyTrack;
import teddy.director.client.data.track.property.PlayMusicTrack;
import teddy.director.client.data.track.property.PlaySoundTrack;
import teddy.director.client.data.track.property.TrackType;
import teddy.director.client.memory.TrackedAllocations;
import teddy.director.client.playback.event.OneTimePlaybackPausedListeners;
import teddy.director.client.playback.sound.BasicSound;
import teddy.director.client.playback.sound.EventSound;
import teddy.director.client.utils.Scheduler;

import java.util.ArrayList;
import java.util.List;

public class SoundTarget extends AbstractTarget {
    public static final String ID = "sound";

    private int lastPlaySoundTick = -1;
    private int lastAppliedPlaySoundTick = -1;
    private final List<PlayingSound> playingSounds = new ArrayList<>();

    private int alSource = 0;
    private int currentAlBuffer = 0;
    private long lastPlayMusicMs = -1;
    private long playMusicBlipEnd = 0;
    private boolean listenerAdded = false;

    public SoundTarget(TimelineData parentTimeline) {
        super(parentTimeline);
    }

    @Override
    public String getID() {
        return ID;
    }

    @Override
    protected List<AbstractPropertyTrack<?>> initProperties() {
        return List.of(
                new PlaySoundTrack(TrackType.PLAY_SOUND, this, (ms, track) -> updatePlaySound(ms, (PlaySoundTrack) track))
                        .shouldSnapToTicks(true),

                new PlayMusicTrack(TrackType.PLAY_MUSIC, this, (ms, track) -> updatePlayMusic(ms, (PlayMusicTrack) track), this::stopMusic)
        );
    }

    private void updatePlaySound(long ms, PlaySoundTrack track) {
        int tick = msToTick(ms);
        if (tick == lastPlaySoundTick) return;
        lastPlaySoundTick = tick;

        SoundManager soundManager = DirectorClient.getSoundPlaybackController().getSoundManager();
        if (tick < lastAppliedPlaySoundTick) {
            for (PlayingSound sound : new ArrayList<>(playingSounds)) {
                if (sound.tickStarted < tick)
                    continue;

                soundManager.stop(sound.soundInstance);
                playingSounds.remove(sound);
            }
        }

        var kf = track.getKeyframeBeforeOrAt(ms);
        if (kf == null || kf.value.soundEvent == null) return;
        // Reached the end of the track
        if (kf.getTick() != tick) return;

        SoundInstance soundInstance = kf.value.soundLocation == null
                ? new EventSound(kf.value.soundEvent, kf.value.pos, kf.value.pitch, kf.value.volume)
                : new BasicSound(kf.value.cachedSound, kf.value.pos, kf.value.pitch, kf.value.volume);

        playingSounds.add(new PlayingSound(soundInstance, tick));

        DirectorClient.getSoundPlaybackController().getSoundManager().play(soundInstance);

        lastAppliedPlaySoundTick = tick;
    }

    private void updatePlayMusic(long ms, PlayMusicTrack track) {
        var kf = track.getKeyframeBeforeOrAt(ms);
        if (kf == null || kf.value.cachedSample == null) return;

        boolean playing = DirectorClient.getScenePlaybackController().playbackRunning();
        if (playing && !listenerAdded) {
            OneTimePlaybackPausedListeners.add(this::pauseMusic);
            listenerAdded = true;
        }

        OGGSample sample = kf.value.cachedSample;
        long endAtMs = kf.value.endAtMs;
        float pitch = kf.value.pitch;
        float gain = kf.value.gain;

        float offsetMs = (ms - kf.ms) * pitch;
        float offsetSec = offsetMs / 1000;
        if ((endAtMs != -1 && offsetMs >= endAtMs) || offsetSec >= sample.getLengthSec()) {
            stopMusic();
            return;
        }

        if (alSource == 0) {
            alSource = AL10.alGenSources();

            AL10.alSourcei(alSource, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
            AL10.alSourcef(alSource, AL10.AL_ROLLOFF_FACTOR, 0);
            AL10.alSourcef(alSource, AL10.AL_PITCH, pitch);
            AL10.alSourcef(alSource, AL10.AL_GAIN, gain);
            TrackedAllocations.addAlSource(alSource);

            currentAlBuffer = 0;
        }

        if (currentAlBuffer != sample.getAlBuffer()) {
            AL10.alSourceStop(alSource);
            currentAlBuffer = sample.getAlBuffer();
            AL10.alSourcei(alSource, AL10.AL_BUFFER, currentAlBuffer);
        }

        boolean stopped = AL10.alGetSourcei(alSource, AL10.AL_SOURCE_STATE) != AL10.AL_PLAYING;
        float actualOffsetSec = AL10.alGetSourcef(alSource, AL11.AL_SEC_OFFSET);

        if (!playing || stopped || Math.abs(actualOffsetSec - offsetSec) > 0.08f * pitch) {
            AL10.alSourcef(alSource, AL11.AL_SEC_OFFSET, offsetSec);

            if (stopped)
                AL10.alSourcePlay(alSource);
        }

        if (!playing)
            Scheduler.schedule(1, this::pauseMusic);
    }

    private void pauseMusic() {
        if (alSource == 0) return;

        AL10.alSourceStop(alSource);

        listenerAdded = false;
    }

    private void stopMusic() {
        if (alSource == 0) return;

        AL10.alSourceStop(alSource);
        TrackedAllocations.deleteAlSource(alSource);

        alSource = 0;
        currentAlBuffer = 0;
        listenerAdded = false;
    }

    private record PlayingSound(SoundInstance soundInstance, int tickStarted) {}
}
