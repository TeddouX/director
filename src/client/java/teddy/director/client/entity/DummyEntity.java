package teddy.director.client.entity;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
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

    public boolean crouching = false;
    public boolean sprinting = false;

    public boolean swinging = false;
    public int swingTime = 0;
    public int currentSwingDuration = 0;
    public float attackAnim = 0f;
    public float oAttackAnim = 0f;

    // I don't understand how Minecraft updates its last position, so we're doing it ourselves
    public Vec3 lastPos = new Vec3(0, 0, 0);

    public WalkAnimationState walkAnimation = new WalkAnimationState();

    public DummyEntity(EntityType<DummyEntity> type, Level level) {
        super(type, level);
        this.animationState = new DummyEntityAnimationState();
    }

    public DummyEntity(EntityType<DummyEntity> type, Level level, DummyData data) {
        super(type, level);
        this.animationState = new DummyEntityAnimationState();
        this.data = data;
    }

    @Override
    public void tick() {
        oAttackAnim = attackAnim;

        updateWalkAnimation();
        updateSwingTime();
    }

    public void updateWalkAnimation() {
        float distance = (float) Mth.length(getX() - lastPos.x(), getZ() - lastPos.z());
        float targetSpeed = Math.min(distance * 60, 1.0F);
        walkAnimation.update(targetSpeed, 0.4F, 1.0F);
    }

    public void swing() {
        if (!this.swinging || this.swingTime >= currentSwingDuration / 2 || this.swingTime < 0) {
            this.swingTime = -1;
            this.swinging = true;
        }
    }

    private void updateSwingTime() {
        if (swinging) {
            swingTime++;
            if (swingTime >= currentSwingDuration) {
                swingTime = 0;
                swinging = false;
            }
        } else {
            swingTime = 0;
        }

        attackAnim = (float)swingTime / currentSwingDuration;
    }

    public float getAttackAnim(final float a) {
        float diff = attackAnim - oAttackAnim;
        if (diff < 0f)
            diff++;

        return oAttackAnim + diff * a;
    }

    @Override
    public void setPos(double x, double y, double z) {
        lastPos = position();
        super.setPos(x, y, z);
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
