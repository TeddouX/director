package teddy.director.client.data.sound;

import net.minecraft.client.resources.sounds.SoundInstance;

import java.io.*;
import java.util.*;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public class SoundRecordingData {
    public static final int DATA_VERSION = 0;

    public List<SoundData> allSoundData = new ArrayList<>();

    public SoundRecordingData() {

    }

    public String save() throws IOException {
        return Base64.getEncoder().encodeToString(getBytes());
    }

    public static SoundRecordingData load(String base64) throws IOException {
        return fromBytes(Base64.getDecoder().decode(base64));
    }

    private byte[] getBytes() throws IOException {
        // Build lookup tables
        Map<String, Short> soundEventIdx = new LinkedHashMap<>();
        Map<String, Short> soundPathIdx = new LinkedHashMap<>();
        for (SoundData s : allSoundData) {
            soundEventIdx.putIfAbsent(s.soundEvent, (short) soundEventIdx.size());
            soundPathIdx.putIfAbsent(s.soundPath, (short) soundPathIdx.size());
        }

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(bytes)))) {
            out.writeShort(DATA_VERSION);

            // Block state lookup table
            out.writeInt(soundEventIdx.size());
            for (String soundEvent : soundEventIdx.keySet())
                out.writeUTF(soundEvent);

            // Dimension lookup table
            out.writeInt(soundPathIdx.size());
            for (String soundPath : soundPathIdx.keySet())
                out.writeUTF(soundPath);

            out.writeInt(allSoundData.size());
            for (SoundData s : allSoundData) {
                out.writeShort(soundEventIdx.get(s.soundEvent));
                out.writeShort(soundPathIdx.get(s.soundPath));
                out.writeByte(s.delay);
                out.writeByte(s.attenuation.ordinal());
                int flags = (s.looping ? 0b001 : 0) | (s.stream ? 0b010 : 0) | (s.preload ? 0b100 : 0);
                out.writeByte(flags);

                out.writeInt(s.frames.size());
                for (SoundData.Frame f : s.frames) {
                    out.writeInt(f.tick());
                    out.writeFloat((float) f.x());
                    out.writeFloat((float) f.y());
                    out.writeFloat((float) f.z());

                    out.writeShort(Float.floatToFloat16(f.pitch()));
                    out.writeShort(Float.floatToFloat16(f.volume()));
                }
            }
        }

        return bytes.toByteArray();
    }

    private static SoundRecordingData fromBytes(byte[] bytes) throws IOException {
        try (DataInputStream in =
                     new DataInputStream(
                             new BufferedInputStream(
                                     new GZIPInputStream(
                                             new ByteArrayInputStream(bytes)))))
        {
            @SuppressWarnings("unused")
            short version = in.readShort();

            SoundRecordingData data = new SoundRecordingData();

            String[] soundEvents = new String[in.readInt()];
            for (int i = 0; i < soundEvents.length; i++)
                soundEvents[i] = in.readUTF();

            String[] soundPaths = new String[in.readInt()];
            for (int i = 0; i < soundPaths.length; i++)
                soundPaths[i] = in.readUTF();

            int numSoundData = in.readInt();
            List<SoundData> allSoundData = new ArrayList<>(numSoundData);
            for (int i = 0; i < numSoundData; i++) {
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

                allSoundData.add(soundData);
            }

            data.allSoundData = allSoundData;

            return data;
        }
    }

    public SoundData getDataAt(int idx) {
        return allSoundData.get(idx);
    }
}
