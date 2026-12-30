package teddy.director.client.data.track.property;

import imgui.ImGui;
import org.jspecify.annotations.Nullable;
import teddy.director.client.data.track.AbstractTarget;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.function.Supplier;

public class IntPropertyTrack extends AbstractPropertyTrack<Integer> {
    private float speed = 1f;

    public IntPropertyTrack(TrackType type, AbstractTarget parentTarget, UpdateFunc<Integer> updateFunc, @Nullable AdditionalDrawFunc<Integer> additionalDrawFunc, Supplier<Integer> defaultValSupplier) {
        super(type, parentTarget, updateFunc, additionalDrawFunc, defaultValSupplier);
    }

    public IntPropertyTrack setStepSpeed(float speed) {
        this.speed = speed;
        return this;
    }

    @Override
    protected void saveValue(Integer value, DataOutputStream out) throws IOException {
        out.writeInt(value);
    }

    @Override
    protected Integer loadValue(DataInputStream in, int inVersion) throws IOException {
        return in.readInt();
    }

    @Override
    protected boolean drawKeyframeValueEdit(Keyframe kf) {
        int[] pValue = new int[]{ kf.value };
        if (ImGui.dragInt("Value", pValue, speed)) {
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
