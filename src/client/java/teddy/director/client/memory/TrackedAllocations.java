package teddy.director.client.memory;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import org.lwjgl.openal.AL10;

public class TrackedAllocations {
    private static final IntList alBuffers = new IntArrayList();
    private static final IntList alSources = new IntArrayList();

    public static void addAlBuffer(int alBuffer) { alBuffers.add(alBuffer); }
    public static void deleteAlBuffer(int alBuffer) {
        AL10.alDeleteBuffers(alBuffer);
        alBuffers.rem(alBuffer);
    }

    public static void addAlSource(int alSource) { alSources.add(alSource); }
    public static void deleteAlSource(int alSource) {
        AL10.alDeleteSources(alSource);
        alSources.add(alSource);
    }

    public static void freeAll() {
        AL10.alDeleteBuffers(alBuffers.toIntArray());
        AL10.alDeleteSources(alSources.toIntArray());

        alBuffers.clear();
        alSources.clear();
    }
}
