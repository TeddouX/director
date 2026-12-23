package teddy.director.client.data.track;

import imgui.ImGui;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.NonNull;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.TimelineData;
import teddy.director.client.entity.DummyEntity;
import teddy.director.client.rendering.controller.ScenePlaybackController;
import teddy.director.client.screen.Freecam;
import teddy.director.client.screen.window.timeline.TimelineWindow;
import teddy.director.client.utils.imgui.ImGuiRendering;
import teddy.director.client.utils.imgui.Vec3Input;

import java.util.UUID;

public class DummyModelPartPosTrack extends AbstractDummyModelPartTrack<DummyModelPartPosTrack.Keyframe> {
    public static final String TYPE_ID = "dummy_model_part_pos";

    public DummyModelPartPosTrack(TimelineData parentTimeline) {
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

        Vec3 lerpedPos;
        if (before == null) {
            // We aren't between two keyframes, but before one
            lerpedPos = getDefaultModelPartPos();
        }
        else {
            if (after == null) after = before;

            float t = getLerpCoeff(before, after, ms);
            lerpedPos = before.position.lerp(after.position, t);
        }

        for (UUID controlledDummyUUID : controlledDummies) {
            DummyEntity dummyEntity = DirectorClient.getScenePlaybackController().getDummyEntity(controlledDummyUUID);
            if (dummyEntity == null) {
                controlledDummies.remove(controlledDummyUUID);
                continue;
            }

            dummyEntity.updateModelPartPos(getModelPartPath(), lerpedPos);
        }
    }

    @Override
    public @NonNull Keyframe createKeyframe(long ms) {
        Keyframe kf = new Keyframe(ms, this);
        kf.updateInputs();
        addKeyframe(ms, kf);
        return kf;
    }

    public static class Keyframe extends AbstractKeyframe {
        public Vec3 position = new Vec3(0, 0, 0);

        private final transient Vec3Input posInput = new Vec3Input("Position", 0.01f);

        public Keyframe() {
            super();
        }

        public Keyframe(long ms, DummyModelPartPosTrack parent) {
            super(ms, parent);
            setPositionToDefault();
        }

        @Override
        public void setParentTrack(AbstractTrack<?> track) {
            super.setParentTrack(track);
            setPositionToDefault();
        }

        @Override
        public void updateInputs() {
            posInput.setValue(position.multiply(1, -1, 1));
        }

        @Override
        protected void drawImGuiWindowContents() {
            ImGui.separatorText("Edit model part position");

            // +Y is down
            boolean dirty = posInput.draw(pos -> position = pos.multiply(1, -1, 1));
            dirty |= drawGizmo();

            if (ImGui.button("Reset to default")) {
                position = ((DummyModelPartPosTrack) getParentTrack()).getDefaultModelPartPos();
                updateInputs();

                dirty = true;
            }

            if (dirty)
                TimelineWindow.playhead.setMs(ms);
        }

        private void setPositionToDefault() {
            ModelPart modelPart = ((DummyModelPartPosTrack) getParentTrack()).getModelPart();
            position = new Vec3(modelPart.x, modelPart.y, modelPart.z);
        }

        private boolean drawGizmo() {
            DummyModelPartPosTrack parentTrack = (DummyModelPartPosTrack) getParentTrack();
            if (parentTrack.controlledDummies.isEmpty()) return false;

            ScenePlaybackController controller = DirectorClient.getScenePlaybackController();
            DummyEntity dummyEntity = controller.getDummyEntity(parentTrack.controlledDummies.getFirst());
            if (dummyEntity == null) return false;

            Vec3 dummyPos = dummyEntity.position();
            Vec3 worldPos = position.scale(1f/16).multiply(1, -1, 1).add(dummyPos);
            if (!Freecam.isInFront(worldPos))
                return false;

            Matrix4f newModel = ImGuiRendering.drawTGizmo(
                    Freecam.viewMat.get(new float[16]),
                    Freecam.projMat.get(new float[16]),
                    Freecam.getModelMat(worldPos)
            );

            if (newModel == null) return false;

            worldPos = ImGuiRendering.getTranslation(newModel, Freecam.pos);
            position = worldPos.subtract(dummyPos).scale(16f).multiply(1, -1, 1);
            updateInputs();

            return true;
        }
    }
}
