package teddy.director.client.rendering.controller.sound;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.valueproviders.ConstantFloat;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public class FileSound extends AbstractSoundInstance {
    private final Identifier file;

    public FileSound(Identifier file, SoundSource source, double x, double y, double z, float volume, float pitch) {
        super(file, source, SoundInstance.createUnseededRandom());

        this.file = file;

        this.x = x;
        this.y = y;
        this.z = z;
        this.volume = volume;
        this.pitch = pitch;
    }

    // Called so we can initialize the sound before it gets played
    @Override
    public @Nullable WeighedSoundEvents resolve(@NonNull SoundManager soundManager) {
        this.sound = new Sound(
                file,
                ConstantFloat.of(1f),
                ConstantFloat.of(1f),
                1,
                Sound.Type.FILE,
                false,
                false,
                16 // ?
        );

        return new WeighedSoundEvents(file, null);
    }
}
