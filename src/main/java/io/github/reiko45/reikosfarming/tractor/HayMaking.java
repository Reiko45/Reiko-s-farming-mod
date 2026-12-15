package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Haymaking with the Farm Tractor: the {@link MowerEntity Mower} cuts grass into {@link HayRowBlock rows of hay}, the
 * {@link TedderEntity Tedder} turns them so they dry faster or rakes them into windrows, and the {@link BalerEntity Hay Baler}
 * picks them up once they're dry.
 */
public final class HayMaking {
    /** What the Mower cuts and lays in rows: grass and ferns (what the Hay Baler cuts). Tall ones make a row twice as thick. */
    public static final TagKey<Block> MOWER_CUTS = TagKey.create(Registries.BLOCK, ReikosFarming.id("mower_cuts"));

    /** A row of mown grass drying into hay. It has no item: the Mower lays it, and breaking it drops nothing. */
    public static final DeferredBlock<HayRowBlock> HAY_ROW = ModRegistries.BLOCKS.register("hay_row",
            () -> new HayRowBlock(BlockBehaviour.Properties.of()
                    .mapColor(HayRowBlock::mapColor)
                    .replaceable()
                    .noCollission()
                    .noOcclusion()
                    .instabreak()
                    .sound(SoundType.GRASS)
                    .ignitedByLava()
                    .pushReaction(PushReaction.DESTROY)));

    public static final DeferredItem<WideAttachmentItem> MOWER = ModRegistries.ITEMS.register("mower",
            () -> new WideAttachmentItem(new Item.Properties().stacksTo(1), HayMaking.MOWER_ENTITY,
                    (int) Math.round(MowerEntity.WINGED_MOW_HALF_WIDTH * 2.0) + 1));
    public static final DeferredItem<WideAttachmentItem> TEDDER = ModRegistries.ITEMS.register("tedder",
            () -> new WideAttachmentItem(new Item.Properties().stacksTo(1), HayMaking.TEDDER_ENTITY,
                    (int) Math.round(TedderEntity.WINGED_TED_HALF_WIDTH * 2.0) + 1));

    /** The Mower and the Tedder, in the creative tab just before the Hay Baler, in the order they're used. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(MOWER, TEDDER);

    // Narrower than they're drawn, like the other attachments, so they don't get in the way of clicking the tractor.
    public static final DeferredHolder<EntityType<?>, EntityType<MowerEntity>> MOWER_ENTITY = ModRegistries.ENTITY_TYPES.register("mower",
            () -> EntityType.Builder.<MowerEntity>of(MowerEntity::new, MobCategory.MISC)
                    .sized(1.6F, 0.8F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("mower"));
    public static final DeferredHolder<EntityType<?>, EntityType<TedderEntity>> TEDDER_ENTITY = ModRegistries.ENTITY_TYPES.register("tedder",
            () -> EntityType.Builder.<TedderEntity>of(TedderEntity::new, MobCategory.MISC)
                    .sized(1.6F, 1.0F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("tedder"));

    private HayMaking() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
    }
}
