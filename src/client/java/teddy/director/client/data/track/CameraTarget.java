package teddy.director.client.data.track;

import imgui.ImGui;
import org.joml.Matrix4f;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.TimelineData;
import teddy.director.client.data.track.property.AbstractPropertyTrack;
import teddy.director.client.data.track.property.Rotation2DPropertyTrack;
import teddy.director.client.data.track.property.TrackType;
import teddy.director.client.data.track.property.Vec3PropertyTrack;
import teddy.director.client.rendering.RenderCamera;
import teddy.director.client.rendering.Rotation2D;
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
                        (kf, _) -> {
                            boolean dirty = false;
                            if (ImGui.button("Copy freecam position")) {
                                kf.value = Freecam.pos;
                                dirty = true;
                            }
                            dirty |= drawTranslationGizmo(kf);
                            return dirty;
                        }).dragSpeed(0.1f),

                new Rotation2DPropertyTrack(
                        TrackType.ROTATION, this,
                        (ms, track) -> updateRotation(ms, (Rotation2DPropertyTrack) track),
                        (kf, _) -> {
                            boolean dirty = false;
                            if (ImGui.button("Copy freecam rotation")) {
                                kf.value.set(Freecam.rot);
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

        double t = getEaseCoeff(ms, beforeKf, afterKf);

        // Easing.apply(beforeKf.easing, t, 0, 0, beforeKf.value.x, beforeKf.value.x);
        // Easing.apply(beforeKf.easing, t, 0, 0, beforeKf.value.y, beforeKf.value.y);
        // Easing.apply(beforeKf.easing, t, 0, 0, beforeKf.value.z, beforeKf.value.z);

        DirectorClient.renderState.renderCamera.pos = beforeKf.value.lerp(afterKf.value, t);
    }

    private void updateRotation(long ms, Rotation2DPropertyTrack rotTrack) {
        var keyframes = rotTrack.getKeyframesAround(ms);
        if (keyframes == null) return;

        var beforeKf = keyframes.getBefore();
        var afterKf = keyframes.getAfter();

        double t = getEaseCoeff(ms, beforeKf, afterKf);
        DirectorClient.renderState.renderCamera.rot = Rotation2D.lerpDeg(t, beforeKf.value, afterKf.value);
    }

    private boolean drawTranslationGizmo(Vec3PropertyTrack.Keyframe kf) {
        RenderCamera renderCamera = DirectorClient.renderState.renderCamera;
        if (!Freecam.isInFront(renderCamera.pos))
            return false;

        Matrix4f newModel = ImGuiRendering.drawTGizmo(
                Freecam.viewMat.get(new float[16]),
                Freecam.projMat.get(new float[16]),
                Freecam.getModelMat(kf.value, renderCamera.rot)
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
                Freecam.getModelMat(renderCamera.pos, kf.value)
        );

        if (newModel == null)
            return false;

        kf.value.set(ImGuiRendering.get2DRotation(newModel));

        refreshScene(kf.ms);

        return true;
    }
}
