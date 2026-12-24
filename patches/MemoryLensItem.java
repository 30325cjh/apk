package kr.lastclass.item;

import kr.lastclass.story.StoryProgress;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Lets the player switch between the school's present and remembered past. */
public final class MemoryLensItem extends Item {
    public MemoryLensItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        if (!level.isClientSide() && level instanceof ServerLevel server) {
            StoryProgress.toggleMemoryLayer(user, server);
            user.getCooldowns().addCooldown(user.getItemInHand(hand), 20);
        }
        return InteractionResult.SUCCESS;
    }
}
