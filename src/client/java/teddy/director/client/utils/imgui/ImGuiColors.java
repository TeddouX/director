package teddy.director.client.utils.imgui;

import imgui.ImColor;

import java.awt.*;
import java.util.concurrent.ThreadLocalRandom;

public class ImGuiColors {
    public static final int ERROR_TEXT = ImColor.rgba(245, 13, 13, 255);
    public static final int WHITE = ImColor.rgba(255, 255, 255, 255);
    public static final int TRACKS_GRAY = ImColor.rgba(50, 50, 50, 255);
    public static final int BB_SELECTED = ImColor.rgba(0, 106, 255, 255);
    public static final int BB_HOVERED = ImColor.rgba(88, 157, 252, 255);
    public static final int BLOCK_SELECTED = ImColor.rgba(245, 255, 61, 255);
    public static final int GIZMO_X = ImColor.rgba(255, 0, 0, 255);
    public static final int GIZMO_Y = ImColor.rgba(0, 255, 0, 255);
    public static final int GIZMO_Z = ImColor.rgba(0, 0, 255, 255);
    public static final int WARN_TEXT = ImColor.rgba(255, 165, 0, 255);
    public static final int GRAY_BG_COLOR = ImColor.rgba(51, 51, 51, 155);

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
