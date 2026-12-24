package teddy.director.client.data.temp;

import teddy.director.client.data.TimelineData;
import teddy.director.client.data.temp.property.AbstractPropertyTrack;
import teddy.director.client.data.temp.property.TrackType;
import teddy.director.client.data.temp.property.Vec3PropertyTrack;

import java.util.List;

public class CameraTracksContainer extends AbstractTracksContainer {
    public static final String ID = "camera";

    public CameraTracksContainer(TimelineData parentTimeline) {
        super(parentTimeline);
    }

    @Override
    protected String getID() {
        return ID;
    }

    public void updatePosition(long ms, Vec3PropertyTrack posTrack) {

    }

    public void updateRotation(long ms, Vec3PropertyTrack rotTrack) {

    }

    @Override
    protected List<AbstractPropertyTrack<?>> getProperties() {
        return List.of(
                new Vec3PropertyTrack(TrackType.POSITION)
                        .setParentContainer(this)
                        .setUpdateFunction((ms, track) -> updatePosition(ms, (Vec3PropertyTrack) track)),

                new Vec3PropertyTrack(TrackType.ROTATION)
                        .setParentContainer(this)
                        .setUpdateFunction((ms, track) -> updateRotation(ms, (Vec3PropertyTrack) track))
        );
    }
}
