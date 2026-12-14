package io.github.reiko45.reikosfarming.sewing;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Quilting and tailoring: the Sewing Table sews cloth from the Weaving Loom, plain or dyed, with string, yarn or silk thread into
 * patchwork quilts, curtains, rag rugs and Farm Overalls, each in the colours of its cloth.
 *
 * <ul>
 *   <li>{@link QuiltBlock Quilts} (Checkered, Striped, Star) in two colours lie folded, or spread over a bed to wake up warm under.</li>
 *   <li>{@link CurtainBlock Curtains} hang in windows, draw open and shut together, and keep the light out when shut.</li>
 *   <li>{@link RugBlock Rag Rugs} join into one big rug with a border round its edge.</li>
 *   <li>{@link FarmOverallsItem Farm Overalls} keep you off the farmland and thorns off you.</li>
 *   <li>{@link PillowBlock Down Pillows}, filled with Goose Down from the table's filling slot, sit on a floor or a bench, or at
 *       the head of a bed to wake up {@link WellRestedEffect well rested}. A quilt sewn with down in the filling slot comes out
 *       {@link #DOWN_FILLED down-filled}, and keeps you warmer still (see {@link Pillows} and {@link Quilts}).</li>
 * </ul>
 */
public final class Sewing {
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, ReikosFarming.MOD_ID);

    // --- The Sewing Table

    public static final DeferredBlock<SewingTableBlock> SEWING_TABLE = ModRegistries.BLOCKS.register("sewing_table",
            () -> new SewingTableBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> SEWING_TABLE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SEWING_TABLE);

    public static final DeferredHolder<MenuType<?>, MenuType<SewingMenu>> SEWING_TABLE_MENU =
            ModRegistries.MENU_TYPES.register("sewing_table", () -> new MenuType<>(SewingMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredHolder<RecipeType<?>, RecipeType<SewingRecipe>> SEWING_TYPE =
            ModRegistries.RECIPE_TYPES.register("sewing", () -> RecipeType.simple(ReikosFarming.id("sewing")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SewingRecipe>> SEWING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("sewing", SewingRecipe.Serializer::new);

    /** The colours of something sewn: its main cloth's and its trim's. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<FabricColors>> FABRIC_COLORS =
            ModRegistries.DATA_COMPONENTS.registerComponentType("fabric_colors",
                    builder -> builder.persistent(FabricColors.CODEC).networkSynchronized(FabricColors.STREAM_CODEC));

    /** On a quilt: sewn with a filling of Goose Down, for a warmer night under it. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> DOWN_FILLED =
            ModRegistries.DATA_COMPONENTS.registerComponentType("down_filled",
                    builder -> builder.persistent(com.mojang.serialization.Codec.unit(Unit.INSTANCE))
                            .networkSynchronized(net.minecraft.network.codec.StreamCodec.unit(Unit.INSTANCE)));

    // --- Quilts

    public static final DeferredBlock<QuiltBlock> CHECKERED_QUILT = quilt("checkered_quilt", QuiltPattern.CHECKERED);
    public static final DeferredBlock<QuiltBlock> STRIPED_QUILT = quilt("striped_quilt", QuiltPattern.STRIPED);
    public static final DeferredBlock<QuiltBlock> STAR_QUILT = quilt("star_quilt", QuiltPattern.STAR);
    public static final DeferredItem<BlockItem> CHECKERED_QUILT_ITEM = fabricItem(CHECKERED_QUILT, 1);
    public static final DeferredItem<BlockItem> STRIPED_QUILT_ITEM = fabricItem(STRIPED_QUILT, 1);
    public static final DeferredItem<BlockItem> STAR_QUILT_ITEM = fabricItem(STAR_QUILT, 1);

    // --- Curtains and rugs

    public static final DeferredBlock<CurtainBlock> CURTAIN = ModRegistries.BLOCKS.register("curtain",
            () -> new CurtainBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOL)
                    .strength(0.5F)
                    .sound(SoundType.WOOL)
                    .noCollission()
                    .noOcclusion()
                    .ignitedByLava()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> CURTAIN_ITEM = fabricItem(CURTAIN, 64);

    public static final DeferredBlock<RugBlock> RUG = ModRegistries.BLOCKS.register("rag_rug",
            () -> new RugBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOL)
                    .strength(0.1F)
                    .sound(SoundType.WOOL)
                    .ignitedByLava()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> RUG_ITEM = fabricItem(RUG, 64);

    // --- Down Pillows

    public static final DeferredBlock<PillowBlock> PILLOW = ModRegistries.BLOCKS.register("down_pillow",
            () -> new PillowBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOL)
                    .strength(0.3F)
                    .sound(SoundType.WOOL)
                    .noOcclusion()
                    .ignitedByLava()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> PILLOW_ITEM = fabricItem(PILLOW, 16);
    /** Waking up rested on a Down Pillow: mining and chopping faster, and a little quicker on your feet. */
    public static final DeferredHolder<MobEffect, WellRestedEffect> WELL_RESTED = Drinks.MOB_EFFECTS.register("well_rested", WellRestedEffect::new);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FabricBlockEntity>> FABRIC_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("fabric", () -> BlockEntityType.Builder.of(FabricBlockEntity::new,
                    CHECKERED_QUILT.get(), STRIPED_QUILT.get(), STAR_QUILT.get(), CURTAIN.get(), RUG.get(), PILLOW.get()).build(null));

    // --- Farm Overalls

    /** Sturdy work cloth: leather's protection on the legs, dyeable, mended with cloth on an anvil. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> WORK_CLOTH = ARMOR_MATERIALS.register("work_cloth", () -> new ArmorMaterial(
            Util.make(new EnumMap<>(ArmorItem.Type.class), defense -> {
                defense.put(ArmorItem.Type.BOOTS, 1);
                defense.put(ArmorItem.Type.LEGGINGS, 2);
                defense.put(ArmorItem.Type.CHESTPLATE, 3);
                defense.put(ArmorItem.Type.HELMET, 1);
                defense.put(ArmorItem.Type.BODY, 3);
            }),
            15,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            () -> Ingredient.of(Textiles.CLOTH_TAG),
            List.of(new ArmorMaterial.Layer(ReikosFarming.id("farm_overalls"), "", true),
                    new ArmorMaterial.Layer(ReikosFarming.id("farm_overalls"), "_overlay", false)),
            0.0F,
            0.0F));

    public static final DeferredItem<FarmOverallsItem> FARM_OVERALLS = ModRegistries.ITEMS.register("farm_overalls",
            () -> new FarmOverallsItem(WORK_CLOTH, new Item.Properties()
                    .durability(ArmorItem.Type.LEGGINGS.getDurability(7))
                    .component(DataComponents.DYED_COLOR, new DyedItemColor(FarmOverallsItem.DENIM, false))));

    // --- Tags

    /** What a Sewing Table sews with: string (silk thread too, in {@code c:strings}) and any yarn. */
    public static final TagKey<Item> SEWING_THREAD = ItemTags.create(ReikosFarming.id("sewing_thread"));
    /** The three quilts. */
    public static final TagKey<Item> QUILTS = ItemTags.create(ReikosFarming.id("quilts"));
    /** Thorns that Farm Overalls keep out: a sweet berry bush's and a thorny hedge's. */
    public static final TagKey<DamageType> THORNY = TagKey.create(Registries.DAMAGE_TYPE, ReikosFarming.id("thorny"));

    /** The quilts, in order. */
    public static final List<DeferredBlock<QuiltBlock>> QUILT_BLOCKS = List.of(CHECKERED_QUILT, STRIPED_QUILT, STAR_QUILT);
    /** The Sewing Table, in the creative tab right after the Spinning Wheel. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(SEWING_TABLE_ITEM);
    /** What it sews, in the creative tab right after the knitted clothes. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(CHECKERED_QUILT_ITEM, STRIPED_QUILT_ITEM, STAR_QUILT_ITEM,
            CURTAIN_ITEM, RUG_ITEM, PILLOW_ITEM, FARM_OVERALLS);

    private Sewing() {
    }

    private static DeferredBlock<QuiltBlock> quilt(String name, QuiltPattern pattern) {
        return ModRegistries.BLOCKS.register(name, () -> new QuiltBlock(pattern, BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOL)
                .strength(0.6F)
                .sound(SoundType.WOOL)
                .noOcclusion()
                .ignitedByLava()
                .pushReaction(PushReaction.DESTROY)));
    }

    private static <B extends net.minecraft.world.level.block.Block> DeferredItem<BlockItem> fabricItem(DeferredBlock<B> block, int stack) {
        return ModRegistries.ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties().stacksTo(stack)
                .component(FABRIC_COLORS.get(), FabricColors.DEFAULT)));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        ARMOR_MATERIALS.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(Quilts::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(Quilts::onWakeUp);
        NeoForge.EVENT_BUS.addListener(FarmOverallsItem::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(FarmOverallsItem::onFarmlandTrample);
    }
}
