package teddy.director.client.data.track;

import imgui.ImGui;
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
                            if (ImGui.button("Copy freecam position"))
                                kf.value = Freecam.pos;
                        }
                ),

                new Rotation2DPropertyTrack(
                        TrackType.ROTATION, this,
                        (ms, track) -> updateRotation(ms, (Rotation2DPropertyTrack) track),
                        kf -> {
                            if (ImGui.button("Copy freecam rotation")) {
                                kf.value.yaw = Freecam.yaw;
                                kf.value.pitch = Freecam.pitch;
                            }
                        }
                )
        );
    }

    public void updatePosition(long ms, Vec3PropertyTrack posTrack) {

    }

    public void updateRotation(long ms, Rotation2DPropertyTrack rotTrack) {

    }
}
