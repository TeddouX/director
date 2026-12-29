package teddy.director.client.playback.event;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;

public interface PlaybackPausedCallback {
    Event<PlaybackPausedCallback> EVENT = EventFactory.createArrayBacked(
            PlaybackPausedCallback.class,
            listeners -> () -> {
                for (PlaybackPausedCallback listener : listeners)
                    listener.call();
            }
    );

    void call();
}
