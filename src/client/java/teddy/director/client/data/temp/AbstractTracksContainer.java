package teddy.director.client.data.temp;

import java.util.List;

public abstract class AbstractTracksContainer {
    public String name;
    private final List<AbstractPropertyTrack<?>> propertyTracks;

    public AbstractTracksContainer() {
        this.propertyTracks = getProperties();
    }

    public void load() {

    }

    public void save() {

    }

    protected abstract List<AbstractPropertyTrack<?>> getProperties();

    public void update(long ms) {
        for (AbstractPropertyTrack<?> track : propertyTracks)
            track.callUpdateFunction(ms);
    }
}
