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
        user.sendSystemMessage(Component.literal("§7[학교 안내도] §f1층부터 4층까지 조사하자. 운동장, 교무실, 방송실, 과학실, 음악실, 2학년 3반, 옥상 통로를 확인하자."));
        user.sendSystemMessage(Component.literal("§8기억 복원: " + StoryProgress.count(user) + "/" + StoryProgress.totalClues()
                + "  |  젖은 손수건 · 녹아내린 명찰 · 찌그러진 트로피 · 불탄 일기장 · 잠긴 옥상 열쇠"));
        user.sendSystemMessage(Component.literal("§8잠긴 옥상 열쇠는 4층 방화문에만 사용한다. 일반 철창에는 반응하지 않는다."));
        return InteractionResult.SUCCESS;
    }
}
