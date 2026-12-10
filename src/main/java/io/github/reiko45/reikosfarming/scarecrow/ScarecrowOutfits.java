package io.github.reiko45.reikosfarming.scarecrow;

import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Outfits for the Scarecrow. A scarecrow wears one hat and one coat, each with an effect on the
 * field it guards:
 *
 * <ul>
 * <li>{@link #STRAW_HAT Straw Hat}: a wide brim, seen from further off. It guards twice as far,
 * and so does its coat.</li>
 * <li>{@link #LANTERN_HAT Lantern Hat}: a lantern on top of its hat lights up the field like a
 * lantern does, so monsters don't spawn around it and crops keep growing at night.</li>
 * <li>{@link #PEST_PONCHO Pest Poncho}: woven with bug-repelling herbs. Crops in its reach never
 * catch pests, and pests already on them leave.</li>
 * <li>{@link #SPOOKY_CLOAK Spooky Cloak}: monsters in its reach leave the farm alone. Creepers don't
 * blast holes in it, endermen don't carry off its pumpkins and melons, and ravagers don't flatten
 * it.</li>
 * </ul>
 *
 * <p>The outfit is part of the scarecrow's block state, so it shows on the model and is kept when
 * the world is saved. Right-click a scarecrow with an outfit to dress it (the one it wore in that
 * slot comes back to you); sneak and right-click it with an empty hand to take its coat off, then
 * its hat. Breaking it drops what it wears.
 */
public final class ScarecrowOutfits {
    /** What a scarecrow wears on its head. It starts with a brown felt hat that does nothing special. */
    public enum Hat implements StringRepresentable {
        FELT_HAT("felt_hat"),
        STRAW_HAT("straw_hat"),
        LANTERN_HAT("lantern_hat");

        private final String name;

        Hat(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** What a scarecrow wears over its straw body. It starts with nothing. */
    public enum Coat implements StringRepresentable {
        NONE("none"),
        PEST_PONCHO("pest_poncho"),
        SPOOKY_CLOAK("spooky_cloak");

        private final String name;

        Coat(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final EnumProperty<Hat> HAT = EnumProperty.create("hat", Hat.class);
    public static final EnumProperty<Coat> COAT = EnumProperty.create("coat", Coat.class);

    public static final DeferredItem<ScarecrowOutfitItem> STRAW_HAT = ModRegistries.ITEMS.register("straw_hat",
            () -> new ScarecrowOutfitItem(new Item.Properties().stacksTo(16), Hat.STRAW_HAT, null));
    public static final DeferredItem<ScarecrowOutfitItem> LANTERN_HAT = ModRegistries.ITEMS.register("lantern_hat",
            () -> new ScarecrowOutfitItem(new Item.Properties().stacksTo(16), Hat.LANTERN_HAT, null));
    public static final DeferredItem<ScarecrowOutfitItem> PEST_PONCHO = ModRegistries.ITEMS.register("pest_poncho",
            () -> new ScarecrowOutfitItem(new Item.Properties().stacksTo(16), null, Coat.PEST_PONCHO));
    public static final DeferredItem<ScarecrowOutfitItem> SPOOKY_CLOAK = ModRegistries.ITEMS.register("spooky_cloak",
            () -> new ScarecrowOutfitItem(new Item.Properties().stacksTo(16), null, Coat.SPOOKY_CLOAK));

    /** Every outfit, hats first, in creative tab order. */
    public static final List<DeferredItem<ScarecrowOutfitItem>> ALL = List.of(STRAW_HAT, LANTERN_HAT, PEST_PONCHO, SPOOKY_CLOAK);

    private ScarecrowOutfits() {
    }

    /** Called while the mod loads, so the outfits are registered with everything else. */
    public static void bootstrap() {
    }

    /** The outfit item for a hat, or empty for the plain felt hat. */
    public static ItemStack itemFor(Hat hat) {
        for (DeferredItem<ScarecrowOutfitItem> outfit : ALL) {
            if (outfit.get().hat() == hat) {
                return new ItemStack(outfit.get());
            }
        }
        return ItemStack.EMPTY;
    }

    /** The outfit item for a coat, or empty for none. */
    public static ItemStack itemFor(Coat coat) {
        for (DeferredItem<ScarecrowOutfitItem> outfit : ALL) {
            if (outfit.get().coat() == coat) {
                return new ItemStack(outfit.get());
            }
        }
        return ItemStack.EMPTY;
    }

    public static Hat hat(BlockState scarecrow) {
        return scarecrow.hasProperty(HAT) ? scarecrow.getValue(HAT) : Hat.FELT_HAT;
    }

    public static Coat coat(BlockState scarecrow) {
        return scarecrow.hasProperty(COAT) ? scarecrow.getValue(COAT) : Coat.NONE;
    }

    /** How bright a scarecrow is: a Lantern Hat shines like a lantern. */
    public static int lightLevel(BlockState scarecrow) {
        return hat(scarecrow) == Hat.LANTERN_HAT ? 15 : 0;
    }
}
