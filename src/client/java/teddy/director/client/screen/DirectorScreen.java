package teddy.director.client.screen;

import com.mojang.blaze3d.platform.Window;
import imgui.ImGui;
import imgui.flag.ImGuiDockNodeFlags;
import imgui.flag.ImGuiKey;
import imgui.flag.ImGuiStyleVar;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import teddy.director.client.DirectorClient;
import teddy.director.client.screen.window.LogsWindow;
import teddy.director.client.screen.window.ShortcutsHelper;
import teddy.director.client.screen.window.movie.MovieWindow;
import teddy.director.client.screen.window.scene.SceneWindow;
import teddy.director.client.screen.window.timeline.TimelineWindow;
import teddy.director.client.utils.imgui.ImGuiColors;
import teddy.director.client.utils.imgui.ImGuiRendering;

public class DirectorScreen extends Screen {
    private static boolean isInFreecam = false;
    private static boolean isMouseOverGUI = false;
    private double lastMouseX = 0, lastMouseY = 0;

    public static boolean uiBusyLastFrame = false;

    public static boolean active = false;
    private static boolean uiHidden = false;

    public DirectorScreen() {
        super(Component.empty());

        active = true;
        DirectorClient.renderState.shouldRenderScene = true;

        Freecam.copyPlayerCam();
    }

    @Override
    public void removed() {
        super.removed();

        active = false;
        DirectorClient.renderState.shouldRenderScene = false;

        if (DirectorClient.renderState.renderCamera != null)
            DirectorClient.renderState.renderCamera.active = false;

        // Reload all chunks
        minecraft.levelExtractor.allChanged();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        // Do not render any background
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return !isInFreecam && !DirectorClient.isRenderingMovie();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    public static void renderImGui() {
        if (!active || DirectorClient.isRenderingMovie())
            return;

        isMouseOverGUI = ImGui.getIO().getWantCaptureMouse();

        int alpha = ImGuiRendering.isUsingAnyGizmos || uiHidden ? 50 : 255;
        ImGuiColors.setWindowsAlpha(alpha);
        ImGui.pushStyleVar(ImGuiStyleVar.Alpha, alpha / 255f);

        ImGuiRendering.resetGizmos();

        ImGui.dockSpaceOverViewport(0, ImGui.getMainViewport(), ImGuiDockNodeFlags.PassthruCentralNode);

        ImGui.showDemoWindow();

        MovieWindow.draw();
        SceneWindow.draw();
        TimelineWindow.draw();
        LogsWindow.draw();

        ImGui.popStyleVar();

        uiBusyLastFrame = ImGui.isAnyItemActive()
                || ImGui.isAnyItemHovered()
                || ImGuiRendering.isUsingAnyGizmos;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT && !isMouseOverGUI && !isInFreecam) {
            Window win = this.minecraft.getWindow();
            float middleX = (float) win.getWidth() / 2;
            float middleY = (float) win.getHeight() / 2;

            GLFW.glfwSetCursorPos(win.handle(), middleX, middleY);
            GLFW.glfwSetInputMode(win.handle(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_DISABLED);

            lastMouseX = MouseHandler.getScaledXPos(win, middleX);
            lastMouseY = MouseHandler.getScaledYPos(win, middleY);

            Freecam.activate();

            isInFreecam = true;
        }

        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            Window win = this.minecraft.getWindow();

            GLFW.glfwSetCursorPos(win.handle(), (float) win.getWidth() / 2, (float) win.getHeight() / 2);
            GLFW.glfwSetInputMode(win.handle(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);

            Freecam.deactivate();

            isInFreecam = false;
        }

        return super.mouseReleased(event);
    }

    @Override
    public void mouseMoved(double x, double y) {
        double dx = x - lastMouseX;
        double dy = y - lastMouseY;

        if (isInFreecam)
            Freecam.rotateWithSens(this.minecraft, (float)dx, (float)dy);

        lastMouseX = x;
        lastMouseY = y;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        Freecam.scrollWheel(scrollY);

        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    static {
        ShortcutsHelper.registerShortcut("Hide UI", ImGuiKey.H, true, true, false, () -> uiHidden = !uiHidden);
    }
}
