package teddy.director.client.mixin.access;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.clock.ClockTimeMarker;
import net.minecraft.world.timeline.Timeline;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(Timeline.class)
public interface TimelineAccessor {
    @Accessor("timeMarkers")
    Map<ResourceKey<ClockTimeMarker>, Timeline.TimeMarkerInfo> director$getTimeMarkers();
}
