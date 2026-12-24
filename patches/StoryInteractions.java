package kr.lastclass;

import kr.lastclass.story.StoryProgress;
import net.fabricmc.fabric.api.event.player.BlockEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;

/** Exact-block interactions: keys never affect ordinary iron bars or nearby terrain. */
public final class StoryInteractions {
    public static void initialize() {
        BlockEvents.USE_ITEM_ON.register((stack, state, level, pos, player, hand, hit) -> {
            if (!state.is(ModBlocks.SEALED_GATE)) return null;
            if (!stack.is(ModItems.OLD_KEYRING)) {
                player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                        "§8이 잠금장치는 오래된 열쇠고리로만 열 수 있다."), true);
                return InteractionResult.SUCCESS;
            }
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (!StoryProgress.hasStarted(player)) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§7출석부의 기록부터 시작해야 한다."));
                return InteractionResult.SUCCESS;
            }

            int opened = 0;
            for (BlockPos target : BlockPos.betweenClosed(pos.offset(-3, -1, -3), pos.offset(3, 1, 3))) {
                if (level.getBlockState(target).is(ModBlocks.SEALED_GATE)) {
                    level.setBlock(target, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                    opened++;
                }
            }
            if (opened > 0) {
                StoryProgress.recordKey(player);
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.IRON_DOOR_OPEN,
                        net.minecraft.sounds.SoundSource.BLOCKS, 0.9F, 0.55F);
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "§e철문 잠금장치가 풀렸다. §8불탄 별관 안쪽에서 종 조각을 찾아라."));
            }
            return InteractionResult.SUCCESS;
        });

        BlockEvents.USE_WITHOUT_ITEM.register((state, level, pos, player, hit) -> {
            if (state.is(ModBlocks.LAST_BELL)) {
                if (!level.isClientSide() && level instanceof ServerLevel server) {
                    StoryProgress.ringBell(player, server, pos);
                }
                return InteractionResult.SUCCESS;
            }
            if (state.is(ModBlocks.FINAL_SEAT)) {
                if (!level.isClientSide()) StoryProgress.finish(player, level);
                return InteractionResult.SUCCESS;
            }
            return null;
        });
    }

    private StoryInteractions() { }
}
