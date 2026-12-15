package io.github.reiko45.reikosfarming.leather;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Leatherwork: what the leather from the {@link Tanning tannery} is for.
 *
 * <ul>
 *   <li>A Saddle, at last, from leather and iron (a crafting recipe; the saddle is vanilla's).</li>
 *   <li>A {@link HarnessItem Harness} for a horse, donkey or mule: a padded collar with brass hames, traces down its sides and a
 *       breeching round its hindquarters. Harnessed, it pulls a Farm Wagon and walks a Mill Sweep faster (see
 *       {@link Harnesses}).</li>
 *   <li>A {@link LeatherApronItem Leather Apron}, worn on the chest: it takes the edge off sparks, flames and hot coals, and
 *       lets you reach into a hot Stone Hearth Oven without burning yourself. It dyes like leather armour.</li>
 *   <li>A {@link ToolBeltItem Tool Belt} with loops for {@value ToolBeltItem#SLOTS} tools: kept anywhere in your inventory, it
 *       puts the right tool in your hand when you start to break a block, and takes back the one you held.</li>
 * </ul>
 */
public final class Leatherwork {
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, ReikosFarming.MOD_ID);

    /** Tanned work leather: leather armour's protection on the chest, a little tougher, dyeable, mended with leather. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> APRON_LEATHER = ARMOR_MATERIALS.register("apron_leather",
            () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), defense -> {
                        defense.put(ArmorItem.Type.BOOTS, 1);
                        defense.put(ArmorItem.Type.LEGGINGS, 2);
                        defense.put(ArmorItem.Type.CHESTPLATE, 3);
                        defense.put(ArmorItem.Type.HELMET, 1);
                        defense.put(ArmorItem.Type.BODY, 3);
                    }),
                    15,
                    SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> Ingredient.of(Tags.Items.LEATHERS),
                    List.of(new ArmorMaterial.Layer(ReikosFarming.id("leather_apron"), "", true),
                            new ArmorMaterial.Layer(ReikosFarming.id("leather_apron"), "_overlay", false)),
                    0.5F,
                    0.0F));

    public static final DeferredItem<HarnessItem> HARNESS = ModRegistries.ITEMS.register("harness",
            () -> new HarnessItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<LeatherApronItem> LEATHER_APRON = ModRegistries.ITEMS.register("leather_apron",
            () -> new LeatherApronItem(APRON_LEATHER, new Item.Properties()
                    .durability(ArmorItem.Type.CHESTPLATE.getDurability(9))
                    .component(DataComponents.DYED_COLOR, new DyedItemColor(LeatherApronItem.TAN, false))));
    public static final DeferredItem<ToolBeltItem> TOOL_BELT = ModRegistries.ITEMS.register("tool_belt",
            () -> new ToolBeltItem(new Item.Properties().stacksTo(1)));

    /** Whether a horse, donkey or mule wears a Harness. Saved with it, and sent to players nearby so they see it. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> HARNESSED = ModRegistries.ATTACHMENT_TYPES.register(
            "harnessed", () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL, worn -> worn).sync(ByteBufCodecs.BOOL).build());

    // --- Tags

    /** Animals that wear a Harness: horses, donkeys and mules. */
    public static final TagKey<EntityType<?>> HARNESS_ANIMALS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("harness_animals"));
    /** Tools a Tool Belt holds: pickaxes, axes, shovels, hoes, swords, shears, sickles and the like. */
    public static final TagKey<Item> TOOL_BELT_TOOLS = ItemTags.create(ReikosFarming.id("tool_belt_tools"));
    /** What a Leather Apron takes the edge off: flames, burning, campfires and hot floors. Not lava. */
    public static final TagKey<DamageType> APRON_GUARDS = TagKey.create(Registries.DAMAGE_TYPE, ReikosFarming.id("apron_guards"));

    /** The harness, apron and belt, in the creative tab right after the Saddlebags. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(HARNESS, LEATHER_APRON, TOOL_BELT);

    private Leatherwork() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above (and the tannery's) are added in time. */
    public static void register(IEventBus modEventBus) {
        Tanning.register(modEventBus);
        ARMOR_MATERIALS.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(Harnesses::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(Harnesses::onEntityTick);
        NeoForge.EVENT_BUS.addListener(Harnesses::onLivingDrops);
        NeoForge.EVENT_BUS.addListener(LeatherApronItem::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(ToolBeltItem::onLeftClickBlock);
    }
}
