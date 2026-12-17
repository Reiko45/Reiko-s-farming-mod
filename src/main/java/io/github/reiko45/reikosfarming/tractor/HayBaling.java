package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Hay: the Hay Baler for the Farm Tractor ({@link BalerEntity}), which cuts grass and grain and packs it into hay bales,
 * and what hay is worth to the farm's animals.
 *
 * <p>A hay bale is worth {@value #FEED_PER_BALE} Animal Feed wherever animals are fed: a Feeding Trough takes it as nine
 * feed, a Silo as nine crops (which it turns into nine feed), and a Horse Stall's manger as nine meals. The bales are
 * vanilla hay bales, so horses and llamas eat them too, and they craft back into wheat.
 */
public final class HayBaling {
    /** What one hay bale is worth, in Animal Feed (or crops, in a Silo). */
    public static final int FEED_PER_BALE = 9;
    /**
     * What one Haylage Bale is worth: a third more than hay, being richer and kept green in its wrap (see {@link BaleWrapping}).
     */
    public static final int HAYLAGE_FEED = 12;

    /** Hay bales: what troughs, silos and stall mangers count as {@value #FEED_PER_BALE} feed. */
    public static final TagKey<Item> HAY_BALES = ItemTags.create(ReikosFarming.id("hay_bales"));
    /** Plants the baler cuts down and bales: grass and ferns. Tall ones count twice. */
    public static final TagKey<Block> BALER_CUTS = TagKey.create(Registries.BLOCK, ReikosFarming.id("baler_cuts"));
    /** Grain crops the baler harvests (and replants) when they're ripe: wheat, and HarvestCraft's barley, oats and rye. */
    public static final TagKey<Block> BALER_CROPS = TagKey.create(Registries.BLOCK, ReikosFarming.id("baler_crops"));
    /** What the baler packs into hay from the grain it harvests. Anything else it picks (seeds) goes in its chamber. */
    public static final TagKey<Item> BALED_CROPS = ItemTags.create(ReikosFarming.id("baled_crops"));

    public static final DeferredItem<AttachmentItem> BALER = ModRegistries.ITEMS.register("baler",
            () -> new AttachmentItem(new Item.Properties().stacksTo(1), HayBaling.BALER_ENTITY));

    // Narrower than it's drawn, like the other attachments, so it doesn't get in the way of clicking the tractor.
    public static final DeferredHolder<EntityType<?>, EntityType<BalerEntity>> BALER_ENTITY = ModRegistries.ENTITY_TYPES.register("baler",
            () -> EntityType.Builder.<BalerEntity>of(BalerEntity::new, MobCategory.MISC)
                    .sized(2.2F, 1.1F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("baler"));

    /** The baler's bale chamber: one row of nine slots that bales (and spare seeds) only come out of. */
    public static final DeferredHolder<MenuType<?>, MenuType<ChestMenu>> BALER_MENU =
            ModRegistries.MENU_TYPES.register("baler", () -> new MenuType<ChestMenu>((id, inventory) ->
                    new AttachmentMenu(menuType(), id, inventory, new SimpleContainer(BalerEntity.ROWS * 9), BalerEntity.ROWS, stack -> false),
                    FeatureFlags.DEFAULT_FLAGS));

    private HayBaling() {
    }

    private static MenuType<ChestMenu> menuType() {
        return BALER_MENU.get();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
    }

    /**
     * What one of {@code stack}, a hay bale, is worth in Animal Feed: {@value #HAYLAGE_FEED} for a Haylage Bale,
     * {@value #FEED_PER_BALE} for any other.
     */
    public static int feedPerBale(ItemStack stack) {
        return stack.is(BaleWrapping.HAYLAGE_BALES) ? HAYLAGE_FEED : FEED_PER_BALE;
    }

    /** Whether {@code stack} is a hay bale (a Haylage Bale too), worth {@link #feedPerBale} feed. */
    public static boolean isHayBale(ItemStack stack) {
        return !stack.isEmpty() && stack.is(HAY_BALES);
    }
}
