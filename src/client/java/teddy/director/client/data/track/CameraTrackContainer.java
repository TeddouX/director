package teddy.director.client.data.track;

import imgui.ImGui;
import teddy.director.client.data.TimelineData;
import teddy.director.client.data.track.property.AbstractPropertyTrack;
import teddy.director.client.data.track.property.TrackType;
import teddy.director.client.data.track.property.Vec3PropertyTrack;

import java.util.List;

public class CameraTrackContainer extends AbstractTrackContainer {
    public static final String ID = "camera";

    public CameraTrackContainer(TimelineData parentTimeline) {
        super(parentTimeline);
    }

    @Override
    public String getID() {
        return ID;
    }

    @Override
    public List<AbstractPropertyTrack<?>> initProperties() {
        return List.of(
                new Vec3PropertyTrack(TrackType.POSITION, this, (ms, track) -> updatePosition(ms, (Vec3PropertyTrack) track)),
                new Vec3PropertyTrack(TrackType.ROTATION, this, (ms, track) -> updateRotation(ms, (Vec3PropertyTrack) track))
        );
    }

    @Override
    public void drawEditWindow() {
        if (!editWindowOpen.get()) return;

        ImGui.begin("Editing track container", editWindowOpen);

        ImGui.text("hdfjkhdsjkhjkqsdhjkldfdfhjkqqfhjkdqsdfhjfhjklsqdfhjqsdfhj");

        ImGui.end();
    }

    public void updatePosition(long ms, Vec3PropertyTrack posTrack) {

    }

    public void updateRotation(long ms, Vec3PropertyTrack rotTrack) {

    }
}
