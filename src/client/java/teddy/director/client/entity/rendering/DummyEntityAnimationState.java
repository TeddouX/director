package teddy.director.client.entity.rendering;

import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public class DummyEntityAnimationState {
    public Map<String, Vec3> partRotations = new HashMap<>();
    public Map<String, PartPos> partPositions = new HashMap<>();

    public record PartPos(Vec3 pos, boolean useOffset) {}
}
