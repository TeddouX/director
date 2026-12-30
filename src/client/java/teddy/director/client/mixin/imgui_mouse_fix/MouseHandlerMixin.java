package teddy.director.client.mixin.imgui_mouse_fix;

import imgui.ImGui;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Inject(method = "grabMouse", at = @At("HEAD"))
    private void director$updateImGuiIOGrab(CallbackInfo ci) {
        if (ImGui.getCurrentContext().isValidPtr())
            ImGui.getIO().setWantCaptureMouse(false);
    }

    @Inject(method = "releaseMouse", at = @At("HEAD"))
    private void director$updateImGuiIORelease(CallbackInfo ci) {
        if (ImGui.getCurrentContext().isValidPtr())
            ImGui.getIO().setWantCaptureMouse(true);
    }
}
