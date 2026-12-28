package teddy.director.client.data.track.property;

import imgui.ImGui;
import org.jspecify.annotations.Nullable;
import teddy.director.client.data.track.AbstractTarget;
import teddy.director.client.rendering.Rotation2D;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public class Rotation2DPropertyTrack extends AbstractPropertyTrack<Rotation2D> {
    private boolean negateY = false;

    public Rotation2DPropertyTrack(
            TrackType type,
            AbstractTarget parentContainer,
            UpdateFunc<Rotation2D> updateFunction,
            @Nullable AdditionalDrawFunc<Rotation2D> additionalDraw
    ) {
        super(type, parentContainer, updateFunction, additionalDraw, Rotation2D::new);
    }

    public Rotation2DPropertyTrack negateY(boolean b) {
        negateY = b;
        return this;
    }

    @Override
    protected void saveKeyframe(Keyframe kf, DataOutputStream out) throws IOException {
        out.writeFloat(kf.value.getYawRad());
        out.writeFloat(kf.value.getPitchRad());
    }

    @Override
    protected Rotation2D loadValue(DataInputStream in, int inVersion) throws IOException {
        float yaw = in.readFloat();
        float pitch = in.readFloat();
        return Rotation2D.fromRad(yaw, pitch);
    }

    @Override
    protected boolean drawKeyframeEditData(Keyframe kf) {
        float sign = negateY ? -1f : 1f;
        float[] pYaw = new float[]{ kf.value.getYawDeg() };
        float[] pPitch = new float[]{ sign * kf.value.getPitchDeg() };

        boolean changed = ImGui.dragFloat("Yaw", pYaw, 0.2f, -180f, 180f);
        changed |= ImGui.dragFloat("Pitch", pPitch, 0.1f, -90f, 90f);

        if (changed) {
            kf.value.setYawDeg(pYaw[0]);
            kf.value.setPitchDeg(sign * pPitch[0]);
        }

        return changed;
    }

    @Override
    public boolean keyframesHaveEasing() {
        return true;
    }
}
