package teddy.director.client.data.track.property;

import imgui.ImGui;
import teddy.director.client.data.track.AbstractTarget;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.function.Function;

public class Rotation2DPropertyTrack extends AbstractPropertyTrack<Rotation2DPropertyTrack.Value> {
    private boolean negateY = false;

    public Rotation2DPropertyTrack(
            TrackType type,
            AbstractTarget parentContainer,
            UpdateFunction<Value> updateFunction,
            Function<Keyframe, Boolean> additionalDraw
    ) {
        super(type, parentContainer, updateFunction, additionalDraw);
    }

    public Rotation2DPropertyTrack negateY(boolean b) {
        negateY = b;
        return this;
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
        float[] pYaw = new float[]{ kf.value.yaw };
        float[] pPitch = new float[]{ kf.value.pitch };

        boolean changed = ImGui.dragFloat("Yaw", pYaw, 0.2f, -180f, 180f);
        changed |= ImGui.dragFloat("Pitch", pPitch, 0.1f, -90f, 90f);

        if (changed) {
            kf.value.yaw = pYaw[0];
            kf.value.pitch = negateY ? -pPitch[0] : pPitch[0];

            callUpdateFunction(kf.ms);
        }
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
