package teddy.director.client.data.track.property;

import net.minecraft.world.phys.Vec3;
import teddy.director.client.data.track.AbstractTarget;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.function.Consumer;

public class Vec3PropertyTrack extends AbstractPropertyTrack<Vec3> {
    public Vec3PropertyTrack(
            TrackType type,
            AbstractTarget parentContainer,
            UpdateFunction<Vec3> updateFunction,
            Consumer<Keyframe> additionalDraw
    ) {
        super(type, parentContainer, updateFunction, additionalDraw);
    }

    @Override
    protected void saveKeyframe(Keyframe kf, DataOutputStream out) throws IOException {
        out.writeFloat((float)kf.value.x());
        out.writeFloat((float)kf.value.y());
        out.writeFloat((float)kf.value.z());
    }

    @Override
    protected Keyframe loadKeyframe(long kfMs, DataInputStream in) throws IOException {
        double x = in.readFloat();
        double y = in.readFloat();
        double z = in.readFloat();
        return new Keyframe(kfMs, new Vec3(x, y, z));
    }

    @Override
    protected Keyframe createKeyframe(long ms) {
        return new Keyframe(ms, Vec3.ZERO);
    }

    @Override
    protected void drawKeyframeEditData(Keyframe kf) {

    }
}
