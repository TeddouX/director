package teddy.director.client.data.sound;

import net.minecraft.client.resources.sounds.SoundInstance;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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

    public void save(DataOutputStream out, Map<String, Short> soundEventIdx, Map<String, Short> soundPathIdx) throws IOException {
        out.writeShort(soundEventIdx.get(soundEvent));
        out.writeShort(soundPathIdx.get(soundPath));
        out.writeByte(delay);
        out.writeByte(attenuation.ordinal());
        int flags = (looping ? 0b001 : 0) | (stream ? 0b010 : 0) | (preload ? 0b100 : 0);
        out.writeByte(flags);

        out.writeInt(frames.size());
        for (Frame f : frames) {
            out.writeInt(f.tick());
            out.writeFloat((float) f.x());
            out.writeFloat((float) f.y());
            out.writeFloat((float) f.z());

            out.writeShort(Float.floatToFloat16(f.pitch()));
            out.writeShort(Float.floatToFloat16(f.volume()));
        }
    }

    public static SoundData load(DataInputStream in, String[] soundEvents, String[] soundPaths) throws IOException {
        String soundEvent = soundEvents[in.readShort()];
        String soundPath = soundPaths[in.readShort()];
        int delay = in.readByte();
        SoundInstance.Attenuation attenuation = SoundInstance.Attenuation.values()[in.readByte()];
        byte flags = in.readByte();
        boolean looping = (flags & 0b001) != 0;
        boolean stream = (flags & 0b010) != 0;
        boolean preload = (flags & 0b100) != 0;

        int numFrames = in.readInt();
        List<SoundData.Frame> frames = new ArrayList<>(numFrames);
        for (int j = 0; j < numFrames; j++) {
            int tick = in.readInt();
            double x = in.readFloat();
            double y = in.readFloat();
            double z = in.readFloat();
            float pitch = Float.float16ToFloat(in.readShort());
            float volume = Float.float16ToFloat(in.readShort());

            frames.add(new SoundData.Frame(tick, x, y, z, pitch, volume));
        }

        SoundData soundData = new SoundData(soundEvent, soundPath, delay, attenuation, looping, stream, preload);
        soundData.frames = frames;

        return soundData;
    }

    public record Frame(int tick, double x, double y, double z, float pitch, float volume) {}
}
