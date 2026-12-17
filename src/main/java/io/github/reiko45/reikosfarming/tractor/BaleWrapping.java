package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import org.jetbrains.annotations.Nullable;

/**
 * Haylage, and the two tractor attachments that make it and clear it from the field: the {@link BaleWrapperEntity Bale Wrapper},
 * which wraps hay bales airtight in {@link BaleWrapItem Bale Wrap} and sets them down beside the tractor, where they ferment into
 * Haylage Bales, and the {@link BaleStackerEntity Bale Stacker}, which picks bales up off the field and sets them down again in
 * neat stacks.
 *
 * <p>A Haylage Bale is worth {@value HayBaling#HAYLAGE_FEED} Animal Feed wherever a hay bale is worth {@value
 * HayBaling#FEED_PER_BALE}: at a Feeding Trough, a Silo or a Horse Stall's manger.
 */
public final class BaleWrapping {
    /** Hay bales a Bale Wrapper takes and wraps: a hay bale. */
    public static final TagKey<Item> WRAPPABLE_BALES = ItemTags.create(ReikosFarming.id("wrappable_bales"));
    /** Hay bales set down in the world that Bale Wrap wraps where they stand, by hand. */
    public static final TagKey<Block> WRAPPABLE_BLOCKS = TagKey.create(Registries.BLOCK, ReikosFarming.id("wrappable_bales"));
    /** Rolls of Bale Wrap, in every colour. */
    public static final TagKey<Item> BALE_WRAPS = ItemTags.create(ReikosFarming.id("bale_wraps"));
    /** What a roll of Bale Wrap's film is waxed with: Beeswax, honeycomb or a slimeball. */
    public static final TagKey<Item> BALE_WRAP_WAXES = ItemTags.create(ReikosFarming.id("bale_wrap_waxes"));
    /** Haylage Bales: worth {@value HayBaling#HAYLAGE_FEED} feed, where a hay bale is worth {@value HayBaling#FEED_PER_BALE}. */
    public static final TagKey<Item> HAYLAGE_BALES = ItemTags.create(ReikosFarming.id("haylage_bales"));
    /** Bales a Bale Stacker picks up and stacks: hay and straw bales, wrapped bales and haylage. */
    public static final TagKey<Block> STACKER_BALES = TagKey.create(Registries.BLOCK, ReikosFarming.id("stacker_bales"));

    public static final DeferredBlock<FermentingBaleBlock> WRAPPED_BALE = ModRegistries.BLOCKS.register("wrapped_bale",
            () -> new FermentingBaleBlock(baleProperties()));
    public static final DeferredBlock<WrappedBaleBlock> HAYLAGE_BALE = ModRegistries.BLOCKS.register("haylage_bale",
            () -> new WrappedBaleBlock(baleProperties()));
    public static final DeferredItem<WrappedBaleItem> WRAPPED_BALE_ITEM = ModRegistries.ITEMS.register("wrapped_bale",
            () -> new WrappedBaleItem(WRAPPED_BALE.get(), new Item.Properties()));
    public static final DeferredItem<WrappedBaleItem> HAYLAGE_BALE_ITEM = ModRegistries.ITEMS.register("haylage_bale",
            () -> new WrappedBaleItem(HAYLAGE_BALE.get(), new Item.Properties()));

    /** A roll of Bale Wrap in each colour. */
    public static final Map<WrapColor, DeferredItem<BaleWrapItem>> WRAPS = wraps();

    public static final DeferredItem<AttachmentItem> BALE_WRAPPER = ModRegistries.ITEMS.register("bale_wrapper",
            () -> new AttachmentItem(new Item.Properties().stacksTo(1), BaleWrapping.BALE_WRAPPER_ENTITY));
    public static final DeferredItem<AttachmentItem> BALE_STACKER = ModRegistries.ITEMS.register("bale_stacker",
            () -> new AttachmentItem(new Item.Properties().stacksTo(1), BaleWrapping.BALE_STACKER_ENTITY));

