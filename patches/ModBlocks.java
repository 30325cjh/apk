package kr.lastclass;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.function.Function;

/** All solid blocks used to construct the school are registered by this mod. */
public final class ModBlocks {
    public static final Block SCHOOL_FLOOR = register("school_floor", p -> new Block(p), MapColor.STONE, 2.0F);
    public static final Block CRACKED_FLOOR = register("cracked_floor", p -> new Block(p), MapColor.COLOR_GRAY, 1.8F);
    public static final Block SCHOOL_WALL = register("school_wall", p -> new Block(p), MapColor.COLOR_GRAY, 3.0F);
    public static final Block SCHOOL_CEILING = register("school_ceiling", p -> new Block(p), MapColor.COLOR_GRAY, 3.0F);
    public static final Block CHARRED_WALL = register("charred_wall", p -> new Block(p), MapColor.COLOR_BLACK, 3.0F);
    public static final Block ASH_WEB = register("ash_web", p -> new Block(p), MapColor.COLOR_BLACK, 0.2F);
    public static final Block CLOUDY_WINDOW = register("cloudy_window", p -> new Block(p), MapColor.COLOR_GRAY, 0.3F);
    public static final Block CLASS_DESK = register("class_desk", p -> new Block(p), MapColor.WOOD, 2.0F);
    public static final Block DESK_TOP = register("desk_top", p -> new Block(p), MapColor.WOOD, 1.5F);
    public static final Block ARCHIVE_SHELF = register("archive_shelf", p -> new Block(p), MapColor.WOOD, 2.0F);
    public static final Block BELL_STAND = register("bell_stand", p -> new Block(p), MapColor.STONE, 3.0F);
    public static final Block SEALED_GATE = register("sealed_gate", p -> new Block(p), MapColor.COLOR_BLACK, 8.0F);
    public static final Block LAST_BELL = register("last_bell", p -> new Block(p), MapColor.METAL, 5.0F);
    public static final Block FINAL_SEAT = register("final_seat", p -> new Block(p), MapColor.WOOD, 2.0F);

    public static final Block PAST_FLOOR = register("past_floor", p -> new Block(p), MapColor.SAND, 2.0F);
    public static final Block PAST_CRACKED_FLOOR = register("past_cracked_floor", p -> new Block(p), MapColor.SAND, 1.8F);
    public static final Block PAST_WALL = register("past_wall", p -> new Block(p), MapColor.COLOR_YELLOW, 3.0F);
    public static final Block PAST_WINDOW = register("past_window", p -> new Block(p), MapColor.COLOR_LIGHT_BLUE, 0.3F);
    public static final Block PAST_DESK = register("past_desk", p -> new Block(p), MapColor.WOOD, 2.0F);
    public static final Block PAST_DESK_TOP = register("past_desk_top", p -> new Block(p), MapColor.WOOD, 1.5F);
    public static final Block PAST_SHELF = register("past_shelf", p -> new Block(p), MapColor.WOOD, 2.0F);
    public static final Block PAST_BELL_STAND = register("past_bell_stand", p -> new Block(p), MapColor.METAL, 3.0F);

    private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory,
                                  MapColor color, float strength) {
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, LastClass.id(name));
        Block block = factory.apply(BlockBehaviour.Properties.of().mapColor(color).strength(strength).setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK, blockKey, block);

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, LastClass.id(name));
        Registry.register(BuiltInRegistries.ITEM, itemKey,
                new BlockItem(block, new Item.Properties().setId(itemKey)));
        return block;
    }

    public static void initialize() { }

    private ModBlocks() { }
}
