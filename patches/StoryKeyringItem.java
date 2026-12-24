package kr.lastclass.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** The key only works when the player uses it directly on the custom sealed-gate block. */
public final class StoryKeyringItem extends Item {
    public StoryKeyringItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        user.sendSystemMessage(Component.literal("§7잠긴 별관 문을 바라보고 열쇠고리로 우클릭하자."));
        return InteractionResult.SUCCESS;
    }
}
