package teddy.director.client.data.track;

import net.minecraft.client.resources.sounds.SoundInstance;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.TimelineData;
import teddy.director.client.data.sound.OGGSample;
import teddy.director.client.data.track.property.*;
import teddy.director.client.memory.TrackedAllocations;
import teddy.director.client.playback.event.OneTimePlaybackPausedListeners;
import teddy.director.client.playback.sound.BasicSound;
import teddy.director.client.playback.sound.EventSound;
import teddy.director.client.playback.sound.ReplayedSound;
import teddy.director.client.utils.Scheduler;

import java.util.ArrayList;
import java.util.List;

public class SoundTarget extends AbstractTarget {
    public static final String ID = "sound";

    private int lastPlaySoundTick = -1;
    private int lastAppliedPlaySoundTick = -1;
    private final List<PlayingSound> playingSounds = new ArrayList<>();

    private int lastPlayRecordedSoundTick = -1;
    private int lastAppliedPlayRecordedSoundTick = -1;
    private final List<PlayingSound> playingRecordedSounds = new ArrayList<>();

    private int alSource = 0;
    private int currentAlBuffer = 0;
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

                new PlayMusicTrack(TrackType.PLAY_MUSIC, this, (ms, track) -> updatePlayMusic(ms, (PlayMusicTrack) track), this::stopMusic),

                new RecordedSoundsTrack(TrackType.RECORDED_SOUNDS, this, (ms, track) -> updateRecordedSounds(ms, (RecordedSoundsTrack) track))
        );
    }

    private void updatePlaySound(long ms, PlaySoundTrack track) {
        int tick = msToTick(ms);
        if (tick == lastPlaySoundTick) return;
        lastPlaySoundTick = tick;

        clearPlayingSounds(tick, lastAppliedPlaySoundTick, playingSounds);

        var kf = track.getKeyframeBeforeOrAt(ms);
        if (kf == null || kf.value.soundEvent == null) return;
        // Reached the end of the track
        if (kf.getTick() != tick) return;

        SoundInstance soundInstance = kf.value.soundLocation == null
                ? new EventSound(kf.value.soundEvent, kf.value.pos, kf.value.pitch, kf.value.volume)
                : new BasicSound(kf.value.cachedSound, kf.value.pos, kf.value.pitch, kf.value.volume);

        playSound(soundInstance, tick, playingSounds);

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

    private void updateRecordedSounds(long ms, RecordedSoundsTrack track) {
        int tick = msToTick(ms);
        if (tick == lastPlayRecordedSoundTick) return;
        lastPlayRecordedSoundTick = tick;

        clearPlayingSounds(tick, lastAppliedPlayRecordedSoundTick, playingRecordedSounds);

        var kf = track.getKeyframeBeforeOrAt(ms);
        if (kf == null) return;
        // Reached the end of the track
        if (kf.getTick() != tick) return;

        SoundInstance soundInstance = new ReplayedSound(kf.value);

        playSound(soundInstance, tick, playingRecordedSounds);

        lastAppliedPlayRecordedSoundTick = tick;
    }

    private void clearPlayingSounds(int tick, int lastAppliedTick, List<PlayingSound> sounds) {
        if (tick < lastAppliedTick) {
            for (PlayingSound sound : new ArrayList<>(sounds)) {
                if (sound.tickStarted < tick)
                    continue;

                DirectorClient.getSoundPlaybackController().getSoundManager().stop(sound.soundInstance);
                sounds.remove(sound);
            }
        }
    }

    private void playSound(SoundInstance sound, int tick, List<PlayingSound> sounds) {
        sounds.add(new PlayingSound(sound, tick));
        DirectorClient.getSoundPlaybackController().getSoundManager().play(sound);
    }

    private record PlayingSound(SoundInstance soundInstance, int tickStarted) {}
}
