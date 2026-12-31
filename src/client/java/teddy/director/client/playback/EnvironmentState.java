package teddy.director.client.playback;

public class EnvironmentState {
    public long timeOverride = 6000;
    public float skyFactor = -1f;

    public float rain = 0f;      // 0 to 1
    public float thunder = 0f;   // 0 to 1

    public boolean lightmapDirty = false;
}
