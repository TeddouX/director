package teddy.director.client.data.track;

import imgui.ImGui;
import teddy.director.client.DirectorClient;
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
                )
                        .speed(10f),

                new FloatPropertyTrack(
                        TrackType.RAIN, this,
                        (ms, track) -> updateRain(ms, (FloatPropertyTrack) track),
                        (_, _) -> {
                            ImGui.textDisabled("A value of 1 is full rain, 0.5 is light rain");
                            return false;
                        },
                        () -> 0f
                )
                        .min(0)
                        .max(1)
                        .speed(0.001f),

                new FloatPropertyTrack(
                        TrackType.THUNDER, this,
                        (ms, track) -> updateWeather(ms, (FloatPropertyTrack) track),
                        (_, _) -> {
                            ImGui.textDisabled("For a thunderstorm to appear, you need to also have rain.");
                            return false;
                        },
                        () -> 0f
                )
                        .min(0)
                        .max(1)
                        .speed(0.001f)
        );
    }

    private void updateTimeOfDay(long ms, IntPropertyTrack track) {
        var keyframes = track.getKeyframesAround(ms);
        if (keyframes == null) return;

        var before = keyframes.getBefore();
        var after = keyframes.getAfter();
        DirectorClient.getEnvironmentState().timeOverride = (long) before.easing.apply(
                getEaseCoeff(ms, before, after),
                before.easingParam1, before.easingParam2,
                before.value, after.value
        );
    }

    private void updateRain(long ms, FloatPropertyTrack track) {
        var keyframes = track.getKeyframesAround(ms);
        if (keyframes == null) return;

        var before = keyframes.getBefore();
        var after = keyframes.getAfter();
        DirectorClient.getEnvironmentState().rain = (float) before.easing.apply(
                getEaseCoeff(ms, before, after),
                before.easingParam1, before.easingParam2,
                before.value, after.value
        );
    }

    private void updateWeather(long ms, FloatPropertyTrack track) {
        var keyframes = track.getKeyframesAround(ms);
        if (keyframes == null) return;

        var before = keyframes.getBefore();
        var after = keyframes.getAfter();
        DirectorClient.getEnvironmentState().thunder = (float) before.easing.apply(
                getEaseCoeff(ms, before, after),
                before.easingParam1, before.easingParam2,
                before.value, after.value
        );
    }
}
