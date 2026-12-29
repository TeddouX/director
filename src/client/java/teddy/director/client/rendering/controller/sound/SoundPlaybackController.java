package teddy.director.client.rendering.controller.sound;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import teddy.director.Director;

import java.util.function.Supplier;

public class SoundPlaybackController implements SoundEventListener {
    private static boolean recording = false;
    private static Supplier<Vec3> centerGetter = null;
    private static float radius = 10f;

    @Override
    public void onPlaySound(@NonNull SoundInstance sound, @NonNull WeighedSoundEvents soundEvent, float range) {
        // if (!recording) return;
        if (!(sound instanceof AbstractSoundInstance soundInstance)) return;
        if (soundInstance.getSource() == SoundSource.UI ||
                soundInstance.getSource() == SoundSource.VOICE ||
                soundInstance.getSource() == SoundSource.MUSIC)
            return;

        Director.LOGGER.info("{} \"{}\" ({};{};{}) pitch: {} volume: {}",
                soundInstance.getSound().getPath().toString().replace("sounds/", "").replace(".ogg", ""),
                soundInstance.getIdentifier(),
                soundInstance.getX(), soundInstance.getY(), soundInstance.getZ(),
                soundInstance.getPitch(), soundInstance.getVolume()
        );
    }

    public static void startRecording(@NonNull Supplier<Vec3> centerSupplier, float radiusBlocks) {
        recording = true;
        centerGetter = centerSupplier;
        radius = radiusBlocks;
    }

    public static void stopRecording() {
        recording = false;
    }
}
