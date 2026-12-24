package kr.lastclass.item;

import kr.lastclass.story.StoryProgress;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public final class SchoolMapItem extends Item {
    public SchoolMapItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        user.sendSystemMessage(Component.literal("§7[학교 안내도] §f서쪽 교실과 교무실을 먼저 살펴보고, 잠긴 철문 너머의 불탄 별관을 확인하자."));
        user.sendSystemMessage(Component.literal("§8기억 복원: " + StoryProgress.count(user) + "/" + StoryProgress.totalClues()
                + "  |  단체 사진 · 교무실 메모 · 화재 기록"));
        user.sendSystemMessage(Component.literal("§8열쇠고리는 철문 가까이에서 사용한다. 종 조각은 별관 깊은 곳에 있다."));
        return InteractionResult.SUCCESS;
    }
}
