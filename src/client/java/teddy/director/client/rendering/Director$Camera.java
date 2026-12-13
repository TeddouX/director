package teddy.director.client.rendering;

import net.minecraft.world.phys.Vec3;

public interface Director$Camera {
    void director$setPosition(Vec3 pos);
    void director$setRotation(float yaw, float pitch);
    void director$overrideTransform();
}
