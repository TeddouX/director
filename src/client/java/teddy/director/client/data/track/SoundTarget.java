package teddy.director.client.data.track;

import teddy.director.client.data.TimelineData;
import teddy.director.client.data.track.property.AbstractPropertyTrack;
import teddy.director.client.data.track.property.PlaySoundTrack;
import teddy.director.client.data.track.property.TrackType;

import java.util.List;

public class SoundTarget extends AbstractTarget {
    public static final String ID = "sound";

    private int lastPlaySoundTick = -1;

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


    }
}
