package io.github.reiko45.reikosfarming.candy;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The candy kitchen: sugar, honey, maple, butter and milk boiled into sweets.
 *
 * <ul>
 *   <li>The {@link CandyPotBlock Candy Pot} sits right on top of a fire, with a thermometer clipped to its side. Put in what the
 *       candy needs and it starts to boil, the thermometer climbing; pour it out (an empty hand, or a redstone pulse) into a
 *       {@link CandyTrayBlock Candy Tray} beside it once it's hot enough. Poured right at the candy's temperature it comes out
 *       gold, near it silver or bronze; left too long, it burns. What it makes, and at what temperature, are
 *       {@link CandyRecipe}s: caramels, fudge (chocolate, maple and peanut butter), toffee, marshmallows, candy corn and maple
 *       candy.</li>
 *   <li>Poured candy sets in its tray (faster somewhere cold), then comes out cut in pieces.</li>
 *   <li>The {@link CottonCandySpinnerBlock Cotton Candy Spinner}, over a fire, spins sugar into floss as its crank is turned; a
 *       stick twirls it up into Cotton Candy, pink, or any colour a dye makes it.</li>
 *   <li>Marshmallows toast over a campfire, and make S'mores with chocolate and a cookie; caramels coat a Caramel Apple.</li>
 * </ul>
 *
 * <p>With HarvestCraft 2, its own Caramel, Marshmallows, Candy Corn, S'mores and Caramel Apple come out instead of this mod's
 * (ours go in its {@code c:caramel} and {@code c:marshmellows} too), so they go straight into its recipes.
 */
public final class Candy {
    // --- The Candy Pot

