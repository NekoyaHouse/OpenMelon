package dev.zenhao.melon.mixin.entity;

import dev.zenhao.melon.module.modules.render.HandView;
import melon.events.player.PlayerJumpEvent;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity extends MixinEntity {
    @Shadow
    public void jump() {
    }

    @ModifyConstant(method = "getHandSwingDuration", constant = @Constant(intValue = 6))
    private int getHandSwingDuration(int constant) {
        if ((Object) this != MinecraftClient.getInstance().player) return constant;
        return HandView.INSTANCE.isEnabled() && MinecraftClient.getInstance().options.getPerspective().isFirstPerson() ? HandView.INSTANCE.getSwingSpeed() : constant;
    }

    @ModifyArgs(method = "jump", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;setVelocity(Lnet/minecraft/util/math/Vec3d;)V"))
    public void hookVelocity(Args args) {
        if (this.getId() != MinecraftClient.getInstance().player.getId()) return;
        PlayerJumpEvent event = new PlayerJumpEvent(this.getYaw());
        event.post();
        float g = event.getYaw() * (float) (Math.PI / 180.0);

        args.set(0, this.getVelocity().add(-MathHelper.sin(g) * 0.2f, 0.0, MathHelper.cos(g) * 0.2f));
    }
}
