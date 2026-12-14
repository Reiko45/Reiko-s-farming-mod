package io.github.reiko45.reikosfarming.proofing;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Proofing and bread quality: the {@link ProofingBasketBlock Proofing Basket}, where dough and levain rise before they're baked
 * (better somewhere warm), and the bronze, silver and gold bread the Bakery Oven bakes from them (see {@link BreadQuality}).
 */
public final class Proofing {
    public static final DeferredBlock<ProofingBasketBlock> PROOFING_BASKET = ModRegistries.BLOCKS.register("proofing_basket",
            () -> new ProofingBasketBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BROWN)
                    .strength(0.5F)
                    .sound(SoundType.BAMBOO_WOOD)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> PROOFING_BASKET_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(PROOFING_BASKET);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ProofingBasketBlockEntity>> PROOFING_BASKET_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("proofing_basket",
                    () -> BlockEntityType.Builder.of(ProofingBasketBlockEntity::new, PROOFING_BASKET.get()).build(null));

    /** How well dough rose in a basket. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Proof>> PROOF =
            ModRegistries.DATA_COMPONENTS.registerComponentType("proof",
                    builder -> builder.persistent(Proof.CODEC).networkSynchronized(Proof.STREAM_CODEC));

    /** The basket, in the creative tab right after the Sourdough Starter. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(PROOFING_BASKET_ITEM);

    // --- Tags

    /**
     * What rises in a Proofing Basket, and makes a bake count for bread quality: dough ({@code c:dough}) and Levain. Other doughs
     * can join.
     */
    public static final TagKey<Item> PROOFABLE = ItemTags.create(ReikosFarming.id("proofable"));

    private Proofing() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Proofing::registerCapabilities);
    }

    /** Hoppers put dough in a basket from any side, and take it out once it's risen. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, PROOFING_BASKET_BLOCK_ENTITY.get(), (basket, side) -> basket.getItemHandler());
    }
}
