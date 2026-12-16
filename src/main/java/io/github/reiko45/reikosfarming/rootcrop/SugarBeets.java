package io.github.reiko45.reikosfarming.rootcrop;

import io.github.reiko45.reikosfarming.maple.MapleTapping;
import io.github.reiko45.reikosfarming.maple.SapBoilerBlockEntity;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Sugar beets, a cool-country crop sown from seed, and the sugar in them.
 *
 * <ul>
 *   <li>They grow faster where it's cool (taigas, hills, snowy lands), slower in deserts, savannas and badlands, and the frost
 *       doesn't touch them ({@code reikosfarming:frost_hardy}). They like limed soil. Seeds turn up in taiga and hill grass, and
 *       wandering traders sell them.</li>
 *   <li>The Cane Press squeezes two sugar beets into a Beet Syrup, leaving Beet Pulp behind. Boiled on in a Sap Boiler over a fire,
 *       a Beet Syrup turns to two Beet Sugar, which crafts into sugar. Both sweeten anything that takes sugar ({@code c:sugar}),
 *       and the syrup sweetens gingerbread like molasses.</li>
 *   <li>Beet Pulp is good feed: one makes two Animal Feed.</li>
 * </ul>
 */
public final class SugarBeets {
    /** Knobbly seed clusters that sow sugar beets. */
    public static final DeferredItem<PlantingItem> SUGAR_BEET_SEEDS = ModRegistries.ITEMS.register("sugar_beet_seeds",
            () -> new PlantingItem(RootCrops.SUGAR_BEET_CROP.get(), new Item.Properties()));
    /** A big, pale, conical root, full of sugar. Not for eating as it is: press it. */
    public static final DeferredItem<Item> SUGAR_BEET = ModRegistries.ITEMS.registerSimpleItem("sugar_beet");
    /** Dark, thick syrup pressed from sugar beets: a sweetener, and boiled on, sugar. */
    public static final DeferredItem<Item> BEET_SYRUP = ModRegistries.ITEMS.registerSimpleItem("beet_syrup");
    /** White sugar boiled out of beet syrup. */
    public static final DeferredItem<Item> BEET_SUGAR = ModRegistries.ITEMS.registerSimpleItem("beet_sugar");
    /** The shredded beet left in the press once the juice is out: animal feed. */
    public static final DeferredItem<Item> BEET_PULP = ModRegistries.ITEMS.registerSimpleItem("beet_pulp");

    /** The seeds and beets, at the end of the creative tab with the other crops. */
    public static final List<DeferredItem<? extends Item>> CROPS = List.of(SUGAR_BEET_SEEDS, SUGAR_BEET);
    /** What's made of them, right after the Cane Press's goods. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(BEET_SYRUP, BEET_SUGAR, BEET_PULP);

    /** Sugar beet seeds, HarvestCraft's way: {@code c:seeds/sugarbeet}. */
    public static final TagKey<Item> SEEDS_SUGAR_BEET = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "seeds/sugarbeet"));
    /** Beet Sugar a Beet Syrup boils into in a Sap Boiler. */
    public static final int SUGAR_PER_SYRUP = 2;

    private SugarBeets() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
    }

    /**
     * What a syrup boils on into in a Sap Boiler: two Beet Sugar from a Beet Syrup, two Maple Sugar from maple syrup (see
     * {@link SapBoilerBlockEntity}).
     */
    public static ItemStack sugarFrom(ItemStack syrup) {
        return syrup.is(BEET_SYRUP.get()) ? new ItemStack(BEET_SUGAR.get(), SUGAR_PER_SYRUP)
                : new ItemStack(MapleTapping.MAPLE_SUGAR.get(), SapBoilerBlockEntity.SUGAR_PER_SYRUP);
    }
}
