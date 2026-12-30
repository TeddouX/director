package teddy.director.client.utils.imgui;

import imgui.ImColor;

import java.awt.*;
import java.util.concurrent.ThreadLocalRandom;

public class ImGuiColors {
    public static final int ERROR_TEXT = ImColor.rgb(245, 13, 13);
    public static final int WHITE = ImColor.rgb(255, 255, 255);
    public static final int BLACK = ImColor.rgb(0, 0, 0);
    public static final int TRACKS_GRAY = ImColor.rgb(50, 50, 50);
    public static final int BB_SELECTED = ImColor.rgb(60, 106, 255);
    public static final int BB_HOVERED = ImColor.rgb(88, 157, 252);
    public static final int KEYFRAME_SELECTED = ImColor.rgb(0, 106, 255);
    public static final int BLOCK_SELECTED = ImColor.rgb(245, 255, 61);
    public static final int LIGHT_PURPLE = ImColor.rgb(136, 0, 255);
    public static final int GIZMO_X = ImColor.rgb(255, 0, 0);
    public static final int GIZMO_Y = ImColor.rgb(0, 255, 0);
    public static final int GIZMO_Z = ImColor.rgb(0, 0, 255);
    public static final int WARN_TEXT = ImColor.rgb(255, 165, 0);
    public static final int GRAY_BG_COLOR = ImColor.rgba(51, 51, 51, 155);
    public static final int DARK_GRAY = ImColor.rgb(25, 25, 25);
    public static final int DARK_GRAY_REDDISH = ImColor.rgb(25, 14, 14);

    private static int windowsAlpha = 255;

    public static int withAlpha(int col) {
        return (col & 0x00FFFFFF) | (windowsAlpha << 24);
    }

    public static void setWindowsAlpha(int windowsAlpha) {
        ImGuiColors.windowsAlpha = windowsAlpha;
    }

    public static int randomLightColor() {
        float h = ThreadLocalRandom.current().nextFloat();
        float s = 0.6f + ThreadLocalRandom.current().nextFloat() * 0.4f; // 0.6 to 1.0
        return Color.HSBtoRGB(h, s, 1.0f);
    }
}
