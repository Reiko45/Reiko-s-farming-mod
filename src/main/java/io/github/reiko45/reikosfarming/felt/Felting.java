package io.github.reiko45.reikosfarming.felt;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.knitting.YarnKind;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.EnumMap;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Wool felting: wet wool or fiber, rolled and rubbed on a Felting Table, mats into Felt, and felt is cut and shaped into a Felt
 * Hat, Felt Slippers, Felt Boots and a Saddle Pad.
 *
 * <ul>
 *   <li>The Felting Table takes wool (one block makes two Felt), Llama Fiber, Yak Fiber, Bison Wool or Camel Hair (two make
 *       one), or rabbit fur. The fiber has to be wet: a bucket of water on the table felts four batches, a bottle one, and pipes can fill it.
 *       Then roll it by hand ({@code feltingTableRolls} right-clicks), or let a Windmill, Water Wheel or Mill Sweep drive it,
 *       like a fulling mill. Felt keeps the colour of its fiber, and dyes in a Dye Vat.</li>
 *   <li>Felt goods are crafted from felt all of one kind ({@link FeltworkRecipe}), in its colour, and like knitwear what the felt
 *       was decides how warm they are and how long they last: llama felt is warm, yak and bison felt warmer, camel felt warm, and
 *       bison and camel felt hard-wearing ({@link YarnKind}).</li>
 *   <li>A Felt Hat sheds falling snow, so a snowstorm doesn't chill you any more than a clear night; Felt Slippers make your
 *       footsteps silent to sculk sensors and wardens; Felt Boots are warm and walk over powder snow, like leather boots.</li>
 *   <li>A Saddle Pad goes on a tame, grown horse, donkey or mule under its saddle: a comfortable animal is a happier one, and a
 *       happy horse runs faster (see {@link SaddlePads}).</li>
 * </ul>
 */
