package teddy.director.client.data.track;

import imgui.ImGui;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.NonNull;
import teddy.director.client.DirectorClient;
import teddy.director.client.rendering.RenderCamera;
import teddy.director.client.screen.Freecam;
import teddy.director.client.screen.window.timeline.TimelineWindow;
import teddy.director.client.utils.imgui.ImGuiRendering;

public class CameraRotationTrack extends AbstractTrack<CameraRotationTrack.Keyframe> {
    public static final String TYPE_ID = "camera_rot";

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
        RenderCamera renderCam = DirectorClient.renderState.renderCamera;
        renderCam.yaw = Mth.lerp(t, before.yaw, after.yaw);
        renderCam.pitch = Mth.lerp(t, before.pitch, after.pitch);
    }

    @Override
    public @NonNull Keyframe createKeyframe(long ms) {
        Keyframe kf = new Keyframe(ms);

        RenderCamera renderCam = DirectorClient.renderState.renderCamera;
        kf.yaw = renderCam.yaw;
        kf.pitch = renderCam.pitch;
        kf.updateInputs();

        addKeyframe(ms, kf);
        return kf;
    }

    public static class Keyframe extends AbstractKeyframe {
        private final transient float[] yawInputVal = new float[1];
        private final transient float[] pitchInputVal = new float[1];

        public float yaw = 0f, pitch = 0f;

        public Keyframe() { super(); }

        public Keyframe(long ms) {
            super(ms);
        }

        @Override
        public void updateInputs() {
            yawInputVal[0] = yaw;
            pitchInputVal[0] = -pitch;
        }

        @Override
        protected void drawImGuiWindowContents() {
            ImGui.separatorText("Edit camera rotation");

            boolean changed = ImGui.dragFloat("Yaw", yawInputVal, 0.2f, -180f, 180f);
            changed |= ImGui.dragFloat("Pitch", pitchInputVal, 0.1f, -90f, 90f);

            if (ImGui.button("Copy freecam")) {
                yaw = Freecam.yaw % 360;
                pitch = Freecam.pitch;

                updateInputs();

                changed = true;
            }

            yaw = yawInputVal[0];
            // -90 is up for some reason
            pitch = -pitchInputVal[0];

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
                    Freecam.getModelMat(renderCamera.pos, yaw, pitch)
            );

            if (newModel == null)
                return false;

            Vector3f f = newModel.getColumn(2, new Vector3f()).negate().normalize();
            yaw = (float) Math.toDegrees(Mth.atan2(-f.x, f.z));
            pitch = (float) Math.toDegrees(Math.asin(Math.clamp(-f.y, -1, 1)));

            updateInputs();

            return true;
        }
    }
}
