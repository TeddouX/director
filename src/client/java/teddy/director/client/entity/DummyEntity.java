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
import org.jspecify.annotations.NonNull;
import teddy.director.client.data.DummyData;
import teddy.director.client.entity.rendering.DummyEntityAnimationState;

public class DummyEntity extends Entity {
    public EntityType<?> displayEntityType;
    public DummyData data;
    public final DummyEntityAnimationState animationState = new DummyEntityAnimationState();

    public float yBodyRot = 0;
    public float yHeadRot = 0;

    public boolean crouching = false;
    public boolean swinging = false;
    public int swingTime = 0;
    public int currentSwingDuration = 0;
    private float attackAnim = 0f;
    private float oAttackAnim = 0f;

    private Vec3 lastTickPos = Vec3.ZERO;
    private Vec3 tickPos = Vec3.ZERO;

    public WalkAnimationState walkAnimation = new WalkAnimationState();

    public DummyEntity(EntityType<DummyEntity> type, Level level) {
        super(type, level);
    }

    public DummyEntity(EntityType<DummyEntity> type, Level level, DummyData data) {
        super(type, level);
        this.data = data;
    }

    @Override
    public void tick() {
        oAttackAnim = attackAnim;

        lastTickPos = tickPos;
        tickPos = position();

        updateWalkAnimation();
        updateSwingTime();
    }

    public void updateWalkAnimation() {
        float distance = (float) Mth.length(tickPos.x() - lastTickPos.x(), tickPos.z() - lastTickPos.z());
        float targetSpeed = Math.min(distance * 4, 1.0F);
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

    public EntityType<?> getDisplayEntity() {
        return displayEntityType;
    }

    public void updateModelPartPos(String partPath, Vec3 newPos, boolean useOffset) {
        animationState.partPositions.put(partPath,
                new DummyEntityAnimationState.PartTransform(newPos, useOffset)
        );
    }

    public void updateModelPartRot(String partPath, Vec3 newRot, boolean useOffset) {
        animationState.partRotations.put(partPath,
                new DummyEntityAnimationState.PartTransform(newRot, useOffset)
        );
    }

    @Override
    public @NonNull EntityDimensions getDimensions(@NonNull Pose pose) {
        return displayEntityType.getDimensions();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NonNull Builder entityData) {

    }

    @Override
    public boolean hurtServer(@NonNull ServerLevel level, @NonNull DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(@NonNull ValueInput input) {

    }

    @Override
    protected void addAdditionalSaveData(@NonNull ValueOutput output) {

    }
}
