package teddy.director.client.mixin.capture_events;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import teddy.director.client.entity.DirectorLivingEntity;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin implements DirectorLivingEntity {
    @Unique private int director$ticksSinceSwing = 0;
    @Unique private boolean director$swungThisTick = false;

    @Override
    public boolean director$swungThisTick() {
        return director$swungThisTick;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void director$updateSwungThisTick(CallbackInfo ci) {
        if (director$swungThisTick && director$ticksSinceSwing++ == 1) {
            director$swungThisTick = false;
        }
    }

    @Inject(
            method = "swing(Lnet/minecraft/world/InteractionHand;Z)V",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/world/entity/LivingEntity;swingTime:I",
                    opcode = Opcodes.PUTFIELD
            )
    )
    private void director$setSwungThisTick(InteractionHand hand, boolean sendToSwingingEntity, CallbackInfo ci) {
        director$swungThisTick = true;
        director$ticksSinceSwing = 0;
    }
}