    // Narrower than they're drawn, like the other attachments, so they don't get in the way of clicking the tractor.
    public static final DeferredHolder<EntityType<?>, EntityType<BaleWrapperEntity>> BALE_WRAPPER_ENTITY =
            ModRegistries.ENTITY_TYPES.register("bale_wrapper", () -> EntityType.Builder.<BaleWrapperEntity>of(BaleWrapperEntity::new,
                            MobCategory.MISC)
                    .sized(2.2F, 1.4F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("bale_wrapper"));
    public static final DeferredHolder<EntityType<?>, EntityType<BaleStackerEntity>> BALE_STACKER_ENTITY =
            ModRegistries.ENTITY_TYPES.register("bale_stacker", () -> EntityType.Builder.<BaleStackerEntity>of(BaleStackerEntity::new,
                            MobCategory.MISC)
                    .sized(1.8F, 1.2F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("bale_stacker"));

    /** The wrapper's bin: one row of slots for the hay bales and rolls of Bale Wrap it works through. */
    public static final DeferredHolder<MenuType<?>, MenuType<ChestMenu>> BALE_WRAPPER_MENU =
            ModRegistries.MENU_TYPES.register("bale_wrapper", () -> new MenuType<ChestMenu>((id, inventory) ->
                    new AttachmentMenu(menuType(), id, inventory, new SimpleContainer(BaleWrapperEntity.ROWS * 9), BaleWrapperEntity.ROWS,
                            BaleWrapperEntity::mayLoad),
                    FeatureFlags.DEFAULT_FLAGS));

    /** The Bale Wrapper, the Bale Stacker, the rolls of wrap and the bales, in the creative tab right after the Hay Baler. */
    public static final List<DeferredItem<? extends Item>> ITEMS = items();

    private BaleWrapping() {
    }

    private static MenuType<ChestMenu> menuType() {
        return BALE_WRAPPER_MENU.get();
    }

    private static BlockBehaviour.Properties baleProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(state -> switch (state.getValue(WrappedBaleBlock.WRAP)) {
                    case WHITE -> MapColor.SNOW;
                    case BLACK -> MapColor.COLOR_BLACK;
                    case GREEN -> MapColor.COLOR_GREEN;
                    case PINK -> MapColor.COLOR_PINK;
                })
                .instrument(NoteBlockInstrument.BANJO)
                .strength(0.5F)
                .sound(SoundType.GRASS)
                .ignitedByLava();
    }

    private static Map<WrapColor, DeferredItem<BaleWrapItem>> wraps() {
        Map<WrapColor, DeferredItem<BaleWrapItem>> wraps = new EnumMap<>(WrapColor.class);
        for (WrapColor color : WrapColor.values()) {
            wraps.put(color, ModRegistries.ITEMS.register(color.getSerializedName() + "_bale_wrap",
                    () -> new BaleWrapItem(new Item.Properties(), color)));
        }
        return Collections.unmodifiableMap(wraps);
    }

    private static List<DeferredItem<? extends Item>> items() {
        List<DeferredItem<? extends Item>> items = new ArrayList<>(List.of(BALE_WRAPPER, BALE_STACKER));
        items.addAll(WRAPS.values());
        items.add(WRAPPED_BALE_ITEM);
        items.add(HAYLAGE_BALE_ITEM);
        return List.copyOf(items);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
    }

    /**
     * Where a bale set down at {@code point} (its x and z) by a machine standing at height {@code y} lands: the open block there on
     * firm ground, or one down a slope, or one up (but never on top of another bale). Null if there's nowhere.
     */
    @Nullable
    public static BlockPos landing(Level level, Vec3 point, double y) {
        BlockPos at = BlockPos.containing(point.x, y + 0.5, point.z);
        for (int dy = 0; dy >= -1; dy--) {
            BlockPos pos = at.above(dy);
            if (isOpen(level, pos) && isFirm(level, pos.below())) {
                return pos;
            }
        }
        if (!level.getBlockState(at).is(STACKER_BALES) && isOpen(level, at.above()) && isFirm(level, at)) {
            return at.above();
        }
        return null;
    }

    /** Whether a bale could go at {@code pos}: there's nothing there but air, grass or the like, and no water. */
    public static boolean isOpen(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.canBeReplaced() && state.getFluidState().isEmpty();
    }

    /** Whether {@code pos} would hold a bale up: something solid, not grass or snow. */
    public static boolean isFirm(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.canBeReplaced() && !state.getCollisionShape(level, pos).isEmpty();
    }

    /** Whether {@code driver} may set a bale down at {@code pos}: no one's standing there, and nothing protects it. */
    public static boolean maySetDown(ServerLevel level, BlockPos pos, Player driver) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty() && AttachmentEntity.mayChange(level, pos, driver);
    }

    /** A hay bale freshly wrapped in film of {@code color}, ready to ferment. */
    public static BlockState wrapped(WrapColor color) {
        return WRAPPED_BALE.get().defaultBlockState().setValue(WrappedBaleBlock.WRAP, color);
    }

    /** The colour of film on {@code roll}, a roll of Bale Wrap. */
    public static WrapColor colorOf(ItemStack roll) {
        return roll.getItem() instanceof BaleWrapItem wrap ? wrap.color() : WrapColor.WHITE;
    }

    /**
     * {@code state}, a bale set down in the world, as an item that sets it down again just so: a wrapped bale keeps the colour of its
     * wrap and how far it's fermented.
     */
    public static ItemStack asItem(BlockState state) {
        ItemStack stack = new ItemStack(state.getBlock());
        if (state.hasProperty(WrappedBaleBlock.WRAP)) {
            BlockItemStateProperties properties = BlockItemStateProperties.EMPTY.with(WrappedBaleBlock.WRAP, state.getValue(WrappedBaleBlock.WRAP));
            if (state.hasProperty(FermentingBaleBlock.AGE)) {
                properties = properties.with(FermentingBaleBlock.AGE, state.getValue(FermentingBaleBlock.AGE));
            }
            stack.set(DataComponents.BLOCK_STATE, properties);
        }
        return stack;
    }
}
