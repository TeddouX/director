package teddy.director.client.data.track;

import teddy.director.client.data.TimelineData;
import teddy.director.client.data.track.property.AbstractPropertyTrack;
import teddy.director.client.data.track.property.FloatPropertyTrack;
import teddy.director.client.data.track.property.IntPropertyTrack;
import teddy.director.client.data.track.property.TrackType;

import java.util.List;

public class SceneEnvironmentTarget extends AbstractTarget {
    public static final String ID = "scene_environment";

    public SceneEnvironmentTarget(TimelineData parentTimeline) {
        super(parentTimeline);
    }

    @Override
    public String getID() {
        return ID;
    }

    @Override
    protected List<AbstractPropertyTrack<?>> initProperties() {
        return List.of(
                new IntPropertyTrack(TrackType.TIME_OF_DAY, this,
                        (ms, track) -> updateTimeOfDay(ms, (IntPropertyTrack) track),
                        (kf, _) -> {
                            return false;
                        },
                        () -> 6000
                ),

                new FloatPropertyTrack(
                        TrackType.RAIN, this,
                        (ms, track) -> updateRain(ms, (FloatPropertyTrack) track),
                        (kf, _) -> {
                            return false;
                        },
                        () -> 0f
                ),

                new FloatPropertyTrack(
                        TrackType.THUNDER, this,
                        (ms, track) -> updateWeather(ms, (FloatPropertyTrack) track),
                        (kf, _) -> {
                            return false;
                        },
                        () -> 0f
                )
        );
    }

    private void updateTimeOfDay(long ms, IntPropertyTrack track) {

    }

    private void updateRain(long ms, FloatPropertyTrack track) {

    }

    private void updateWeather(long ms, FloatPropertyTrack track) {

    }
}
