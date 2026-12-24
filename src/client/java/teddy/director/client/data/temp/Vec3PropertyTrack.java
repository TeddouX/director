package teddy.director.client.data.temp;

import net.minecraft.world.phys.Vec3;

public class Vec3PropertyTrack extends AbstractPropertyTrack<Vec3> {
    public Vec3PropertyTrack(TrackType type) {
        super(type);
    }

    @Override
    protected void saveKeyframe(Keyframe kf) {

    }

    @Override
    protected Keyframe loadKeyframe() {
        return null;
    }


    @Override
    public void drawKeyframeWindowCustom(Keyframe kf) {

    }
}
