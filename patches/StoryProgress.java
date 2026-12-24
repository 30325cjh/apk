package kr.lastclass.story;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.List;

/** Persistent, per-player chapter flags for the Last Class campaign. */
public final class StoryProgress {
    public static final String STARTED = "lastclass_started";
    public static final String PHOTO = "lastclass_clue_photo";
    public static final String TEACHER = "lastclass_clue_teacher";
    public static final String FIRE = "lastclass_clue_fire";
    public static final String KEY = "lastclass_clue_key";
    public static final String ENDING = "lastclass_ending_seen";

    // The keyring opens the annex, but only the three memory records count as clues.
    // This shortens the search slightly without removing the locked-wing sequence.
    private static final List<String> REQUIRED = List.of(PHOTO, TEACHER, FIRE);

    public static boolean hasStarted(Player player) {
        return player.entityTags().contains(STARTED);
    }

    public static void begin(Player player) {
        if (hasStarted(player)) {
            player.sendSystemMessage(Component.literal("§8[잔화] §7출석부의 기록은 이미 시작되었다. 안내도를 확인하자."));
            return;
        }
        player.addTag(STARTED);
        player.sendSystemMessage(Component.literal("§8[잔화] §f새봄중학교 2학년 6반. §7세 개의 기억을 찾아 마지막 종례의 장소를 확인하라."));
        player.sendSystemMessage(Component.literal("§7낡은 열쇠고리는 잠긴 철문 가까이에서 사용해야 한다."));
        player.sendSystemMessage(Component.literal("§8복도에서 나는 소리를 무시하지 마라."));
    }

    public static void record(Player player, String tag, String title) {
        if (!hasStarted(player)) {
            player.sendSystemMessage(Component.literal("§7먼저 낡은 출석부를 사용해 학교의 기억을 깨워야 한다."));
            return;
        }

        if (KEY.equals(tag)) {
            if (!player.entityTags().contains(KEY)) player.addTag(KEY);
            return;
        }

        if (!player.entityTags().contains(tag)) {
            player.addTag(tag);
            int found = count(player);
            player.sendSystemMessage(Component.literal("§b기억 복원: §f" + title + " §7(" + found + "/" + totalClues() + ")"));
            if (found == 1) {
                player.sendSystemMessage(Component.literal("§8어딘가에서 책상 다리가 바닥을 긁는 소리가 났다."));
            } else if (found == 2) {
                player.sendSystemMessage(Component.literal("§8복도 끝에서 종이 한 장 넘어가는 소리가 들렸다."));
            } else if (found == totalClues()) {
                player.sendSystemMessage(Component.literal("§e이제 불탄 별관 안쪽을 확인하자. §8누군가 이미 그곳에서 기다리고 있다."));
            }
        } else {
            player.sendSystemMessage(Component.literal("§7이미 읽은 기록이다."));
        }
    }

    public static boolean hasAllClues(Player player) {
        return REQUIRED.stream().allMatch(player.entityTags()::contains);
    }

    public static int count(Player player) {
        return (int) REQUIRED.stream().filter(player.entityTags()::contains).count();
    }

    public static int totalClues() {
        return REQUIRED.size();
    }

    public static void complete(Player player, Level level) {
        if (player.entityTags().contains(ENDING)) {
            player.sendSystemMessage(Component.literal("§8종이 울린 뒤, 복도에는 아침 햇살만 남아 있다."));
            return;
        }
        if (!hasAllClues(player)) {
            player.sendSystemMessage(Component.literal("§8[잔화] §7종소리가 들리지 않는다. 아직 이어지지 않은 기억이 있다. " + count(player) + "/" + totalClues()));
            return;
        }

        player.addTag(ENDING);
        level.playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 1.4F, 0.62F);
        player.sendSystemMessage(Component.literal("§8━━━━━━━━ §f마지막 종례 §8━━━━━━━━"));
        player.sendSystemMessage(Component.literal("§7복도의 교실 문이 하나씩 닫혔다. 마지막 칸에는 오래된 글씨가 남아 있었다."));
        player.sendSystemMessage(Component.literal("§f강서윤. §7그날 모두가 대피한 뒤, 전학 간 친구의 이름만 기록에서 지워져 있었다."));
        player.sendSystemMessage(Component.literal("§7너희는 다시 만나자고 약속했지만, 아무도 폐교를 찾아오지 않았다."));
        player.sendSystemMessage(Component.literal("§f'서윤아, 우리 아직 너를 기억해.'"));
        player.sendSystemMessage(Component.literal("§7멀리서 한 번 더 종이 울렸다. 이번에는 아무도 교실에 없었다."));
        player.sendSystemMessage(Component.literal("§a엔딩: 기억하는 사람 §7— 모든 기억을 복원했다."));
    }

    private StoryProgress() { }
}
