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

    public SoundData getDataAt(int idx) {
        return soundData.get(idx);
    }

    public int firstIndexAfter(int tick) {
        int lo = 0, hi = soundData.size();
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (soundData.get(mid).frames.getFirst().tick() <= tick) lo = mid + 1;
            else hi = mid;
        }

        return lo;
    }
}
