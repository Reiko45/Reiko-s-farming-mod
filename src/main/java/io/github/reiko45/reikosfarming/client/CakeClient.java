package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cake.CakeDecor;
import io.github.reiko45.reikosfarming.cake.CakeItem;
import io.github.reiko45.reikosfarming.cake.CakeSlice;
import io.github.reiko45.reikosfarming.cake.CakeSliceItem;
import io.github.reiko45.reikosfarming.cake.Cakes;
import io.github.reiko45.reikosfarming.cake.FrostingItem;
import io.github.reiko45.reikosfarming.cake.LayerCakeBlockEntity;
import io.github.reiko45.reikosfarming.cookie.CookieKind;
import io.github.reiko45.reikosfarming.cookie.Cookies;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * Cakes and cookies on the client: layer and birthday cakes in their frosting, sponge and piping colours (set down, as items and on
 * a Cake Stand), Frosting and Slices of Cake in theirs, what's on a Cake Stand, and cookies and cutters drawn in their shape.
 *
 * <p>Tints: a cake's 0 is its frosting, 1 its sponge, 2 its piping; an item's 3 shows its sprinkles (or hides them), and 4 (a
 * birthday cake's candles) is untinted. A slice's 0 is its sponge, 1 its frosting and 2 its sprinkles; Frosting's 1 is its colour.
 */
public final class CakeClient {
    /** Fully see-through: hides a layer of an item's picture. */
    private static final int HIDDEN = 0x00FFFFFF;
    /** The crumb and the icing of a slice of vanilla's cake, the Honey Cake, and the Wedding Cake. */
    private static final int CAKE_SPONGE = 0xE2B276;
    private static final int HONEY_SPONGE = 0xE5AE4C;
    private static final int HONEY_GLAZE = 0xF3C451;

    private CakeClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(Cakes.CAKE_STAND_BLOCK_ENTITY.get(), CakeStandRenderer::new));
        modEventBus.addListener(CakeClient::registerItemColors);
        modEventBus.addListener(CakeClient::registerBlockColors);
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(CakeClient::registerItemProperties));
    }

    private static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> FastColor.ARGB32.opaque(cakeTint(LayerCakeBlockEntity.decorAt(level, pos), tintIndex)),
                Cakes.LAYER_CAKE.get(), Cakes.BIRTHDAY_CAKE.get());
    }

    private static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
            CakeDecor decor = CakeItem.decorOf(stack);
            return switch (tintIndex) {
                case 0, 1 -> FastColor.ARGB32.opaque(cakeTint(decor, tintIndex));
                case 2 -> decor.trim().isPresent() ? FastColor.ARGB32.opaque(cakeTint(decor, 2)) : HIDDEN;
                case 3 -> decor.sprinkles() ? -1 : HIDDEN;
                default -> -1;
            };
        }, Cakes.LAYER_CAKE_ITEM.get(), Cakes.BIRTHDAY_CAKE_ITEM.get());
        event.register((stack, tintIndex) -> tintIndex == 1 ? FastColor.ARGB32.opaque(CakeDecor.frostingRgb(FrostingItem.colorOf(stack))) : -1,
                Cakes.FROSTING.get());
        event.register(CakeClient::sliceTint, Cakes.CAKE_SLICE.get());
    }

    /** A cake's tint {@code tintIndex}, as 0xRRGGBB: its frosting, its sponge, or its piping. */
    public static int cakeTint(CakeDecor decor, int tintIndex) {
        return switch (tintIndex) {
            case 1 -> decor.flavor().color();
            case 2 -> CakeDecor.frostingRgb(decor.trim().orElse(decor.frosting()));
            default -> CakeDecor.frostingRgb(decor.frosting());
        };
    }

    /** A slice's sponge (0), its frosting or icing (1), and its sprinkles (2), from the cake it was cut from. */
    private static int sliceTint(ItemStack stack, int tintIndex) {
        CakeSlice slice = CakeSliceItem.sliceOf(stack);
        CakeDecor decor = slice == null ? null : slice.decor().orElse(null);
        Item cake = slice == null ? Items.CAKE : slice.cake();
        return switch (tintIndex) {
            case 0 -> FastColor.ARGB32.opaque(decor != null ? decor.flavor().color() : sponge(cake));
            case 1 -> FastColor.ARGB32.opaque(decor != null ? CakeDecor.frostingRgb(decor.frosting()) : icing(cake));
            case 2 -> decor != null && decor.sprinkles() ? -1 : HIDDEN;
            default -> -1;
        };
    }

    private static int sponge(@Nullable Item cake) {
        if (cake == io.github.reiko45.reikosfarming.pastry.Pastries.HONEY_CAKE_ITEM.get()) {
            return HONEY_SPONGE;
        }
        return cake == Cakes.WEDDING_CAKE_ITEM.get() ? io.github.reiko45.reikosfarming.cake.SpongeFlavor.VANILLA.color() : CAKE_SPONGE;
    }

    private static int icing(@Nullable Item cake) {
        return cake == io.github.reiko45.reikosfarming.pastry.Pastries.HONEY_CAKE_ITEM.get() ? HONEY_GLAZE : 0xFFFBF2;
    }

    /** {@code reikosfarming:shape}: 0 for a round cookie or cutter, 0.1 a heart, 0.2 a star, 0.3 a person. */
    private static void registerItemProperties() {
        for (CookieKind kind : CookieKind.values()) {
            for (Item item : new Item[] {kind.unbaked().get(), kind.baked().get()}) {
                ItemProperties.register(item, ReikosFarming.id("shape"), (stack, level, entity, seed) -> Cookies.shapeOf(stack).modelValue());
            }
        }
        ItemProperties.register(Cookies.COOKIE_CUTTER.get(), ReikosFarming.id("shape"),
                (stack, level, entity, seed) -> Cookies.shapeOf(stack).modelValue());
    }
}
