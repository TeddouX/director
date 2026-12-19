package teddy.director.client.entity;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import teddy.director.client.data.DummyData;
import teddy.director.client.entity.rendering.DummyEntityAnimationState;

public class DummyEntity extends Entity {
    public EntityType<?> displayEntityType;
    public DummyData data;
    public DummyEntityAnimationState animationState;
    public float yBodyRot = 0;
    public float yHeadRot = 0;

    public DummyEntity(EntityType<DummyEntity> type, Level level) {
        super(type, level);
        this.animationState = new DummyEntityAnimationState();
    }

    public DummyEntity(EntityType<DummyEntity> type, Level level, DummyData data) {
        super(type, level);
        this.animationState = new DummyEntityAnimationState();
        this.data = data;
    }

    public EntityType<?> getDisplayEntity() {
        return displayEntityType;
    }

    public void setDisplayEntity(EntityType<?> entity) {
        displayEntityType = entity;
    }

    public void updateModelPartPos(String partPath, Vec3 newPos) {
        animationState.partPositions.put(partPath, newPos);
    }

    public void updateModelPartRot(String partPath, Vec3 newRot) {
        animationState.partRotations.put(partPath, newRot);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return displayEntityType.getDimensions();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {

    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {

    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {

    }
}
