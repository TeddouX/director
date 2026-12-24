package teddy.director.client.data.track;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import teddy.director.client.data.TimelineData;
import teddy.director.client.data.track.property.AbstractPropertyTrack;
import teddy.director.client.utils.Named;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

public abstract class AbstractTrackContainer extends Named {
    private UUID uuid = UUID.randomUUID();
    protected TimelineData parentTimeline;
    private final List<AbstractPropertyTrack<?>> propertyTracks;

    public AbstractTrackContainer(TimelineData parentTimeline) {
        super("Unnamed");

        this.propertyTracks = getProperties();
        this.parentTimeline = parentTimeline;
    }

    protected abstract String getID();

    protected abstract List<AbstractPropertyTrack<?>> getProperties();

    public void save(JsonObject obj, Gson gson) throws IOException {
        obj.addProperty("uuid", uuid.toString());
        obj.addProperty("name", name);

        JsonArray propArray = new JsonArray();
        for (AbstractPropertyTrack<?> propertyTrack : propertyTracks)
            propArray.add(propertyTrack.save(gson));

        obj.add("prop_tracks", propArray);
    }

    public void load(JsonObject obj, Gson gson) throws IOException {
        if (obj.has("uuid")) uuid = UUID.fromString(obj.get("uuid").getAsString());
        if (obj.has("name")) name = obj.get("name").getAsString();

        JsonArray propArray = obj.getAsJsonArray("prop_tracks");
        for (int i = 0; i < propertyTracks.size(); i++) {
            JsonObject trackObj = propArray.get(i).getAsJsonObject();
            propertyTracks.get(i).load(trackObj, gson);
        }
    }

    public void update(long ms) {
        for (AbstractPropertyTrack<?> track : propertyTracks)
            track.callUpdateFunction(ms);
    }

    public long getLastKeyframeMs() {
        long last = 0;
        for (AbstractPropertyTrack<?> propertyTrack : propertyTracks) {
            long lastKfMs = propertyTrack.getLastKeyframeMs();
            if (lastKfMs > last)
                last = lastKfMs;
        }
        return last;
    }

    public String getName() {
        return name;
    }

    public UUID getUUID() {
        return uuid;
    }
}
