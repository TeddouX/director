package teddy.director.client.data.track;

import imgui.ImGui;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.NonNull;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.TimelineData;
import teddy.director.client.entity.DummyEntity;
import teddy.director.client.screen.Freecam;
import teddy.director.client.screen.window.timeline.TimelineWindow;
import teddy.director.client.utils.imgui.ImGuiRendering;
import teddy.director.client.utils.imgui.Vec3Input;

import java.util.UUID;

public class DummyModelPartRotTrack extends AbstractDummyModelPartTrack<DummyModelPartRotTrack.Keyframe> {
    public static final String TYPE_ID = "dummy_model_part_rot";

    public DummyModelPartRotTrack(TimelineData parentTimeline) {
        super(parentTimeline);
    }

    @Override
    public String getTypeID() {
        return TYPE_ID;
    }

    @Override
    public void update(long ms) {
        KeyframePair<Keyframe> keyframes = getKeyframesAround(ms);
        if (keyframes == null) return;

        Keyframe before = keyframes.before();
        Keyframe after = keyframes.after();

        Vec3 lerpedRot;
        if (before == after) {
            lerpedRot = after.rotation;
        }
        else {
            double t = getLerpCoeff(before, after, ms);
            lerpedRot = before.rotation.lerp(after.rotation, t);
        }

        for (UUID controlledDummyUUID : controlledDummies) {
            DummyEntity dummyEntity = DirectorClient.getScenePlaybackController().getDummyEntity(controlledDummyUUID);
            if (dummyEntity == null) {
                controlledDummies.remove(controlledDummyUUID);
                continue;
            }

            dummyEntity.updateModelPartRot(getModelPartPath(), lerpedRot, shouldUseOffset());
        }
    }

    @Override
    public @NonNull Keyframe createKeyframe(long ms) {
        Keyframe kf = new Keyframe(ms, this);
        addKeyframe(ms, kf);
        return kf;
    }

    public static class Keyframe extends AbstractKeyframe {
        public Vec3 rotation = new Vec3(0, 0, 0);

        private final transient Vec3Input rotInput = new Vec3Input("Rotation", 0.01f);

        public Keyframe() {
            super();
        }

        public Keyframe(long ms, DummyModelPartRotTrack parent) {
            super(ms, parent);
        }

        @Override
        public void updateInputs() {
            rotInput.setValue(rotation);
        }

        @Override
        protected void drawImGuiWindowContents() {
            ImGui.separatorText("Edit model part rotation");

            boolean dirty = rotInput.draw(pos -> rotation = pos);

            DummyModelPartRotTrack parentTrack = (DummyModelPartRotTrack) getParentTrack();
            boolean isOffset = parentTrack.shouldUseOffset();
            ImGui.textDisabled("The rotation uses %s. To change this, edit the track.".formatted(isOffset ? "offsets" : "absolute position"));

            dirty |= drawGizmo();

            if (ImGui.button("Reset to default")) {
                if (isOffset)
                    rotation = Vec3.ZERO;
                else
                    rotation = parentTrack.getDefaultModelPartRot();

                updateInputs();
                dirty = true;
            }

            if (dirty)
                TimelineWindow.playhead.setMs(ms);
        }

        private boolean drawGizmo() {
            DummyModelPartRotTrack parentTrack = (DummyModelPartRotTrack) getParentTrack();
            DummyEntity dummyEntity = parentTrack.getFirstDummyEntity();
            if (dummyEntity == null) return false;

            float bodyYaw = -dummyEntity.yBodyRot * Mth.DEG_TO_RAD;

            Vec3 dummyPos = dummyEntity.position();
            Vec3 partWorldPos = parentTrack.getDefaultModelPartPos()
                    .scale(1f/16)
                    .add(0, -1.501f, 0)
                    .multiply(-1, -1, 1)
                    .yRot(Mth.PI - bodyYaw)
                    .add(dummyPos);

            if (!Freecam.isInFront(partWorldPos))
                return false;

            Quaternionf parent = new Quaternionf().rotateY(bodyYaw).rotateX(Mth.PI);

            Vec3 defaultRot;
            if (parentTrack.shouldUseOffset())
                 defaultRot = parentTrack.getDefaultModelPartRot();
            else
                defaultRot = Vec3.ZERO;

            Quaternionf full = parent.rotateZYX(
                    (float)(defaultRot.z + rotation.z),
                    (float)(defaultRot.y + rotation.y),
                    (float)(defaultRot.x + rotation.x)
            );

            float[] modelMat = new Matrix4f()
                    .set(Freecam.getModelMat(partWorldPos))
                    .rotate(full)
                    .get(new float[16]);

            Matrix4f newModel = ImGuiRendering.drawRXRYRZGizmos(
                    Freecam.viewMat.get(new float[16]),
                    Freecam.projMat.get(new float[16]),
                    modelMat
            );

            if (newModel == null) return false;

            Vector3f euler = new Quaternionf(parent).conjugate()
                    .mul(newModel.getNormalizedRotation(new Quaternionf()))
                    .getEulerAnglesZYX(new Vector3f());

            rotation = rotation.add(new Vec3(euler.x, euler.y, euler.z));

            updateInputs();

            return true;
        }
    }
}
