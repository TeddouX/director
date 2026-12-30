package teddy.director.client.playback;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;
import teddy.director.Director;
import teddy.director.client.DirectorClient;
import teddy.director.client.data.DummyData;
import teddy.director.client.data.SceneData;
import teddy.director.client.data.TimelineData;
import teddy.director.client.data.track.AbstractTarget;
import teddy.director.client.entity.ClientEntities;
import teddy.director.client.entity.DummyEntity;
import teddy.director.client.playback.event.PlaybackPausedCallback;
import teddy.director.client.recording.SceneRecorder;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

public class ScenePlaybackController {
    public final Map<UUID, DummyEntity> dummyEntities = new HashMap<>();
    private long currMs = 0;
    private boolean running = false;
    private Consumer<Boolean> onFinishedRun = null;
    private long lastMs = -1;
    private long delta = 0;

    public void refreshScene(SceneData newData) {
        removeAllDummyEntities();

        if (newData != null) {
            summonAllDummies(newData.dummies);
            updateAtMs(0);
        }
    }

    public void startPlayback(long ms, Consumer<Boolean> onFinished) {
        currMs = ms;
        running = true;
        onFinishedRun = onFinished;
        lastMs = DirectorClient.currentScene.getLastKeyframeMs();
    }

    public void startPlayback(long ms) {
        startPlayback(ms, _ -> {});
    }

    public void pausePlayback() {
        running = false;

        PlaybackPausedCallback.EVENT.invoker().call();
    }

    public long playbackCurrMilli() {
        if (!running) return -1;
        return currMs;
    }

    public boolean playbackRunning() {
        return running;
    }

    public void frame(long delta) {
        if (!running) return;

        this.delta = delta;
        currMs += delta;
        updateAtMs(currMs);
    }

    public void updateAtMs(long ms) {
        if (DirectorClient.currentScene == null) return;

        SceneRecorder sceneRecorder = DirectorClient.getRecorder();
        boolean recorderFailed = sceneRecorder != null && DirectorClient.isRenderingMovie() && sceneRecorder.hasError();
        boolean shouldStop = recorderFailed || DirectorClient.shouldStopRenderingMovie();
        if (shouldStop || lastMs != -1 && currMs >= lastMs) {
            onFinishedRun.accept(!shouldStop);
            PlaybackPausedCallback.EVENT.invoker().call();

            running = false;
            lastMs = -1;

            return;
        }

        for (TimelineData timeline : DirectorClient.currentScene.timelines) {
            for (AbstractTarget target : timeline.targets) {
                target.update(ms);
            }
        }
    }

    private void summonAllDummies(Map<UUID, DummyData> dummies) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null)
            return;

        for (DummyData dummyData : dummies.values())
            summonDummy(dummyData);
    }

    public void summonDummy(DummyData dummy) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null)
            return;

        Identifier id = Identifier.tryParse(dummy.displayEntityID);
        if (id == null) {
            Director.LOGGER.error("Malformed identifier {}, skipping dummy {}",
                    dummy.displayEntityID,
                    dummy.name
            );
            return;
        }

        if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
            Director.LOGGER.error("Entity type {} doesn't exist in the registry, skipping dummy {}",
                    dummy.displayEntityID,
                    dummy.name
            );
            return;
        }

        EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.getValue(id);

        DummyEntity dummyEntity = new DummyEntity(ClientEntities.DUMMY, level, dummy);
        dummyEntity.displayEntityType = entityType;

        dummyEntity.setPos(dummy.pos);
        dummyEntity.setId(DirectorClient.nextClientEntityId());
        dummyEntity.refreshDimensions();

        level.addEntity(dummyEntity);

        dummyEntities.put(dummy.uuid, dummyEntity);
    }

    public @Nullable DummyEntity getDummyEntity(@NotNull UUID uuid) {
        return dummyEntities.get(uuid);
    }

    public void removeDummyEntity(UUID uuid) {
        DummyEntity dummyEntity = dummyEntities.remove(uuid);

        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        level.removeEntity(dummyEntity.getId(), Entity.RemovalReason.DISCARDED);
    }

    public void removeAllDummyEntities() {
        for (DummyEntity entity : dummyEntities.values()) {
            Minecraft.getInstance().level.removeEntity(entity.getId(), Entity.RemovalReason.DISCARDED);
        }
        dummyEntities.clear();
    }

    public long getCurrMs() {
        return currMs;
    }

    public long getCurrTick() {
        return getCurrMs() * 1000 / 20;
    }

    public long getLastMs() {
        return lastMs;
    }

    public long getRenderDelta() {
        return delta;
    }
}
