package kr.lastclass.item;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Short-burst flashlight: grants a brief night-vision cone surrogate and a click cue. */
public final class FlashlightItem extends Item {
    public FlashlightItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        user.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, false, false, true));
        level.playSound(null, user.blockPosition(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.6F, 1.35F);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SMOKE, user.getX(), user.getEyeY() - 0.15D,
                    user.getZ(), 7, 0.16D, 0.12D, 0.16D, 0.01D);
        }
        user.sendSystemMessage(Component.literal("§e손전등 §7— 희미한 빛이 12초 동안 시야를 밝힌다."));
        user.getCooldowns().addCooldown(user.getItemInHand(hand), 180);
        return InteractionResult.SUCCESS;
    }
}
