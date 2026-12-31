package teddy.director.client.data.track;

import imgui.ImGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.clock.ClockTimeMarker;
import net.minecraft.world.timeline.Timeline;
import net.minecraft.world.timeline.Timelines;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.TimelineData;
import teddy.director.client.data.track.property.AbstractPropertyTrack;
import teddy.director.client.data.track.property.FloatPropertyTrack;
import teddy.director.client.data.track.property.IntPropertyTrack;
import teddy.director.client.data.track.property.TrackType;
import teddy.director.client.mixin.access.TimelineAccessor;
import teddy.director.client.playback.EnvironmentState;

import java.util.List;
import java.util.Map;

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
                            ClientLevel level = Minecraft.getInstance().level;
                            if (level == null) return false;

                            Holder<Timeline> timeline = level.registryAccess()
                                    .lookupOrThrow(Registries.TIMELINE)
                                    .getOrThrow(Timelines.OVERWORLD_DAY);


                            Map<ResourceKey<ClockTimeMarker>, Timeline.TimeMarkerInfo> timeMarkers =
                                    ((TimelineAccessor) timeline.value()).director$getTimeMarkers();

                            for (Map.Entry<ResourceKey<ClockTimeMarker>, Timeline.TimeMarkerInfo> entry : timeMarkers.entrySet()) {
                                ResourceKey<ClockTimeMarker> resourceKey = entry.getKey();
                                Timeline.TimeMarkerInfo timeMarker = entry.getValue();

                                if (!timeMarker.showInCommands()) continue;

                                String path = resourceKey.identifier().getPath();
                                String name = Character.toUpperCase(path.charAt(0)) + path.substring(1);
                                if (ImGui.button(name))
                                    kf.value = timeMarker.ticks();
                                ImGui.sameLine();
                            }

                            return false;
                        },
                        () -> 6000
                )
                        .speed(10f),

                new FloatPropertyTrack(TrackType.SKY_FACTOR, this, (ms, track) -> updateSkyFactor(ms, (FloatPropertyTrack) track), (_, _) -> {
                    ImGui.textDisabled("Set to any negative number if you want to disable the override");
                    return false;
                }, () -> 1f)
                        .min(-1f)
                        .max(10f)
                        .speed(0.001f),

                new FloatPropertyTrack(TrackType.RAIN, this, (ms, track) -> updateRain(ms, (FloatPropertyTrack) track), (_, _) -> {
                    ImGui.textDisabled("A value of 1 is full rain, 0.5 is light rain");
                    return false;
                }, () -> 0f)
                        .min(0f)
                        .max(1f)
                        .speed(0.001f),

                new FloatPropertyTrack(TrackType.THUNDER, this, (ms, track) -> updateWeather(ms, (FloatPropertyTrack) track), (_, _) -> {
                    ImGui.textDisabled("For a thunderstorm to appear, you need to also have rain.");
                    return false;
                }, () -> 0f)
                        .min(0f)
                        .max(1f)
                        .speed(0.001f)
        );
    }

    private void updateTimeOfDay(long ms, IntPropertyTrack track) {
        var keyframes = track.getKeyframesAround(ms);
        if (keyframes == null) return;

        var before = keyframes.getBefore();
        var after = keyframes.getAfter();

        EnvironmentState state = DirectorClient.getEnvironmentState();
        state.timeOverride = (long) before.easing.apply(
                getEaseCoeff(ms, before, after),
                before.easingParam1, before.easingParam2,
                before.value, after.value
        );

        state.lightmapDirty = true;
    }

    private void updateSkyFactor(long ms, FloatPropertyTrack track) {
        var keyframes = track.getKeyframesAround(ms);
        if (keyframes == null) return;

        var before = keyframes.getBefore();
        var after = keyframes.getAfter();
        EnvironmentState state = DirectorClient.getEnvironmentState();
        state.skyFactor = (float) before.easing.apply(
                getEaseCoeff(ms, before, after),
                before.easingParam1, before.easingParam2,
                before.value, after.value
        );

        state.lightmapDirty = true;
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
