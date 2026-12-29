package teddy.director.client.data.sound;

import net.minecraft.client.resources.sounds.SoundInstance;

import java.util.ArrayList;
import java.util.List;

public class SoundData {
    public String soundEvent;
    public String soundPath; // Used for sound variants
    public int delay;
    public SoundInstance.Attenuation attenuation;
    public boolean looping;
    public boolean stream;
    public boolean preload;

    // At least one frame
    public List<Frame> frames = new ArrayList<>();

    public SoundData(
            String soundEvent, String soundPath,
            int delay,
            SoundInstance.Attenuation attenuation,
            boolean looping, boolean stream, boolean preload
    ) {
        this.soundEvent = soundEvent;
        this.soundPath = soundPath;
        this.delay = delay;
        this.attenuation = attenuation;
        this.looping = looping;
        this.stream = stream;
        this.preload = preload;
    }

    public Frame getFirstFrame() {
        return frames.getFirst();
    }

    public int getFirstFrameTick() {
        return getFirstFrame().tick;
    }

    public record Frame(int tick, double x, double y, double z, float pitch, float volume) {}
}
