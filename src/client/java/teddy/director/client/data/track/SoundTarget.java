package teddy.director.client.data.track;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.TimelineData;
import teddy.director.client.data.track.property.AbstractPropertyTrack;
import teddy.director.client.data.track.property.PlaySoundTrack;
import teddy.director.client.data.track.property.TrackType;
import teddy.director.client.playback.sound.BasicSound;
import teddy.director.client.playback.sound.EventSound;

import java.util.ArrayList;
import java.util.List;

public class SoundTarget extends AbstractTarget {
    public static final String ID = "sound";

    private int lastPlaySoundTick = -1;
    private int lastAppliedPlaySoundTick = -1;
    private List<PlayingSound> playingSounds = new ArrayList<>();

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
                        .shouldSnapToTicks(true)
        );
    }

    public void updatePlaySound(long ms, PlaySoundTrack track) {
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
        if (kf == null) return;
        // Reached the end of the track
        if (kf.getTick() != tick) return;


        SoundInstance soundInstance = kf.value.soundLocation == null
                ? new EventSound(kf.value.soundEvent, kf.value.pos, kf.value.pitch, kf.value.volume)
                : new BasicSound(kf.value.cachedSound, kf.value.pos, kf.value.pitch, kf.value.volume);

        playingSounds.add(new PlayingSound(soundInstance, tick));

        DirectorClient.getSoundPlaybackController().getSoundManager().play(soundInstance);

        lastAppliedPlaySoundTick = tick;
    }

    private record PlayingSound(SoundInstance soundInstance, int tickStarted) {}
}
