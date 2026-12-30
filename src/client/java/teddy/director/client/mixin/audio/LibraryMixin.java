package teddy.director.client.mixin.audio;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.audio.DeviceList;
import com.mojang.blaze3d.audio.Library;
import org.lwjgl.system.MemoryStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import teddy.director.client.recording.AlLoopback;

import java.nio.IntBuffer;

@Mixin(Library.class)
public abstract class LibraryMixin {
    @Shadow private long currentDevice;
    @Shadow private String currentDeviceName;

    @Redirect(method = "init", at = @At(value = "INVOKE", target = "Lorg/lwjgl/openal/ALC10;alcCreateContext(JLjava/nio/IntBuffer;)J"))
    private long director$initLoopbackContext(
            long deviceHandle, IntBuffer attrList,
            @Local(name = "stack") MemoryStack stack
    ) {
        return AlLoopback.init(deviceHandle, stack, attrList);
    }

    @Inject(method = "init", at = @At(value = "TAIL"))
    private void director$initRealDevice(String preferredDevice, DeviceList currentDevices, boolean useHrtf, CallbackInfo ci) {
        AlLoopback.initRealDevice(currentDevice, currentDeviceName);
        AlLoopback.startPump();
    }

    @Inject(method = "cleanup", at = @At("HEAD"))
    private void director$closeRealDeviceContext(CallbackInfo ci) {
        AlLoopback.stopPump();
        AlLoopback.closeRealDeviceContext();
    }

    @Inject(method = "cleanup", at = @At("TAIL"))
    private void director$closeLoopback(CallbackInfo ci) {
        AlLoopback.closeLoopback();
    }
}
