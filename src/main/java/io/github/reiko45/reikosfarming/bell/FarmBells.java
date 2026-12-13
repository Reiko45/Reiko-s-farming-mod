package io.github.reiko45.reikosfarming.bell;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.dog.FarmDogEntity;
import io.github.reiko45.reikosfarming.golem.FarmGolemEntity;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Farm Bell: an iron bell hung in a wooden frame. Ringing it sends every Farm Golem and tame Farm Dog within
 * {@code farmBellRadius} blocks out to work, or calls them home ({@link BellCall}).
 *
 * <p>Rung by hand it calls them home if any of them is working, and otherwise sends them all to work, so one ring
 * calls everyone in and the next sends them out again. Rung by redstone it sends them to work when the power comes on
 * and calls them home when it goes off, so a daylight sensor works them by day and brings them home at night.
 */
public final class FarmBells {
    public static final DeferredBlock<FarmBellBlock> FARM_BELL = ModRegistries.BLOCKS.register("farm_bell",
            () -> new FarmBellBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BELL)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> FARM_BELL_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FARM_BELL);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FarmBellBlockEntity>> FARM_BELL_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("farm_bell",
                    () -> BlockEntityType.Builder.of(FarmBellBlockEntity::new, FARM_BELL.get()).build(null));

    private FarmBells() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void bootstrap() {
    }

    /** How far the bell is heard, to each side and up and down. */
    public static int radius() {
        return Config.SPEC.isLoaded() ? Config.FARM_BELL_RADIUS.get() : Config.FARM_BELL_RADIUS.getDefault();
    }

    /** Where a bell at {@code pos} is heard. */
    public static AABB earshot(BlockPos pos) {
        return new AABB(pos).inflate(radius());
    }

    /** Who heard a bell, and what it called them to do. */
    public record Ringing(BellCall call, int golems, int dogs) {
        public boolean heard() {
            return golems + dogs > 0;
        }

        /** What the player who rang it reads. */
        public Component message() {
            if (!heard()) {
                return Component.translatable("bell.reikosfarming.nobody", radius());
            }
            Component golemCount = Component.translatable(golems == 1 ? "bell.reikosfarming.golem" : "bell.reikosfarming.golems", golems);
            Component dogCount = Component.translatable(dogs == 1 ? "bell.reikosfarming.dog" : "bell.reikosfarming.dogs", dogs);
            Component who = golems == 0 ? dogCount : dogs == 0 ? golemCount
                    : Component.translatable("bell.reikosfarming.and", golemCount, dogCount);
            return Component.translatable("bell.reikosfarming." + call.getSerializedName(), who);
        }
    }

    /** Farm Golems within {@code area} that hear a bell: all but those on a lead. */
    public static List<FarmGolemEntity> golems(ServerLevel level, AABB area) {
        return level.getEntitiesOfClass(FarmGolemEntity.class, area, golem -> golem.isAlive() && !golem.isLeashed());
    }

    /** Farm Dogs within {@code area} that hear a bell: tame ones not on a lead. */
    public static List<FarmDogEntity> dogs(ServerLevel level, AABB area) {
        return level.getEntitiesOfClass(FarmDogEntity.class, area, dog -> dog.isAlive() && dog.isTame() && !dog.isLeashed());
    }

    /** What a hand on the bell calls: home if any helper in {@code area} is out working, otherwise to work. */
    public static BellCall nextCall(ServerLevel level, AABB area) {
        boolean anyWorking = golems(level, area).stream().anyMatch(golem -> !golem.isResting())
                || dogs(level, area).stream().anyMatch(dog -> dog.getMode() == FarmDogEntity.Mode.WORK);
        return anyWorking ? BellCall.HOME : BellCall.WORK;
    }

    /**
     * Rings the bell at {@code pos}: every Farm Golem and tame Farm Dog in {@code area} goes to work or home, as
     * {@code call} says; with no call given, it calls what {@link #nextCall} picks.
     */
    public static Ringing ring(ServerLevel level, BlockPos pos, @Nullable BellCall call, AABB area) {
        BellCall rung = call != null ? call : nextCall(level, area);
        List<FarmGolemEntity> golems = golems(level, area);
        List<FarmDogEntity> dogs = dogs(level, area);
        for (FarmGolemEntity golem : golems) {
            if (rung == BellCall.WORK) {
                golem.callToWork();
            } else {
                golem.callHome();
            }
        }
        for (FarmDogEntity dog : dogs) {
            if (rung == BellCall.WORK) {
                dog.callToWork();
            } else {
                dog.callHome();
            }
        }
        // A higher, brighter ring sends them out; a lower one calls them in.
        level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.5F, rung == BellCall.WORK ? 1.3F : 0.9F);
        level.blockEvent(pos, level.getBlockState(pos).getBlock(), FarmBellBlockEntity.RING_EVENT, rung.ordinal());
        level.gameEvent(null, GameEvent.BLOCK_CHANGE, pos);
        return new Ringing(rung, golems.size(), dogs.size());
    }
}
