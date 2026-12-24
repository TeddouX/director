package teddy.director.client.data.temp;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import teddy.director.client.data.TimelineData;
import teddy.director.client.data.temp.property.AbstractPropertyTrack;

import java.io.IOException;
import java.util.List;

public abstract class AbstractTracksContainer {
    public String name;
    protected TimelineData parentTimeline;
    private final List<AbstractPropertyTrack<?>> propertyTracks;

    public AbstractTracksContainer(TimelineData parentTimeline) {
        this.propertyTracks = getProperties();
        this.parentTimeline = parentTimeline;
    }

    public void save(JsonObject obj, Gson gson) throws IOException {
        JsonArray propArray = new JsonArray();
        for (AbstractPropertyTrack<?> propertyTrack : propertyTracks)
            propArray.add(propertyTrack.save(gson));

        obj.add("prop_tracks", propArray);
    }

    public void load(JsonObject obj, Gson gson) throws IOException {
        JsonArray propArray = obj.getAsJsonArray("prop_tracks");
        for (int i = 0; i < propertyTracks.size(); i++) {
            JsonObject trackObj = propArray.get(i).getAsJsonObject();
            propertyTracks.get(i).load(trackObj, gson);
        }
    }

    protected abstract String getID();
    protected abstract List<AbstractPropertyTrack<?>> getProperties();

    public void update(long ms) {
        for (AbstractPropertyTrack<?> track : propertyTracks)
            track.callUpdateFunction(ms);
    }
}