    public static final DeferredBlock<CandyPotBlock> CANDY_POT = ModRegistries.BLOCKS.register("candy_pot",
            () -> new CandyPotBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.COPPER)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> CANDY_POT_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CANDY_POT);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CandyPotBlockEntity>> CANDY_POT_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("candy_pot",
                    () -> BlockEntityType.Builder.of(CandyPotBlockEntity::new, CANDY_POT.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<CandyRecipe>> CANDY_TYPE =
            ModRegistries.RECIPE_TYPES.register("candy_making", () -> RecipeType.simple(ReikosFarming.id("candy_making")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CandyRecipe>> CANDY_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("candy_making", CandyRecipe.Serializer::new);

    // --- The Candy Tray

    public static final DeferredBlock<CandyTrayBlock> CANDY_TRAY = ModRegistries.BLOCKS.register("candy_tray",
            () -> new CandyTrayBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(1.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> CANDY_TRAY_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CANDY_TRAY);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CandyTrayBlockEntity>> CANDY_TRAY_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("candy_tray",
                    () -> BlockEntityType.Builder.of(CandyTrayBlockEntity::new, CANDY_TRAY.get()).build(null));

    // --- The Cotton Candy Spinner

    public static final DeferredBlock<CottonCandySpinnerBlock> COTTON_CANDY_SPINNER = ModRegistries.BLOCKS.register(
            "cotton_candy_spinner", () -> new CottonCandySpinnerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> COTTON_CANDY_SPINNER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(COTTON_CANDY_SPINNER);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CottonCandySpinnerBlockEntity>> COTTON_CANDY_SPINNER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("cotton_candy_spinner",
                    () -> BlockEntityType.Builder.of(CottonCandySpinnerBlockEntity::new, COTTON_CANDY_SPINNER.get()).build(null));

    // --- Candy from the pot

    /** Soft, chewy squares of butter, milk and sugar boiled to firm ball. HarvestCraft's Food Core pours its own Caramel. */
    public static final DeferredItem<Item> CARAMEL = food("caramel", 2, 0.2F, false);
    /** Rich squares of chocolate fudge, boiled to soft ball and beaten smooth. */
    public static final DeferredItem<Item> CHOCOLATE_FUDGE = food("chocolate_fudge", 3, 0.3F, false);
    /** Pale, melting fudge of maple syrup, butter and milk. */
    public static final DeferredItem<Item> MAPLE_FUDGE = food("maple_fudge", 3, 0.3F, false);
    /** Peanut butter fudge, crumbly and sweet. */
    public static final DeferredItem<Item> PEANUT_BUTTER_FUDGE = food("peanut_butter_fudge", 3, 0.4F, false);
    /** Butter and sugar boiled to hard crack, set in a sheet and broken in shards. */
    public static final DeferredItem<Item> TOFFEE = food("toffee", 2, 0.2F, false);
    /** Pillowy marshmallows, sugar syrup whipped with egg white. HarvestCraft's Food Core pours its own Marshmallows. */
    public static final DeferredItem<Item> MARSHMALLOW = food("marshmallow", 1, 0.1F, true);
    /** A marshmallow toasted over a fire, golden outside and molten inside. */
    public static final DeferredItem<Item> TOASTED_MARSHMALLOW = food("toasted_marshmallow", 2, 0.2F, true);
    /** Little striped kernels of buttery sugar, white, orange and yellow. HarvestCraft's Food Extended pours its own. */
    public static final DeferredItem<Item> CANDY_CORN = food("candy_corn", 1, 0.1F, true);
    /** Maple syrup boiled down and set in leaf shapes: it melts on the tongue. */
    public static final DeferredItem<Item> MAPLE_CANDY = food("maple_candy", 2, 0.2F, true);

    // --- And from the spinner, and made with them

    /** A cloud of spun sugar on a stick. Pink unless it was dyed; quick to eat, and it puts a spring in your step. */
    public static final DeferredItem<CottonCandyItem> COTTON_CANDY = ModRegistries.ITEMS.register("cotton_candy",
            () -> new CottonCandyItem(new Item.Properties().food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.1F)
                    .fast().alwaysEdible().build())));
    /** A toasted marshmallow and chocolate pressed between cookies. HarvestCraft's Food Core makes its own S'mores. */
    public static final DeferredItem<Item> SMORE = food("smore", 6, 0.5F, false);
    /** An apple on a stick, dipped in caramel. HarvestCraft's Food Core makes its own Caramel Apple. */
    public static final DeferredItem<Item> CARAMEL_APPLE = food("caramel_apple", 7, 0.5F, false);

    /** The pot, the tray and the spinner, in the creative tab right after the Chocolate Grinder. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(CANDY_POT_ITEM, CANDY_TRAY_ITEM, COTTON_CANDY_SPINNER_ITEM);
    /** The sweets, in the tab right after the chocolate. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(CARAMEL, CHOCOLATE_FUDGE, MAPLE_FUDGE, PEANUT_BUTTER_FUDGE,
            TOFFEE, MARSHMALLOW, TOASTED_MARSHMALLOW, CANDY_CORN, MAPLE_CANDY, COTTON_CANDY, SMORE, CARAMEL_APPLE);

    // --- Tags

    /** What sweetens candy: sugar, any mod's ({@code c:sugar}: Maple Sugar, Molasses), and honey. */
    public static final TagKey<Item> CANDY_SWEETENERS = ItemTags.create(ReikosFarming.id("candy_sweeteners"));
    /** Butter for candy: this mod's plain Butter and HarvestCraft's (not herb or garlic butter). */
    public static final TagKey<Item> CANDY_BUTTERS = ItemTags.create(ReikosFarming.id("candy_butters"));
    /** Milk for candy: a bucket or bottle of cow's or goat's milk, any mod's (not soy milk). */
    public static final TagKey<Item> CANDY_MILK = ItemTags.create(ReikosFarming.id("candy_milk"));
    /** Chocolate for fudge: any of this mod's chocolates, or any mod's chocolate bar. */
    public static final TagKey<Item> CANDY_CHOCOLATES = ItemTags.create(ReikosFarming.id("candy_chocolates"));
    /** What spins into cotton candy: sugar or Maple Sugar. */
    public static final TagKey<Item> COTTON_CANDY_SUGARS = ItemTags.create(ReikosFarming.id("cotton_candy_sugars"));
    /** Caramel, any mod's: HarvestCraft's tag, which its caramel apples, pies and fudge use. */
    public static final TagKey<Item> C_CARAMEL = ItemTags.create(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "caramel"));
    /** Marshmallows, any mod's: HarvestCraft's tag (it spells it that way), which its S'mores use. */
    public static final TagKey<Item> C_MARSHMALLOWS = ItemTags.create(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "marshmellows"));
    /** Marshmallows that toast: this mod's, and HarvestCraft's. */
    public static final TagKey<Item> TOASTABLE_MARSHMALLOWS = ItemTags.create(ReikosFarming.id("toastable_marshmallows"));
    /** What heats a Candy Pot or a Cotton Candy Spinner set right on top of it, when lit: what heats a Fryer. */
    public static final TagKey<Block> CANDY_HEAT_SOURCES = BlockTags.create(ReikosFarming.id("candy_heat_sources"));
    /** What a Candy Tray sets faster beside: ice, packed and blue ice, snow, and an Ice Box. */
    public static final TagKey<Block> CANDY_COOLERS = BlockTags.create(ReikosFarming.id("candy_coolers"));

    private Candy() {
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation, boolean fast) {
        return ModRegistries.ITEMS.register(name, () -> {
            FoodProperties.Builder food = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation);
            return new Item(new Item.Properties().food((fast ? food.fast() : food).build()));
        });
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        // Nothing to listen for: the pot, tray and spinner do their work in their own blocks.
    }
}
