package teddy.director.client.data.sound;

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

            writeLookupTable(soundEventIdx, out);
            writeLookupTable(soundPathIdx, out);

            out.writeInt(allSoundData.size());
            for (SoundData soundData : allSoundData)
                soundData.save(out, soundEventIdx, soundPathIdx);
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

            String[] soundEvents = readLookupTable(in);
            String[] soundPaths = readLookupTable(in);

            int numSoundData = in.readInt();
            List<SoundData> allSoundData = new ArrayList<>(numSoundData);
            for (int i = 0; i < numSoundData; i++)
                allSoundData.add(SoundData.load(in, soundEvents, soundPaths));

            data.allSoundData = allSoundData;

            return data;
        }
    }

    public static void writeLookupTable(Map<String, Short> lookup, DataOutputStream out) throws IOException {
        out.writeInt(lookup.size());
        for (String soundEvent : lookup.keySet())
            out.writeUTF(soundEvent);
    }

    public static String[] readLookupTable(DataInputStream in) throws IOException {
        String[] soundEvents = new String[in.readInt()];
        for (int i = 0; i < soundEvents.length; i++)
            soundEvents[i] = in.readUTF();
        return soundEvents;
    }

    public SoundData getDataAt(int idx) {
        return allSoundData.get(idx);
    }
}
