package teddy.director.client.data.track.property;

import imgui.ImGui;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import teddy.director.client.data.track.AbstractTarget;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.function.Function;

public class Vec3PropertyTrack extends AbstractPropertyTrack<Vec3> {
    private float dragSpeed = 0.1f;
    private boolean convertToRadians = false;

    public Vec3PropertyTrack(
            TrackType type,
            AbstractTarget parentContainer,
            UpdateFunction<Vec3> updateFunction,
            Function<Keyframe, Boolean> additionalDraw
    ) {
        super(type, parentContainer, updateFunction, additionalDraw);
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
        Vec3 v = kf.value.scale(convertToRadians ? Mth.RAD_TO_DEG : 1);
        float[] value = new float[]{ (float)v.x(), (float)v.y(), (float)v.z() };

        if (ImGui.dragScalarN("Value", value, value.length, dragSpeed)) {
            kf.value = new Vec3(value[0], value[1], value[2])
                    .scale(convertToRadians ? Mth.DEG_TO_RAD : 1);

            callUpdateFunction(kf.ms);
        }
    }
}
