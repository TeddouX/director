package teddy.director.client.data.track.property;

import imgui.ImColor;
import teddy.director.client.utils.imgui.ImGuiColors;

public enum TrackType {
    POSITION("Position", ImColor.rgb(255, 0, 0)),
    POS_OFFSET("Pos Offset", ImColor.rgb(255, 0, 127)),
    ROTATION("Rotation", ImColor.rgb(0, 0, 255)),
    FOLLOW_TRACK("Follow Track", ImColor.rgb(255, 238, 0)),
    SET_BLOCK_STATE("Block State", ImGuiColors.BLOCK_SELECTED),
    PLAY_SOUND("Play Sound", ImGuiColors.LIGHT_PURPLE),
    PLAY_MUSIC("Play Music", ImColor.rgb(81, 0, 255)),
    RECORDED_SOUNDS("Recorded Sounds", ImColor.rgb(255, 183, 0)),
    TIME_OF_DAY("Time of Day", ImColor.rgb(200, 97, 0)),
    SKY_FACTOR("Sky Factor", ImColor.rgb(200, 97, 0)),
    RAIN("Rain", ImColor.rgb(134, 134, 134)),
    THUNDER("Thunder", ImColor.rgb(93, 93, 93)),
    SEND_CHAT("Sent Chat", ImColor.rgb(240, 240, 240));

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
