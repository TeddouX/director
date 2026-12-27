package teddy.director.client.rendering;

import net.minecraft.world.phys.Vec3;
import teddy.director.client.utils.Rotation2D;

public interface Director$Camera {
    void director$setPosition(Vec3 pos);
    void director$setRotation(Rotation2D rot);
    void director$overrideTransform();
}
