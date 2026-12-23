package teddy.director.client.data.track;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import imgui.ImGui;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.NonNull;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.TimelineData;
import teddy.director.client.entity.DummyEntity;
import teddy.director.client.screen.Freecam;
import teddy.director.client.screen.window.timeline.TimelineWindow;
import teddy.director.client.utils.imgui.ImGuiRendering;
import teddy.director.client.utils.imgui.Vec3Input;

import java.util.UUID;

public class DummyPositionTrack extends AbstractTrack<DummyPositionTrack.Keyframe> {
    public static final String TYPE_ID = "dummy_position";

    public UUID controlledDummy = null;
    public boolean isOffset = false;

    public DummyPositionTrack(TimelineData parentTimeline) {
        super(parentTimeline);
    }

    @Override
    public void load(JsonObject obj, Gson gson) {
        super.load(obj, gson);

        controlledDummy = obj.has("controlled_dummy") ? UUID.fromString(obj.get("controlled_dummy").getAsString()) : null;
    }

    @Override
    public void save(JsonObject obj, Gson gson) {
        super.save(obj, gson);

        if (controlledDummy != null)
            obj.addProperty("controlled_dummy", controlledDummy.toString());
        obj.addProperty("is_offset", isOffset);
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
        if (before == after) {
            lerpedPos = after.position;
        }
        else {
            double t = getLerpCoeff(before, after, ms);
            lerpedPos = before.position.lerp(after.position, t);
        }

        DummyEntity dummyEntity = DirectorClient.getScenePlaybackController().getDummyEntity(controlledDummy);
        if (dummyEntity == null) {
            controlledDummy = null;
        }
        else {
            dummyEntity.setOldPosAndRot();

            if (isOffset)
                dummyEntity.setPos(dummyEntity.position().add(lerpedPos));
            else
                dummyEntity.setPos(lerpedPos);
        }
    }

    @Override
    public @NonNull Keyframe createKeyframe(long ms) {
        Keyframe kf = new Keyframe(ms, this);
        addKeyframe(ms, kf);

        if (controlledDummy != null) {
            DummyEntity dummyEntity = DirectorClient.getScenePlaybackController().getDummyEntity(controlledDummy);
            if (dummyEntity != null)
                kf.position = dummyEntity.position();
        }

        return kf;
    }

    @Override
    public void drawEditWindowContents() {
        ImGui.separatorText("Controlled Dummy");
        UUID selected = ImGuiRendering.drawDummySelectCombo(getParentScene().dummies, controlledDummy);
        if (selected != null)
            controlledDummy = selected;

        if (ImGui.checkbox("Use Offset ?", isOffset))
            isOffset = !isOffset;
    }

    public static class Keyframe extends AbstractKeyframe {
        private final transient Vec3Input posInput = new Vec3Input("Position", 0.01f);
        public Vec3 position;

        public Keyframe() {
            super();
        }

        public Keyframe(long ms, DummyPositionTrack parent) {
            super(ms, parent);
        }

        @Override
        public void updateInputs() {
            posInput.setValue(position);
        }

        @Override
        protected void drawImGuiWindowContents() {
            ImGui.separatorText("Edit dummy position");

            boolean dirty = posInput.draw(pos -> position = pos);

            if (((DummyPositionTrack)getParentTrack()).isOffset) {
                if (ImGui.button("Reset to default")) {
                    position = Vec3.ZERO;

                    dirty = true;
                    updateInputs();
                }
            }
            else {
                if (ImGui.button("Copy freecam pos")) {
                    position = Freecam.pos;

                    dirty = true;
                    updateInputs();
                }
            }

            dirty |= drawGizmo();

            if (dirty)
                TimelineWindow.playhead.setMs(ms);
        }

        private boolean drawGizmo() {
            if (!Freecam.isInFront(position))
                return false;

            Matrix4f newModel = ImGuiRendering.drawTGizmo(
                    Freecam.viewMat.get(new float[16]),
                    Freecam.projMat.get(new float[16]),
                    Freecam.getModelMat(position)
            );

            if (newModel == null)
                return false;

            position = ImGuiRendering.getTranslation(newModel, Freecam.pos);
            updateInputs();

            return true;
        }
    }
}
