package kr.lastclass.item;

import kr.lastclass.story.StoryProgress;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public final class MemoryClueItem extends Item {
    private final String message;
    private final String progressTag;
    private final String title;

    public MemoryClueItem(Properties properties, String message, String progressTag, String title, boolean ending) {
        super(properties);
        this.message = message;
        this.progressTag = progressTag;
        this.title = title;
    }

    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        user.sendSystemMessage(Component.literal("§7[기억 기록] §f" + this.message));
        level.playSound(null, user.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.7F, 0.85F);
        user.getCooldowns().addCooldown(user.getItemInHand(hand), 20);
        if (this.progressTag != null) {
            StoryProgress.record(user, level, this.progressTag, this.title);
        }
        return InteractionResult.SUCCESS;
    }
}
