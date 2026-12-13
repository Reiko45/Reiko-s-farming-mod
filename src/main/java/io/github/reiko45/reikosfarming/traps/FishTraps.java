package io.github.reiko45.reikosfarming.traps;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Fish traps: a wicker cage sunk in a river, pond, swamp or the sea that catches fish and crayfish by itself.
 *
 * <p>A {@link FishTrapBlock Fish Trap} has to sit in water with plenty of open water around it. Every couple of minutes it
 * catches one thing from the loot table for the water it's in ({@link WaterKind}): salmon and crayfish in rivers, crayfish
 * in swamps, cod and pufferfish in the sea, tropical fish in warm seas, and a mix in ponds and lakes. Bait makes it catch
 * twice as fast. HarvestCraft 2 has no fish of its own, so traps catch vanilla's fish and this mod's Crayfish either way.
 */
public final class FishTraps {
    public static final DeferredBlock<FishTrapBlock> FISH_TRAP = ModRegistries.BLOCKS.register("fish_trap",
            () -> new FishTrapBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.0F)
                    .sound(SoundType.SCAFFOLDING)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> FISH_TRAP_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FISH_TRAP);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FishTrapBlockEntity>> FISH_TRAP_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("fish_trap",
                    () -> BlockEntityType.Builder.of(FishTrapBlockEntity::new, FISH_TRAP.get()).build(null));

    // --- Crayfish

    /** A little freshwater lobster from a Fish Trap in a river, swamp or pond. Cooks like fish. */
    public static final DeferredItem<Item> RAW_CRAYFISH = ModRegistries.ITEMS.register("raw_crayfish",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).build())));
    public static final DeferredItem<Item> COOKED_CRAYFISH = ModRegistries.ITEMS.register("cooked_crayfish",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.6F).build())));
    /** Crayfish boiled up with a potato: a filling bowl, like rabbit stew. */
    public static final DeferredItem<Item> CRAYFISH_BOIL = ModRegistries.ITEMS.register("crayfish_boil",
            () -> new Item(new Item.Properties().stacksTo(1).food(new FoodProperties.Builder().nutrition(10).saturationModifier(0.6F)
                    .usingConvertsTo(Items.BOWL).build())));

    /** The trap, after the Fish Feeder. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(FISH_TRAP_ITEM);
    /** The crayfish, at the end with the other food. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(RAW_CRAYFISH, COOKED_CRAYFISH, CRAYFISH_BOIL);

    /** What baits a Fish Trap, so it catches twice as fast: Earthworms, rotten flesh, bread and raw meat. */
    public static final TagKey<Item> BAIT = ItemTags.create(ReikosFarming.id("fish_trap_bait"));

    /** The kinds of water a trap can sit in, each with its own catch: {@code reikosfarming:gameplay/fish_trap/<kind>}. */
    public enum WaterKind {
        /** Warm and lukewarm seas: tropical fish and pufferfish. */
        WARM_OCEAN,
        /** The sea and beaches: cod, with some salmon and pufferfish. */
        OCEAN,
        /** Rivers: salmon and crayfish. */
        RIVER,
        /** Swamps: mostly crayfish. */
        SWAMP,
        /** Any other water: ponds, lakes and pools. Cod, salmon and crayfish. */
        POND;

        /** The biomes whose water is this kind: biome tag {@code reikosfarming:fish_trap/<kind>}. Ponds are everything else. */
        public TagKey<Biome> biomes() {
            return TagKey.create(Registries.BIOME, ReikosFarming.id("fish_trap/" + getSerializedName()));
        }

        /** What a trap in this water catches. */
        public ResourceKey<LootTable> lootTable() {
            return ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/fish_trap/" + getSerializedName()));
        }

        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** The kind of water in {@code biome}: the first kind whose biome tag it's in, else a pond. */
        public static WaterKind of(Holder<Biome> biome) {
            for (WaterKind kind : values()) {
                if (kind != POND && biome.is(kind.biomes())) {
                    return kind;
                }
            }
            return POND;
        }
    }

    private FishTraps() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(FishTraps::registerCapabilities);
    }

    /** Hoppers put bait in and take the catch out. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FISH_TRAP_BLOCK_ENTITY.get(), (trap, side) -> trap.getItemHandler());
    }
}
