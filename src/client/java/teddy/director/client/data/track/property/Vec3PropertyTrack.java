package teddy.director.client.data.track.property;

import imgui.ImGui;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import teddy.director.client.data.track.AbstractTarget;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public class Vec3PropertyTrack extends AbstractPropertyTrack<Vec3> {
    private float dragSpeed = 0.1f;
    private boolean convertToRadians = false;

    public Vec3PropertyTrack(
            TrackType type,
            AbstractTarget parentContainer,
            UpdateFunc<Vec3> updateFunction,
            @Nullable AdditionalDrawFunc<Vec3> additionalDraw
    ) {
        super(type, parentContainer, updateFunction, additionalDraw, () -> Vec3.ZERO);
    }

    public Vec3PropertyTrack dragSpeed(float v) {
        this.dragSpeed = v;
        return this;
    }

    public Vec3PropertyTrack convertToRadians(boolean b) {
        this.convertToRadians = b;
        return this;
    }

    @Override
    protected void saveKeyframe(Keyframe kf, DataOutputStream out) throws IOException {
        out.writeFloat((float)kf.value.x());
        out.writeFloat((float)kf.value.y());
        out.writeFloat((float)kf.value.z());
    }

    @Override
    protected Vec3 loadValue(DataInputStream in, int inVersion) throws IOException {
        double x = in.readFloat();
        double y = in.readFloat();
        double z = in.readFloat();
        return new Vec3(x, y, z);
    }

    @Override
    protected boolean drawKeyframeEditData(Keyframe kf) {
        Vec3 v = kf.value.scale(convertToRadians ? Mth.RAD_TO_DEG : 1);
        float[] value = new float[]{ (float)v.x(), (float)v.y(), (float)v.z() };

        if (ImGui.dragScalarN("Value", value, value.length, dragSpeed)) {
            kf.value = new Vec3(value[0], value[1], value[2])
                    .scale(convertToRadians ? Mth.DEG_TO_RAD : 1);

            return true;
        }

        return false;
    }

    @Override
    public boolean keyframesHaveEasing() {
        return true;
    }
}
