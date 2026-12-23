package teddy.director.client.entity.rendering;

import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public class DummyEntityAnimationState {
    public Map<String, PartTransform> partRotations = new HashMap<>();
    public Map<String, PartTransform> partPositions = new HashMap<>();

    public record PartTransform(Vec3 pos, boolean useOffset) {}
}
