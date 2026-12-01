package teddy.director.client.rendering;

import net.minecraft.util.Util;

public class RenderClock {
    public static volatile boolean active = false;
    private static long frame = 0;
    private static long baseMs = 0;
    private static long offset = 0;
    public static int FPS = 60;

    public static void start(int fps) {
        baseMs = Util.getMillis() + offset;
        frame = 0;
        FPS = fps;
        active = true;
    }

    public static void stop()  {
        if (!active) return;
        active = false;
        offset = nowMs() - Util.getMillis();
    }

    public static long nowMs() {
        long frameMillis = frame * 1000L;
        return baseMs + frameMillis / FPS;
    }

    public static void advance() {
        if (!active) return;
        frame++;
    }
}
