package teddy.director.client.data.temp;

import java.util.List;

public class CameraTracksContainer extends AbstractTracksContainer {
    public void updatePosition(long ms, Vec3PropertyTrack posTrack) {

    }

    public void updateRotation(long ms, Vec3PropertyTrack rotTrack) {

    }

    @Override
    protected List<AbstractPropertyTrack<?>> getProperties() {
        return List.of(
                new Vec3PropertyTrack(TrackType.POSITION)
                        .setUpdateFunction((ms, track) -> updatePosition(ms, (Vec3PropertyTrack) track)),
                new Vec3PropertyTrack(TrackType.ROTATION)
                        .setUpdateFunction((ms, track) -> updateRotation(ms, (Vec3PropertyTrack) track))
        );
    }
}