public final class Felting {
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, ReikosFarming.MOD_ID);

    // --- The Felting Table

    public static final DeferredBlock<FeltingTableBlock> FELTING_TABLE = ModRegistries.BLOCKS.register("felting_table",
            () -> new FeltingTableBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> FELTING_TABLE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FELTING_TABLE);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FeltingTableBlockEntity>> FELTING_TABLE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("felting_table",
                    () -> BlockEntityType.Builder.of(FeltingTableBlockEntity::new, FELTING_TABLE.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<FeltingRecipe>> FELTING_TYPE =
            ModRegistries.RECIPE_TYPES.register("felting", () -> RecipeType.simple(ReikosFarming.id("felting")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<FeltingRecipe>> FELTING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("felting", FeltingRecipe.Serializer::new);

    // --- Felt

    /** Felted from wool (two from a block) or rabbit fur, in the wool's colour. */
    public static final DeferredItem<Item> WOOL_FELT = ModRegistries.ITEMS.registerSimpleItem("wool_felt");
    /** Felted from Llama Fiber, in the llama's colour: soft and warm. */
    public static final DeferredItem<Item> LLAMA_FELT = ModRegistries.ITEMS.registerSimpleItem("llama_felt");
    /** Felted from Yak Fiber, in the yak's colour: the warmest felt. */
    public static final DeferredItem<Item> YAK_FELT = ModRegistries.ITEMS.registerSimpleItem("yak_felt");
    /** Felted from Bison Wool: dark brown, thick, warm and hard-wearing. */
    public static final DeferredItem<Item> BISON_FELT = ModRegistries.ITEMS.registerSimpleItem("bison_felt");
    /** Felted from Camel Hair: tawny, soft, warm and hard-wearing. */
    public static final DeferredItem<Item> CAMEL_FELT = ModRegistries.ITEMS.registerSimpleItem("camel_felt");

    // --- What's made of it

    /** What felt clothes are, as armour: as light as leather, and dyeable. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> FELT_MATERIAL = ARMOR_MATERIALS.register("felt", () -> new ArmorMaterial(
            Util.make(new EnumMap<>(ArmorItem.Type.class), defense -> {
                defense.put(ArmorItem.Type.BOOTS, 1);
                defense.put(ArmorItem.Type.LEGGINGS, 1);
                defense.put(ArmorItem.Type.CHESTPLATE, 2);
                defense.put(ArmorItem.Type.HELMET, 1);
                defense.put(ArmorItem.Type.BODY, 2);
            }),
            15,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            () -> Ingredient.of(Felting.FELT),
            List.of(new ArmorMaterial.Layer(ReikosFarming.id("felt"), "", true)),
            0.0F,
            0.0F));
    /** How much longer felt clothes last than the durability their slot gives them: leather's five, and boots a little more. */
    public static final int DURABILITY_FACTOR = 5;
    public static final int BOOTS_DURABILITY_FACTOR = 7;

    public static final DeferredItem<FeltClothingItem> FELT_HAT = clothing("felt_hat", ArmorItem.Type.HELMET, FeltClothingItem.Look.HAT,
            DURABILITY_FACTOR);
    public static final DeferredItem<FeltClothingItem> FELT_SLIPPERS = clothing("felt_slippers", ArmorItem.Type.BOOTS,
            FeltClothingItem.Look.SLIPPERS, DURABILITY_FACTOR);
    public static final DeferredItem<FeltClothingItem> FELT_BOOTS = clothing("felt_boots", ArmorItem.Type.BOOTS, FeltClothingItem.Look.BOOTS,
            BOOTS_DURABILITY_FACTOR);
    /** Goes on a horse, donkey or mule, under the saddle. */
    public static final DeferredItem<SaddlePadItem> SADDLE_PAD = ModRegistries.ITEMS.register("saddle_pad",
            () -> new SaddlePadItem(new Item.Properties().stacksTo(1)
                    .component(Felting.FELT_FIBER.get(), YarnKind.WOOL)
                    .component(DataComponents.DYED_COLOR, new DyedItemColor(YarnKind.WOOL.naturalColor(), false))));

    /** What a felt piece was made from, which decides how warm it is and how long it lasts. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<YarnKind>> FELT_FIBER =
            ModRegistries.DATA_COMPONENTS.registerComponentType("felt_fiber",
                    builder -> builder.persistent(YarnKind.CODEC).networkSynchronized(YarnKind.STREAM_CODEC));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<FeltworkRecipe>> FELTWORK_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("feltwork", FeltworkRecipe.Serializer::new);

    /** The Saddle Pad a horse, donkey or mule wears, if it wears one. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SaddlePads.Pad>> WORN_SADDLE_PAD =
            ModRegistries.ATTACHMENT_TYPES.register("saddle_pad",
                    () -> AttachmentType.builder(() -> SaddlePads.Pad.NONE).serialize(SaddlePads.Pad.CODEC, SaddlePads.Pad::worn)
                            .sync(SaddlePads.Pad.STREAM_CODEC).build());

    // --- Tags

    /** The five felts. Felt goods are made from them, and mend on an anvil with them. */
    public static final TagKey<Item> FELT = ItemTags.create(ReikosFarming.id("felt"));
    /** The felt clothes and the Saddle Pad. */
    public static final TagKey<Item> FELT_GOODS = ItemTags.create(ReikosFarming.id("felt_goods"));
    /** Hats that shed falling snow, so snow falling doesn't make it any colder for whoever wears one: the Felt Hat. */
    public static final TagKey<Item> SHEDS_SNOW = ItemTags.create(ReikosFarming.id("sheds_snow"));
    /** Footwear that makes no sound a sculk sensor or a warden hears: Felt Slippers. */
    public static final TagKey<Item> QUIET_STEPS = ItemTags.create(ReikosFarming.id("quiet_steps"));
    /** The animals that wear a Saddle Pad: horses, donkeys and mules. */
    public static final TagKey<EntityType<?>> SADDLE_PAD_ANIMALS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("saddle_pad_animals"));

    /** The Felting Table, in the creative tab right after the Spinning Wheel. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(FELTING_TABLE_ITEM);
    /** The felt and what's made of it, in the creative tab right after the knitwear. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(WOOL_FELT, LLAMA_FELT, YAK_FELT, BISON_FELT, CAMEL_FELT,
            FELT_HAT, FELT_SLIPPERS, FELT_BOOTS, SADDLE_PAD);
    /** The felts, in order. */
    public static final List<DeferredItem<Item>> FELTS = List.of(WOOL_FELT, LLAMA_FELT, YAK_FELT, BISON_FELT, CAMEL_FELT);
    /** The felt clothes, head to toe. */
    public static final List<DeferredItem<FeltClothingItem>> CLOTHES = List.of(FELT_HAT, FELT_SLIPPERS, FELT_BOOTS);

    private Felting() {
    }

    private static DeferredItem<FeltClothingItem> clothing(String name, ArmorItem.Type type, FeltClothingItem.Look look, int durability) {
        return ModRegistries.ITEMS.register(name, () -> new FeltClothingItem(FELT_MATERIAL, type, look, new Item.Properties()
                .durability(type.getDurability(durability))
                .component(FELT_FIBER.get(), YarnKind.WOOL)
                .component(DataComponents.DYED_COLOR, new DyedItemColor(YarnKind.WOOL.naturalColor(), false))));
    }

    // --- Kinds and colours

    /** The kind of felt {@code stack} is (felt a data pack adds counts as wool), or null if it isn't felt. */
    @Nullable
    public static YarnKind kindOf(ItemStack stack) {
        if (stack.is(LLAMA_FELT.get())) {
            return YarnKind.LLAMA;
        } else if (stack.is(YAK_FELT.get())) {
            return YarnKind.YAK;
        } else if (stack.is(BISON_FELT.get())) {
            return YarnKind.BISON;
        } else if (stack.is(CAMEL_FELT.get())) {
            return YarnKind.CAMEL;
        }
        return stack.is(FELT) ? YarnKind.WOOL : null;
    }

    /** The colour a piece of felt shows in: its dye, else the natural colour of its fiber. */
    public static int colorOf(ItemStack felt) {
        DyeColor dyed = Dyeing.colorOf(felt);
        if (dyed != null) {
            return dyed.getTextureDiffuseColor() & 0xFFFFFF;
        }
        YarnKind kind = kindOf(felt);
        return kind == null ? 0xFFFFFF : kind.naturalColor();
    }

    /** What a felt piece (or Saddle Pad) was made from: wool unless it says otherwise. */
    public static YarnKind fiberOf(ItemStack stack) {
        return stack.getOrDefault(FELT_FIBER.get(), YarnKind.WOOL);
    }

    /** The colour a felt piece (or Saddle Pad) shows in: its dye, else its fiber's natural colour. */
    public static int pieceColor(ItemStack stack) {
        return DyedItemColor.getOrDefault(stack, fiberOf(stack).naturalColor()) & 0xFFFFFF;
    }

    /** "Yak Felt Hat", "Bison Saddle Pad": a felt piece's name with its fiber in front. */
    public static Component pieceName(ItemStack stack, Component name) {
        return Component.translatable("item.reikosfarming.felt_goods", fiberOf(stack).displayName(), name);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        ARMOR_MATERIALS.register(modEventBus);
        modEventBus.addListener(Felting::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(FeltClothingItem::onGameEvent);
        NeoForge.EVENT_BUS.addListener(SaddlePads::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(SaddlePads::onLivingDrops);
    }

    /** Hoppers put fiber on the table and take felt off; pipes water it. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FELTING_TABLE_BLOCK_ENTITY.get(), (table, side) -> table.getItemHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FELTING_TABLE_BLOCK_ENTITY.get(), (table, side) -> table.getFluidHandler());
    }
}
