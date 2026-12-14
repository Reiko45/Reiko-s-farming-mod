package io.github.reiko45.reikosfarming.sunflower;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Sunflowers as a crop: grown tall from Sunflower Seeds for more seeds, roasted for a snack and pressed for Sunflower Oil.
 *
 * <ul>
 *   <li>A vanilla sunflower picked apart gives two Sunflower Seeds to start with. They grow on farmland into tall sunflowers
 *       ({@link SunflowerCropBlock}), whose ripe heads give three to five seeds.</li>
 *   <li>The seeds roast in any fire into Roasted Sunflower Seeds (HarvestCraft 2 Food Core's, with it). They're sunflower
 *       seeds to every recipe ({@code c:nuts/sunflowerseeds}), and Food Core's own seeds plant the crop too.</li>
 *   <li>The Oil Press squeezes two seeds into a Sunflower Oil, and a whole vanilla sunflower into two. It's a cooking oil to
 *       every recipe ({@code c:cookingoil}), and burns like the others. HarvestCraft has no sunflower oil, so it's always this
 *       mod's.</li>
 * </ul>
 */
public final class Sunflowers {
    public static final DeferredBlock<SunflowerCropBlock> SUNFLOWER_CROP = ModRegistries.BLOCKS.register("sunflower_crop",
            () -> new SunflowerCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)));
    /** Striped seeds from a sunflower's head: planted to grow more, roasted to eat, pressed for oil. */
    public static final DeferredItem<ItemNameBlockItem> SUNFLOWER_SEEDS = ModRegistries.ITEMS.register("sunflower_seeds",
            () -> new ItemNameBlockItem(SUNFLOWER_CROP.get(), new Item.Properties()));
    /** Sunflower seeds roasted in their shells: a quick snack. */
    public static final DeferredItem<Item> ROASTED_SUNFLOWER_SEEDS = ModRegistries.ITEMS.register("roasted_sunflower_seeds",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.4F).fast().build())));
    /** Pressed from sunflower seeds and sunflowers. A cooking oil, and it burns in a furnace like a lamp's oil. */
    public static final DeferredItem<Item> SUNFLOWER_OIL = ModRegistries.ITEMS.register("sunflower_oil", () -> new Item(new Item.Properties()));

    /** The roasted seeds and the oil, at the end of the tab. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(ROASTED_SUNFLOWER_SEEDS, SUNFLOWER_OIL);
    /** The seeds, with the other crops. */
    public static final List<DeferredItem<? extends Item>> CROPS = List.of(SUNFLOWER_SEEDS);

    // --- Tags

    /** Sunflower seeds to every mod: HarvestCraft's recipes ask for this. This mod's join it. */
    public static final TagKey<Item> NUTS_SUNFLOWER_SEEDS = common("nuts/sunflowerseeds");
    /** Seeds that plant sunflowers. */
    public static final TagKey<Item> SEEDS_SUNFLOWER = common("seeds/sunflower");
    /** Every sunflower seed, this mod's and Food Core's: what plants the crop and presses into Sunflower Oil. */
    public static final TagKey<Item> SUNFLOWER_SEEDS_TAG = ItemTags.create(ReikosFarming.id("sunflower_seeds"));
    /** Roasted sunflower seeds, this mod's and Food Core's. */
    public static final TagKey<Item> ROASTED_SUNFLOWER_SEEDS_TAG = ItemTags.create(ReikosFarming.id("roasted_sunflower_seeds"));

    private Sunflowers() {
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(Sunflowers::onRightClickBlock);
    }

    /**
     * Sunflower seeds that aren't this mod's (Food Core's, which it makes from vanilla sunflowers) plant the sunflower crop
     * too, on the top of farmland, as this mod's do by themselves.
     */
    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (stack.getItem() instanceof BlockItem || !stack.is(SUNFLOWER_SEEDS_TAG) || event.getFace() != Direction.UP) {
            return;
        }
        Level level = event.getLevel();
        BlockPos soil = event.getPos();
        if (plant(level, soil, event.getEntity())) {
            if (!level.isClientSide()) {
                stack.consume(1, event.getEntity());
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
        }
    }

    /** Plants a sunflower on the farmland at {@code soil}, if there's room. Returns whether it could (on either side). */
    public static boolean plant(Level level, BlockPos soil, Player player) {
        BlockPos spot = soil.above();
        BlockState crop = SUNFLOWER_CROP.get().defaultBlockState();
        if (!(level.getBlockState(soil).getBlock() instanceof FarmBlock) || !level.isEmptyBlock(spot)
                || !crop.canSurvive(level, spot) || !player.mayUseItemAt(spot, Direction.UP, ItemStack.EMPTY)) {
            return false;
        }
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.setBlock(spot, crop, Block.UPDATE_ALL);
            serverLevel.gameEvent(GameEvent.BLOCK_PLACE, spot, GameEvent.Context.of(player, crop));
            serverLevel.playSound(null, spot, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return true;
    }
}
