package teddy.director.client.playback.sound;

import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.*;

public class SoundLookup {
    // Sound event -> list of sounds
    private static final Map<Identifier, List<Sound>> LOOKUP = new HashMap<>();
    private static final List<Identifier> ALL_SOUND_EVENTS = new ArrayList<>();

    public static void reset() {
        LOOKUP.clear();
        ALL_SOUND_EVENTS.clear();
    }

    public static void register(Identifier soundEvent, List<Sound> sounds) {
        ALL_SOUND_EVENTS.add(soundEvent);
        LOOKUP.put(soundEvent, sounds);
    }

    public static @Nullable List<Sound> getAllSounds(Identifier soundEvent) {
        return LOOKUP.get(soundEvent);
    }

    public static @Nullable Sound getSound(Identifier soundEvent, Identifier soundLocation) {
        List<Sound> sounds = getAllSounds(soundEvent);
        if (sounds == null) return null;

        for (Sound sound : sounds)
            if (sound.getLocation().equals(soundLocation))
                return sound;
        return null;
    }

    public static List<Identifier> getAllSounds() {
        return ALL_SOUND_EVENTS;
    }
}
