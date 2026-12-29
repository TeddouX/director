package teddy.director.client.data;

import java.util.ArrayList;
import java.util.List;

public class SoundRecordingData {
    public List<SoundData> soundData = new ArrayList<>();

    public String saveB64() {
        return "";
    }

    public static SoundRecordingData load(String b64) {
        return new SoundRecordingData();
    }
}
