package teddy.director.client.screen.window.scene;

import foundry.imgui.api.ImGuiTextureProvider;
import imgui.ImGui;
import imgui.ImVec2;
import imgui.flag.ImGuiStyleVar;
import imgui.flag.ImGuiWindowFlags;
import imgui.type.ImBoolean;
import teddy.director.client.DirectorClient;
import teddy.director.client.rendering.RenderCamera;
import teddy.director.client.utils.imgui.ImGuiRendering;

public class CameraControl {
    private final ImBoolean camPreviewWinOpen = new ImBoolean(false);

    public CameraControl() {}

    public void reset() {
        camPreviewWinOpen.set(false);
    }

    public void openPreview() {
        camPreviewWinOpen.set(true);
    }

    public void draw() {
        if (ImGui.collapsingHeader("Camera##header")) {
            if (ImGui.button("Open preview"))
                camPreviewWinOpen.set(true);
            else
                DirectorClient.renderState.renderCamera.active = false;
        }

        drawCamPreview();
    }

    private void drawCamPreview() {
        if (!camPreviewWinOpen.get())
            return;

        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0, 0);
        ImGui.begin("Camera preview###cam_preview_window",
                camPreviewWinOpen,
                ImGuiWindowFlags.NoScrollbar | ImGuiWindowFlags.NoScrollWithMouse
        );

        RenderCamera renderCam = DirectorClient.renderState.renderCamera;
        renderCam.active = true;

        ImGuiTextureProvider tex = renderCam.getColorTex();

        ImVec2 avail = ImGui.getContentRegionAvail();
        float texW = renderCam.getRenderTarget().width;
        float texH = renderCam.getRenderTarget().height;

        ImGuiRendering.drawTexture(tex, texW, texH, avail);

        ImGui.end();
        ImGui.popStyleVar();
    }
}
