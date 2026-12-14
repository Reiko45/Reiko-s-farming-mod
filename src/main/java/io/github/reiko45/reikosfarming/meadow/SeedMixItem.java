package io.github.reiko45.reikosfarming.meadow;

import io.github.reiko45.reikosfarming.Config;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A Wildflower Seed Mix: a handful of flower seed scattered on grass. It sows sprouts on bare grass all round where it lands
 * (a 5 by 5 patch, {@code seedMixRadius} 2, each spot with {@code seedMixChance}), which bloom a few minutes later. The
 * Meadow Seed Mix sows every kind of meadow flower; each wildflower's own mix sows only that flower, for a meadow that
 * gives its honey. A dispenser scatters it on the grass in front of it.
 */
public class SeedMixItem extends Item {
    /** The flower this mix sows, or null for the Meadow Seed Mix, which sows any of them. */
    @Nullable
    private final WildflowerKind kind;

    public SeedMixItem(@Nullable WildflowerKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Nullable
    public WildflowerKind kind() {
        return kind;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos center = soilAt(level, context.getClickedPos());
        if (center == null) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            int sown = scatter(serverLevel, center, kind, serverLevel.getRandom());
            Player player = context.getPlayer();
            if (sown == 0) {
                if (player != null) {
                    player.displayClientMessage(Component.translatable("item.reikosfarming.seed_mix.no_room"), true);
                }
                return InteractionResult.FAIL;
            }
            context.getItemInHand().consume(1, player);
            level.gameEvent(player, GameEvent.ITEM_INTERACT_FINISH, center);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * The grass a mix thrown at {@code pos} lands on: {@code pos} itself if it's soil a sprout grows on, or the soil under it
     * if {@code pos} is a tuft of grass or a sprout. Null if neither.
     */
    @Nullable
    public static BlockPos soilAt(Level level, BlockPos pos) {
        if (level.getBlockState(pos).is(Meadows.WILDFLOWER_SOIL)) {
            return pos;
        }
        BlockState state = level.getBlockState(pos);
        if ((state.isAir() || isClearable(state) || state.is(Meadows.WILDFLOWER_SPROUT.get()))
                && level.getBlockState(pos.below()).is(Meadows.WILDFLOWER_SOIL)) {
            return pos.below();
        }
        return null;
    }

    /**
     * Scatters a mix on the grass around {@code center}: a sprout on each bare spot of soil (with air or a tuft of grass
     * above) within {@code seedMixRadius}, each with {@code seedMixChance}. {@code kind} null sows any meadow flower.
     * Returns how many sprouts came up.
     */
    public static int scatter(ServerLevel level, BlockPos center, @Nullable WildflowerKind kind, RandomSource random) {
        int radius = Config.SEED_MIX_RADIUS.get();
        double chance = Config.SEED_MIX_CHANCE.get();
        int sown = 0;
        for (BlockPos soil : BlockPos.betweenClosed(center.offset(-radius, -1, -radius), center.offset(radius, 1, radius))) {
            BlockPos spot = soil.above();
            BlockState above = level.getBlockState(spot);
            if (!level.getBlockState(soil).is(Meadows.WILDFLOWER_SOIL) || !above.isAir() && !isClearable(above)) {
                continue;
            }
            if (random.nextDouble() >= chance) {
                continue;
            }
            Bloom bloom = kind != null ? Bloom.of(kind) : Bloom.values()[random.nextInt(Bloom.values().length)];
            BlockState sprout = Meadows.WILDFLOWER_SPROUT.get().defaultBlockState().setValue(WildflowerSproutBlock.BLOOM, bloom);
            if (!sprout.canSurvive(level, spot)) {
                continue;
            }
            level.setBlock(spot, sprout, Block.UPDATE_ALL);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, spot.getX() + 0.5, spot.getY() + 0.3, spot.getZ() + 0.5, 2, 0.25, 0.1, 0.25, 0.0);
            sown++;
        }
        if (sown > 0) {
            level.playSound(null, center.above(), SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 0.9F + random.nextFloat() * 0.2F);
        }
        return sown;
    }

    /** A tuft of grass or fern that a sprout can take the place of. */
    private static boolean isClearable(BlockState state) {
        return state.is(Blocks.SHORT_GRASS) || state.is(Blocks.FERN);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(kind == null ? "item.reikosfarming.meadow_seed_mix.hint" : "item.reikosfarming.seed_mix.hint",
                kind == null ? "" : Meadows.flower(kind).getName()).withStyle(ChatFormatting.GRAY));
    }
}
