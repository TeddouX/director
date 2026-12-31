package teddy.director.client.data.track.property;

import imgui.ImGui;
import org.jspecify.annotations.Nullable;
import teddy.director.client.data.track.AbstractTarget;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.function.Supplier;

public class FloatPropertyTrack extends AbstractPropertyTrack<Float> {
    private float min = Float.MIN_VALUE;
    private float max = Float.MAX_VALUE;
    private float speed = 1f;

    public FloatPropertyTrack(TrackType type, AbstractTarget parentTarget, UpdateFunc<Float> updateFunc, @Nullable AdditionalDrawFunc<Float> additionalDrawFunc, Supplier<Float> defaultValSupplier) {
        super(type, parentTarget, updateFunc, additionalDrawFunc, defaultValSupplier);
    }

    public FloatPropertyTrack min(float min) {
        this.min = min;
        return this;
    }

    public FloatPropertyTrack max(float max) {
        this.max = max;
        return this;
    }

    public FloatPropertyTrack speed(float speed) {
        this.speed = speed;
        return this;
    }

    @Override
    protected void saveValue(Float value, DataOutputStream out) throws IOException {
        out.writeFloat(value);
    }

    @Override
    protected Float loadValue(DataInputStream in, int inVersion) throws IOException {
        return in.readFloat();
    }

    @Override
    protected boolean drawKeyframeValueEdit(Keyframe kf) {
        float[] pValue = new float[]{ kf.value };
        if (ImGui.dragFloat("Value", pValue, speed, min, max)) {
            kf.value = pValue[0];
            return true;
        }

        return false;
    }

    @Override
    public boolean keyframesHaveEasing() {
        return true;
    }
}
