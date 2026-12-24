package teddy.director.client.data.track.property;

import net.minecraft.world.phys.Vec3;
import teddy.director.client.data.track.AbstractTrackContainer;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public class Vec3PropertyTrack extends AbstractPropertyTrack<Vec3> {
    public Vec3PropertyTrack(TrackType type, AbstractTrackContainer parentContainer, UpdateFunction<Vec3> updateFunction) {
        super(type, parentContainer, updateFunction);
    }

    @Override
    protected void saveKeyframe(Keyframe kf, DataOutputStream out) throws IOException {
        out.writeLong(kf.ms);
        out.writeFloat((float)kf.value.x());
        out.writeFloat((float)kf.value.y());
        out.writeFloat((float)kf.value.z());
    }

    @Override
    protected Keyframe loadKeyframe(DataInputStream in) throws IOException {
        long ms = in.readLong();
        double x = in.readFloat();
        double y = in.readFloat();
        double z = in.readFloat();
        return new Keyframe(ms, new Vec3(x, y, z));
    }

    @Override
    public void drawKeyframeWindowCustom(Keyframe kf) {

    }
}
