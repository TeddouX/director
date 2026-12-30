package teddy.director.client.playback.event;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

public class OneTimePlaybackPausedListeners {
    private static final Queue<PlaybackPausedCallback> PENDING = new ConcurrentLinkedQueue<>();

    public static void init() {
        PlaybackPausedCallback.EVENT.register(() -> {
            PlaybackPausedCallback listener;
            int count = PENDING.size();
            while (count-- > 0 && (listener = PENDING.poll()) != null)
                listener.call();
        });
    }

    public static void add(PlaybackPausedCallback listener) {
        PENDING.add(listener);
    }
}
