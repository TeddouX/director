package teddy.director.client.data.track.property;

import teddy.director.client.data.track.AbstractTarget;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.function.Consumer;

public class Rotation2DPropertyTrack extends AbstractPropertyTrack<Rotation2DPropertyTrack.Value> {
    public Rotation2DPropertyTrack(
            TrackType type,
            AbstractTarget parentContainer,
            UpdateFunction<Value> updateFunction,
            Consumer<Keyframe> additionalDraw
    ) {
        super(type, parentContainer, updateFunction, additionalDraw);
    }

    @Override
    protected void saveKeyframe(Keyframe kf, DataOutputStream out) throws IOException {
        out.writeFloat(kf.value.yaw);
        out.writeFloat(kf.value.pitch);
    }

    @Override
    protected Keyframe loadKeyframe(long kfMs, DataInputStream in) throws IOException {
        float yaw = in.readFloat();
        float pitch = in.readFloat();
        return new Keyframe(kfMs, new Value(yaw, pitch));
    }

    @Override
    protected Keyframe createKeyframe(long ms) {
        return new Keyframe(ms, new Value());
    }

    @Override
    protected void drawKeyframeEditData(Keyframe kf) {

    }

    public static class Value {
        public float yaw = 0f;
        public float pitch = 0f;

        public Value() {}

        public Value(float yaw, float pitch) {
            this.yaw = yaw;
            this.pitch = pitch;
        }
    }
}
