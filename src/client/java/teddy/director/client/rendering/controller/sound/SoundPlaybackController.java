package teddy.director.client.rendering.controller.sound;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import teddy.director.Director;
import teddy.director.client.data.SoundData;
import teddy.director.client.data.SoundRecordingData;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public class SoundPlaybackController implements SoundEventListener {
    private final IntegratedServer server;
    private boolean recording = false;
    private Supplier<Vec3> centerGetter = null;
    private float radius = 10f;
    private int recordStartTick = -1;
    private @Nullable SoundRecordingData recorded = null;

    private final Map<SoundInstance, SoundData> liveSounds = new HashMap<>();

    public SoundPlaybackController(IntegratedServer server) {
        this.server = server;
    }

    public void tick(Minecraft mc) {
        if (!recording || mc.level == null) return;

        liveSounds.entrySet().removeIf(e -> {
            SoundInstance s = e.getKey();
            if (!mc.getSoundManager().isActive(s))
                return true;

            e.getValue().frames.add(new SoundData.Frame(
                    getCurrentRecordingTick(),
                    s.getX(), s.getY(), s.getZ(),
                    s.getVolume(), s.getPitch()
            ));

            return false;
        });
    }

    @Override
    public void onPlaySound(@NonNull SoundInstance rawSound, @NonNull WeighedSoundEvents soundEvent, float range) {
        if (!recording || recorded == null) return;
        if (!(rawSound instanceof AbstractSoundInstance sound)) return;

        if (centerGetter.get().distanceToSqr(sound.getX(), sound.getY(), sound.getZ()) > radius * radius) return;

        if (sound.getSource() == SoundSource.UI ||
                sound.getSource() == SoundSource.VOICE ||
                sound.getSource() == SoundSource.MUSIC)
            return;

        Director.LOGGER.info("Sound played: {} (path: {} pos: ({};{};{}) pitch: {} volume: {})",
                sound.getIdentifier(),
                sound.getSound().getPath().toString().replace("sounds/", "").replace(".ogg", ""),
                sound.getX(), sound.getY(), sound.getZ(),
                sound.getPitch(), sound.getVolume()
        );

        recorded.soundData.add(new SoundData(
                sound.getIdentifier().toString(),
                sound.getSound().getPath().toString().replace("sounds/", "").replace(".ogg", ""),
                sound.getDelay(),
                sound.getAttenuation(),
                sound.isLooping(),
                sound.getSound().shouldStream(),
                sound.getSound().shouldPreload()
        ));

        if (sound instanceof TickableSoundInstance) {
            liveSounds.put(sound, recorded.soundData.getLast());
        }
        else {
            recorded.soundData.getLast().frames.add(new SoundData.Frame(
                    getCurrentRecordingTick(),
                    sound.getX(), sound.getY(), sound.getZ(),
                    sound.getPitch(), sound.getVolume()
            ));
        }
    }

    public void startRecording(@NonNull Supplier<Vec3> centerSupplier, float radiusBlocks) {
        recording = true;
        centerGetter = centerSupplier;
        radius = radiusBlocks;
        recorded = new SoundRecordingData();
        recordStartTick = server.getTickCount();
    }

    public @Nullable SoundRecordingData stopRecording() {
        recording = false;

        SoundRecordingData recorded = this.recorded;
        this.recorded = null;
        return recorded;
    }

    public int getCurrentRecordingTick() {
        return server.getTickCount() - recordStartTick;
    }
}
