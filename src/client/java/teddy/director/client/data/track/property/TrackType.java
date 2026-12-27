package teddy.director.client.data.track.property;

import imgui.ImColor;

public enum TrackType {
    POSITION("Position", ImColor.rgb(255, 0, 0)),
    ROTATION("Rotation", ImColor.rgb(0, 0, 255)),
    FOLLOW_TRACK("Follow Track", ImColor.rgb(255, 238, 0));

    final String name;
    final int color;

    TrackType(String name, int color) {
        this.name = name;
        this.color = color;
    }

    public String getName() {
        return name;
    }

    public int getColor() {
        return color;
    }
}
