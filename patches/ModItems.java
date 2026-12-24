package kr.lastclass;

import kr.lastclass.item.AttendanceBookItem;
import kr.lastclass.item.MemoryClueItem;
import kr.lastclass.item.MemoryLensItem;
import kr.lastclass.item.FlashlightItem;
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

    public static final Item FLASHLIGHT = register("flashlight", FlashlightItem::new,
            new Item.Properties().stacksTo(1));
    public static final Item CRACKED_GLASSES = register("cracked_glasses", MemoryLensItem::new,
            new Item.Properties().stacksTo(1));
    public static final Item LIGHTER = register("lighter", MemoryLensItem::new,
            new Item.Properties().stacksTo(1));

    public static final Item CLASS_PHOTO = register("class_photo", props -> new MemoryClueItem(props,
            "젖은 손수건. 모서리에 404라는 숫자가 실로 수놓아져 있다.",
            StoryProgress.PHOTO, "젖은 손수건", false), new Item.Properties().stacksTo(1));
    public static final Item TEACHER_NOTE = register("teacher_note", props -> new MemoryClueItem(props,
            "녹아내린 명찰. 2학년 3반이라는 글자와 지워진 이름의 흔적이 남아 있다.",
            StoryProgress.TEACHER, "녹아내린 명찰", false), new Item.Properties().stacksTo(1));
    public static final Item FIRE_REPORT = register("fire_report", props -> new MemoryClueItem(props,
            "찌그러진 트로피. 밑면에 '그날 장난은 우리 모두의 비밀'이라고 긁혀 있다.",
            StoryProgress.FIRE, "찌그러진 트로피", false), new Item.Properties().stacksTo(1));
    public static final Item BELL_FRAGMENT = register("bell_fragment", props -> new MemoryClueItem(props,
            "종 조각 안쪽에 새겨진 문장: '서윤아, 우리가 잊어도 함께 보낸 시간은 없어지지 않아.'",
            StoryProgress.BELL, "종 조각", false), new Item.Properties().stacksTo(1));
    public static final Item OLD_KEYRING = register("old_keyring", StoryKeyringItem::new,
            new Item.Properties().stacksTo(1));

    public static final Item VOICE_CASSETTE = register("voice_cassette", props -> new MemoryClueItem(props,
            "방송실 카세트. 버튼은 눌리지 않는데, 재생을 누르자 오래된 목소리가 흘러나온다.",
            StoryProgress.TAPE, "방송실 카세트", false), new Item.Properties().stacksTo(1));
    public static final Item STUDENT_DIARY = register("student_diary", props -> new MemoryClueItem(props,
            "불탄 일기장. 마지막으로 남은 문장은 '창고 문을 잠근 건 우리였다.'",
            StoryProgress.DIARY, "불탄 일기장", false), new Item.Properties().stacksTo(1));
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
                        output.accept(FLASHLIGHT);
                        output.accept(CRACKED_GLASSES);
                        output.accept(LIGHTER);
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
                        output.accept(ModBlocks.PAST_FLOOR);
                        output.accept(ModBlocks.PAST_CRACKED_FLOOR);
                        output.accept(ModBlocks.PAST_WALL);
                        output.accept(ModBlocks.PAST_WINDOW);
                        output.accept(ModBlocks.PAST_DESK);
                        output.accept(ModBlocks.PAST_DESK_TOP);
                        output.accept(ModBlocks.PAST_SHELF);
                        output.accept(ModBlocks.PAST_BELL_STAND);
                    }).build());

    public static void initialize() { }

    private ModItems() { }
}
