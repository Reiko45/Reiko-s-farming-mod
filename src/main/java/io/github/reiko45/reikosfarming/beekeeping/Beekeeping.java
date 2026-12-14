package io.github.reiko45.reikosfarming.beekeeping;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The beekeeper's gear: a Bee Smoker to calm bees before taking their honey, and a Beekeeper's Veil, Jacket and Trousers that
 * keep their stings out.
 *
 * <ul>
 *   <li>A {@link BeeSmokerItem Bee Smoker}, loaded with dry fuel (sticks, paper, wheat straw, dried kelp), puffs cool smoke where
 *       it's aimed. Bees in the smoke calm down at once and stay calm for {@code smokerCalmTime}, and a hive or bee nest in it
 *       counts as smoked, as though there were a campfire under it: its honey and comb can be taken, and it can even be broken,
 *       without angering the bees (see {@link BeeSmoke}).</li>
 *   <li>The {@link BeekeeperSuitItem suit}, sewn white at a Sewing Table: the veil keeps stings off the face, the jacket and
 *       trousers off the rest. Each piece stops a share of stings; the three together stop them all, and a bee that can't get
 *       through gives up.</li>
 * </ul>
 */
public final class Beekeeping {
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, ReikosFarming.MOD_ID);
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);

    /** A puff of the bellows. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SMOKER_PUFF = SOUND_EVENTS.register("item.bee_smoker.puff",
            () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id("item.bee_smoker.puff")));

    /** How many puffs of fuel a Bee Smoker has left. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SMOKER_FUEL =
            ModRegistries.DATA_COMPONENTS.registerComponentType("smoker_fuel",
                    builder -> builder.persistent(Codec.intRange(0, BeeSmokerItem.MAX_FUEL)).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Until when (in game time) a bee stays calm, or a hive smoked, after a puff from a Bee Smoker. Not saved: smoke clears. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> SMOKED_UNTIL =
            ModRegistries.ATTACHMENT_TYPES.register("smoked_until", () -> AttachmentType.builder(() -> Long.MIN_VALUE).build());

    public static final DeferredItem<BeeSmokerItem> BEE_SMOKER = ModRegistries.ITEMS.register("bee_smoker",
            () -> new BeeSmokerItem(new Item.Properties().stacksTo(1).component(SMOKER_FUEL.get(), 0)));

    /** White cotton drill: leather's protection, mended with cloth on an anvil. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> BEEKEEPER = ARMOR_MATERIALS.register("beekeeper", () -> new ArmorMaterial(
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
            List.of(new ArmorMaterial.Layer(ReikosFarming.id("beekeeper"))),
            0.0F,
            0.0F));

    public static final DeferredItem<BeekeeperSuitItem> BEEKEEPER_VEIL = suit("beekeeper_veil", ArmorItem.Type.HELMET);
    public static final DeferredItem<BeekeeperSuitItem> BEEKEEPER_JACKET = suit("beekeeper_jacket", ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<BeekeeperSuitItem> BEEKEEPER_TROUSERS = suit("beekeeper_trousers", ArmorItem.Type.LEGGINGS);

    /** What a Bee Smoker burns: dry, smouldering stuff. */
    public static final TagKey<Item> SMOKER_FUEL_ITEMS = ItemTags.create(ReikosFarming.id("smoker_fuel"));

    /** The veil, jacket and trousers, in order. */
    public static final List<DeferredItem<BeekeeperSuitItem>> SUIT = List.of(BEEKEEPER_VEIL, BEEKEEPER_JACKET, BEEKEEPER_TROUSERS);
    /** In the creative tab with the other things for the Apiary. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(BEE_SMOKER, BEEKEEPER_VEIL, BEEKEEPER_JACKET, BEEKEEPER_TROUSERS);

    private Beekeeping() {
    }

    private static DeferredItem<BeekeeperSuitItem> suit(String name, ArmorItem.Type type) {
        return ModRegistries.ITEMS.register(name, () -> new BeekeeperSuitItem(BEEKEEPER, type, new Item.Properties()
                .durability(type.getDurability(7))));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        ARMOR_MATERIALS.register(modEventBus);
        SOUND_EVENTS.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(BeekeeperSuitItem::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(BeeSmoke::onChangeTarget);
    }
}
