package teddy.director.client.entity.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.SwingAnimationType;
import teddy.director.client.DirectorClient;
import teddy.director.client.entity.DummyEntity;
import teddy.director.client.mixin.access.LivingEntityRendererAccessor;

import java.util.Objects;

public class DummyEntityRenderer extends EntityRenderer<DummyEntity, DummyEntityRenderState> {
    private final EntityRenderDispatcher dispatcher;
    private final PlayerModel playerModelSlim, playerModelWide;

    public DummyEntityRenderer(EntityRendererProvider.Context context) {
        super(context);

        this.dispatcher = context.getEntityRenderDispatcher();
        this.playerModelSlim = new PlayerModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        this.playerModelWide = new PlayerModel(context.bakeLayer(ModelLayers.PLAYER), false);
    }

    @Override
    public DummyEntityRenderState createRenderState() {
        return new DummyEntityRenderState();
    }

    @Override
    public void extractRenderState(DummyEntity entity, DummyEntityRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);

        EntityType<?> target = entity.getDisplayEntity();
        LivingEntityRenderState tempRenderState;

        boolean isPlayer = target == EntityTypes.PLAYER;
        if (isPlayer) {
            state.isPlayer = true;
            state.isSlim = entity.data.isSlim;

            AvatarRenderState avatarState = new AvatarRenderState();
            avatarState.skin = DefaultPlayerSkin.getDefaultSkin();
            tempRenderState = avatarState;
        } else {
            tempRenderState = new LivingEntityRenderState();
        }

        tempRenderState.entityType = Objects.requireNonNullElse(target, EntityTypes.ARMOR_STAND);

        @SuppressWarnings("unchecked")
        var renderer = (LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>) dispatcher.getRenderer(tempRenderState);

        state.delegateRenderer = renderer;
        state.delegateState = renderer.createRenderState();

        LivingEntityRenderState delegateState = state.delegateState;
        delegateState.lightCoords = LightCoordsUtil.getLightCoords(entity.level(), BlockPos.containing(entity.position()));
        delegateState.bodyRot = entity.yBodyRot;
        delegateState.xRot = entity.getXRot();
        delegateState.yRot = Mth.wrapDegrees(entity.yHeadRot - delegateState.bodyRot);

        if (entity.data.hasWalkAnim) {
            delegateState.walkAnimationPos = entity.walkAnimation.position(partialTicks);
            delegateState.walkAnimationSpeed = entity.walkAnimation.speed(partialTicks);
        }

        if (isPlayer) {
            AvatarRenderState avatarRenderState = (AvatarRenderState) delegateState;
            avatarRenderState.id = entity.getId();
            avatarRenderState.isCrouching = entity.crouching;
            avatarRenderState.pose = Pose.CROUCHING;
            avatarRenderState.swingAnimationType = SwingAnimationType.WHACK;
            avatarRenderState.attackTime = entity.getAttackAnim(partialTicks);
        }

        state.delegateEntityType = target;
        state.animState = entity.animationState;

        ((DirectorLivingEntityRenderState) state.delegateState).director$setAnimState(entity.animationState);
    }

    @Override
    public void submit(DummyEntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        if (state.delegateState == null)
            return;

        if (state.isPlayer) {
            @SuppressWarnings("unchecked")
            var accessor = (LivingEntityRendererAccessor<?, ?, PlayerModel>) state.delegateRenderer;
            accessor.setModel(state.isSlim ? playerModelSlim : playerModelWide);
        }

        state.delegateRenderer.submit(state.delegateState, poseStack, submitNodeCollector, camera);
    }

    @Override
    public boolean shouldRender(DummyEntity entity, Frustum culler, double camX, double camY, double camZ) {
        return DirectorClient.renderState.shouldRenderScene;
    }
}
