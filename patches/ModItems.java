package kr.lastclass;

import kr.lastclass.item.AttendanceBookItem;
import kr.lastclass.item.MemoryClueItem;
import kr.lastclass.item.SchoolMapItem;
import kr.lastclass.item.StoryKeyringItem;
import kr.lastclass.story.StoryProgress;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class ModItems {
    public static final Item OLD_ATTENDANCE_BOOK = register("old_attendance_book",
            AttendanceBookItem::new, new Item.Properties().stacksTo(1));
    public static final Item SCHOOL_MAP = register("school_map",
            SchoolMapItem::new, new Item.Properties().stacksTo(1));

    public static final Item CLASS_PHOTO = register("class_photo", props -> new MemoryClueItem(props,
            "6학년 2반 단체 사진. 다섯 명이 어깨를 맞대고 웃고 있다. 사진 뒤에는 '서윤아, 마지막 종례 때 보자'라고 적혀 있다.",
            StoryProgress.PHOTO, "단체 사진", false), new Item.Properties().stacksTo(1));
    public static final Item TEACHER_NOTE = register("teacher_note", props -> new MemoryClueItem(props,
            "교무실 메모: '서윤의 전학 서류를 앨범에도 남겨 둘 것. 아이들이 이름을 잊지 않도록 사진 뒷면에도 적어 두었다.'",
            StoryProgress.TEACHER, "교무실 메모", false), new Item.Properties().stacksTo(1));
    public static final Item FIRE_REPORT = register("fire_report", props -> new MemoryClueItem(props,
            "화재 조사 기록: 축제 준비 중 영상실의 오래된 전기 설비에서 화재가 발생했다. 학생과 교직원은 모두 대피했다. 학교는 이후 폐쇄되었다.",
            StoryProgress.FIRE, "화재 조사 기록", false), new Item.Properties().stacksTo(1));
    public static final Item BELL_FRAGMENT = register("bell_fragment", props -> new MemoryClueItem(props,
            "종 조각 안쪽에 새겨진 문장: '서윤아, 우리가 잊어도 함께 보낸 시간은 없어지지 않아.'",
            StoryProgress.BELL, "종 조각", false), new Item.Properties().stacksTo(1));
    public static final Item OLD_KEYRING = register("old_keyring", StoryKeyringItem::new,
            new Item.Properties().stacksTo(1));

    public static final Item VOICE_CASSETTE = register("voice_cassette", props -> new MemoryClueItem(props,
            "방송실 카세트. 버튼은 눌리지 않는데, 재생을 누르자 오래된 목소리가 흘러나온다.",
            StoryProgress.TAPE, "방송실 카세트", false), new Item.Properties().stacksTo(1));
    public static final Item STUDENT_DIARY = register("student_diary", props -> new MemoryClueItem(props,
            "2학년 6반 일기. 서윤의 이름이 여러 번 지워졌다가 다시 적혀 있다.",
            StoryProgress.DIARY, "학생의 일기", false), new Item.Properties().stacksTo(1));
    public static final Item REPLY_LETTER = register("reply_letter", props -> new MemoryClueItem(props,
            "보내지 못한 답장. 편지 끝에는 운동장 뒤에서 만나자는 약속이 적혀 있다.",
            StoryProgress.LETTER, "답장", false), new Item.Properties().stacksTo(1));
    public static final Item LAST_PHOTO = register("last_photo", props -> new MemoryClueItem(props,
            "사진 속 빈자리에 서윤이 서 있다. 사진 뒷면에는 '늦게 와서 미안해'라고 적혀 있다.",
            StoryProgress.LAST_PHOTO, "마지막 단체 사진", false), new Item.Properties().stacksTo(1));

    private static Item register(String name, java.util.function.Function<Item.Properties, Item> factory,
                                 Item.Properties properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, LastClass.id(name));
        Item item = factory.apply(properties.setId(key));
        Registry.register(BuiltInRegistries.ITEM, key, item);
        return item;
    }

    private static final ResourceKey<CreativeModeTab> TAB_KEY =
            ResourceKey.create(Registries.CREATIVE_MODE_TAB, LastClass.id("story"));
    private static final CreativeModeTab STORY_TAB = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB, TAB_KEY,
            FabricCreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.lastclass.story"))
                    .icon(() -> new ItemStack(OLD_ATTENDANCE_BOOK))
                    .displayItems((parameters, output) -> {
                        output.accept(OLD_ATTENDANCE_BOOK);
                        output.accept(SCHOOL_MAP);
                        output.accept(CLASS_PHOTO);
                        output.accept(TEACHER_NOTE);
                        output.accept(FIRE_REPORT);
                        output.accept(BELL_FRAGMENT);
                        output.accept(OLD_KEYRING);
                        output.accept(VOICE_CASSETTE);
                        output.accept(STUDENT_DIARY);
                        output.accept(REPLY_LETTER);
                        output.accept(LAST_PHOTO);
                        output.accept(ModBlocks.SCHOOL_FLOOR);
                        output.accept(ModBlocks.CRACKED_FLOOR);
                        output.accept(ModBlocks.SCHOOL_WALL);
                        output.accept(ModBlocks.SCHOOL_CEILING);
                        output.accept(ModBlocks.CHARRED_WALL);
                        output.accept(ModBlocks.ASH_WEB);
                        output.accept(ModBlocks.CLOUDY_WINDOW);
                        output.accept(ModBlocks.CLASS_DESK);
                        output.accept(ModBlocks.DESK_TOP);
                        output.accept(ModBlocks.ARCHIVE_SHELF);
                        output.accept(ModBlocks.BELL_STAND);
                        output.accept(ModBlocks.SEALED_GATE);
                        output.accept(ModBlocks.LAST_BELL);
                        output.accept(ModBlocks.FINAL_SEAT);
                    }).build());

    public static void initialize() { }

    private ModItems() { }
}
