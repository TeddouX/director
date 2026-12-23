package teddy.director.client.data.track;

import imgui.ImGui;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.NonNull;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.TimelineData;
import teddy.director.client.rendering.RenderCamera;
import teddy.director.client.screen.Freecam;
import teddy.director.client.screen.window.timeline.TimelineWindow;
import teddy.director.client.utils.imgui.ImGuiRendering;
import teddy.director.client.utils.imgui.Vec3Input;

public class CameraPositionTrack extends AbstractTrack<CameraPositionTrack.Keyframe> {
    public static final String TYPE_ID = "camera_pos";

    public CameraPositionTrack(TimelineData parentTimeline) {
        super(parentTimeline);
    }

    @Override
    public String getTypeID() {
        return TYPE_ID;
    }

    @Override
    public void update(long ms) {
        KeyframePair<Keyframe> keyframes = getKeyframesAroundNoNulls(ms);
        if (keyframes == null) return;

        Keyframe before = keyframes.before();
        Keyframe after = keyframes.after();

        float t = getLerpCoeff(before, after, ms);
        DirectorClient.renderState.renderCamera.pos = before.pos.lerp(after.pos, t);
    }

    @Override
    public @NonNull Keyframe createKeyframe(long ms) {
        Keyframe kf = new Keyframe(ms, this);

        kf.pos = DirectorClient.renderState.renderCamera.pos;
        kf.updateInputs();

        addKeyframe(ms, kf);
        return kf;
    }

    public static class Keyframe extends AbstractKeyframe {
        private final transient Vec3Input posInput = new Vec3Input("Position", 0.01f);

        public Vec3 pos = Vec3.ZERO;

        public Keyframe() { super(); }

        public Keyframe(long ms, CameraPositionTrack parent) {
            super(ms, parent);
        }

        @Override
        public void updateInputs() {
            posInput.setValue(pos);
        }

        @Override
        protected void drawImGuiWindowContents() {
            ImGui.separatorText("Edit camera position");

            boolean changed = posInput.draw(newPos -> pos = newPos);

            if (ImGui.button("Copy freecam")) {
                pos = Freecam.pos;

                updateInputs();

                changed = true;
            }

            changed |= drawGizmos();

            if (changed)
                TimelineWindow.playhead.setMs(ms);

            getParentTrack().update(TimelineWindow.playhead.getMs());
        }

        private boolean drawGizmos() {
            RenderCamera renderCamera = DirectorClient.renderState.renderCamera;
            if (!Freecam.isInFront(renderCamera.pos))
                return false;

            Matrix4f newModel = ImGuiRendering.drawTGizmo(
                    Freecam.viewMat.get(new float[16]),
                    Freecam.projMat.get(new float[16]),
                    Freecam.getModelMat(pos, renderCamera.yaw, renderCamera.pitch)
            );

            if (newModel == null)
                return false;

            pos = ImGuiRendering.getTranslation(newModel, Freecam.pos);
            updateInputs();

            return true;
        }
    }
}
