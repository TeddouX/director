package teddy.director.client.data.track;

import imgui.ImGui;
import net.minecraft.util.Mth;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.TimelineData;
import teddy.director.client.data.track.property.AbstractPropertyTrack;
import teddy.director.client.data.track.property.Rotation2DPropertyTrack;
import teddy.director.client.data.track.property.TrackType;
import teddy.director.client.data.track.property.Vec3PropertyTrack;
import teddy.director.client.screen.Freecam;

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
                            if (ImGui.button("Copy freecam position")) {
                                kf.value = Freecam.pos;
                                refreshScene(kf.ms);
                            }
                        }).setDragSpeed(0.1f),

                new Rotation2DPropertyTrack(
                        TrackType.ROTATION, this,
                        (ms, track) -> updateRotation(ms, (Rotation2DPropertyTrack) track),
                        kf -> {
                            ImGui.separator();
                            if (ImGui.button("Copy freecam rotation")) {
                                kf.value.yaw = Freecam.yaw;
                                kf.value.pitch = Freecam.pitch;
                                refreshScene(kf.ms);
                            }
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
}
