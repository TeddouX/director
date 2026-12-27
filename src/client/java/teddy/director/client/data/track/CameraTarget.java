package teddy.director.client.data.track;

import imgui.ImGui;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.TimelineData;
import teddy.director.client.data.track.property.AbstractPropertyTrack;
import teddy.director.client.data.track.property.Rotation2DPropertyTrack;
import teddy.director.client.data.track.property.TrackType;
import teddy.director.client.data.track.property.Vec3PropertyTrack;
import teddy.director.client.rendering.RenderCamera;
import teddy.director.client.screen.Freecam;
import teddy.director.client.utils.imgui.ImGuiRendering;

import java.util.List;

public class CameraTarget extends AbstractTarget {
    public static final String ID = "camera";

    public CameraTarget(TimelineData parentTimeline) {
        super(parentTimeline);
    }

    @Override
    public String getID() {
        return ID;
    }

    @Override
    public List<AbstractPropertyTrack<?>> initProperties() {
        return List.of(
                new Vec3PropertyTrack(
                        TrackType.POSITION, this,
                        (ms, track) -> updatePosition(ms, (Vec3PropertyTrack) track),
                        kf -> {
                            ImGui.separator();

                            boolean dirty = false;
                            if (ImGui.button("Copy freecam position")) {
                                kf.value = Freecam.pos;
                                dirty = true;
                            }
                            dirty |= drawTranslationGizmo(kf);
                            return dirty;
                        }).setDragSpeed(0.1f),

                new Rotation2DPropertyTrack(
                        TrackType.ROTATION, this,
                        (ms, track) -> updateRotation(ms, (Rotation2DPropertyTrack) track),
                        kf -> {
                            ImGui.separator();

                            boolean dirty = false;
                            if (ImGui.button("Copy freecam rotation")) {
                                kf.value.yaw = Freecam.yaw;
                                kf.value.pitch = Freecam.pitch;

                                dirty = true;
                            }
                            dirty |= drawRotationGizmo(kf);
                            return dirty;
                        }).negateY(true)
        );
    }

    private void updatePosition(long ms, Vec3PropertyTrack posTrack) {
        var keyframes = posTrack.getKeyframesAround(ms);
        if (keyframes == null) return;

        var beforeKf = keyframes.getBefore();
        var afterKf = keyframes.getAfter();

        double t = getLerpCoeff(ms, beforeKf, afterKf);
        DirectorClient.renderState.renderCamera.pos = beforeKf.value.lerp(afterKf.value, t);
    }

    private void updateRotation(long ms, Rotation2DPropertyTrack rotTrack) {
        var keyframes = rotTrack.getKeyframesAround(ms);
        if (keyframes == null) return;

        var beforeKf = keyframes.getBefore();
        var afterKf = keyframes.getAfter();

        double t = getLerpCoeff(ms, beforeKf, afterKf);
        DirectorClient.renderState.renderCamera.yaw = (float) Mth.lerp(t, beforeKf.value.yaw, afterKf.value.yaw);
        DirectorClient.renderState.renderCamera.pitch = (float) Mth.lerp(t, beforeKf.value.pitch, afterKf.value.pitch);
    }

    private boolean drawTranslationGizmo(Vec3PropertyTrack.Keyframe kf) {
        RenderCamera renderCamera = DirectorClient.renderState.renderCamera;
        if (!Freecam.isInFront(renderCamera.pos))
            return false;

        Matrix4f newModel = ImGuiRendering.drawTGizmo(
                Freecam.viewMat.get(new float[16]),
                Freecam.projMat.get(new float[16]),
                Freecam.getModelMat(kf.value, renderCamera.yaw, renderCamera.pitch)
        );

        if (newModel == null)
            return false;

        kf.value = ImGuiRendering.getTranslation(newModel, Freecam.pos);

        refreshScene(kf.ms);

        return true;
    }

    private boolean drawRotationGizmo(Rotation2DPropertyTrack.Keyframe kf) {
        RenderCamera renderCamera = DirectorClient.renderState.renderCamera;
        if (!Freecam.isInFront(renderCamera.pos))
            return false;

        Matrix4f newModel = ImGuiRendering.drawRXRYGizmos(
                Freecam.viewMat.get(new float[16]),
                Freecam.projMat.get(new float[16]),
                Freecam.getModelMat(renderCamera.pos, kf.value.yaw, kf.value.pitch)
        );

        if (newModel == null)
            return false;

        ImGuiRendering.Rotation rot = ImGuiRendering.getYawAndPitch(newModel);
        kf.value.yaw = rot.yaw();
        kf.value.pitch = rot.pitch();

        refreshScene(kf.ms);

        return true;
    }
}
