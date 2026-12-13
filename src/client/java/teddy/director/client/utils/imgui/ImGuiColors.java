package teddy.director.client.utils.imgui;

import imgui.ImColor;

public class ImGuiColors {
    public static final int ERROR_TEXT = ImColor.rgba(245, 13, 13, 255);
    public static final int WHITE = ImColor.rgba(255, 255, 255, 255);
    public static final int TRACKS_GRAY = ImColor.rgba(50, 50, 50, 255);
    public static final int BB_SELECTED = ImColor.rgba(0, 106, 255, 255);
    public static final int BB_HOVERED = ImColor.rgba(88, 157, 252, 255);

    private static int windowsAlpha = 255;

    public static int withAlpha(int col) {
        return (col & 0x00FFFFFF) | (windowsAlpha << 24);
    }

    public static void setWindowsAlpha(int windowsAlpha) {
        ImGuiColors.windowsAlpha = windowsAlpha;
    }
}
