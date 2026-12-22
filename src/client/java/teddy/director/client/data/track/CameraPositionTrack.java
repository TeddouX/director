package teddy.director.client.data.track;

import imgui.ImGui;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.NonNull;
import teddy.director.client.DirectorClient;
import teddy.director.client.rendering.RenderCamera;
import teddy.director.client.screen.Freecam;
import teddy.director.client.screen.window.timeline.TimelineWindow;
import teddy.director.client.utils.imgui.ImGuiRendering;
import teddy.director.client.utils.imgui.Vec3Input;

public class CameraPositionTrack extends AbstractTrack<CameraPositionTrack.Keyframe> {
    public static final String TYPE_ID = "camera_pos";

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

        float t = getLerpCoeff(keyframes, ms);
        DirectorClient.renderState.renderCamera.pos = before.pos.lerp(after.pos, t);
    }

    @Override
    public @NonNull Keyframe createKeyframe(long ms) {
        Keyframe kf = new Keyframe(ms);

        kf.pos = DirectorClient.renderState.renderCamera.pos;
        kf.updateInputs();

        addKeyframe(ms, kf);
        return kf;
    }

    public static class Keyframe extends AbstractKeyframe {
        private final transient Vec3Input posInput = new Vec3Input("Position", 0.01f);

        public Vec3 pos = Vec3.ZERO;

        public Keyframe() { super(); }

        public Keyframe(long ms) {
            super(ms);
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

            Matrix4f newModel = ImGuiRendering.drawRXRYTGizmos(
                    Freecam.viewMat.get(new float[16]),
                    Freecam.projMat.get(new float[16]),
                    Freecam.getModelMat(pos, renderCamera.yaw, renderCamera.pitch)
            );

            if (newModel == null)
                return false;

            Vector3f t = newModel.getColumn(3, new Vector3f());
            pos = new Vec3(t.x + Freecam.pos.x, t.y + Freecam.pos.y, t.z + Freecam.pos.z);

            updateInputs();

            return true;
        }
    }
}
