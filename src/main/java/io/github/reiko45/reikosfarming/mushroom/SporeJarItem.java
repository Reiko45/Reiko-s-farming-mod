package io.github.reiko45.reikosfarming.mushroom;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A jar for mushroom spores, to start new Mushroom Beds without picking any mushrooms.
 *
 * <p>Right-click a ripe mushroom or Black Truffle with it to shake {@value #SPORES_PER_FILL} beds'
 * worth of spores into the jar; the crop drops back a stage and ripens again. The jar holds one
 * kind at a time, up to {@value #CAPACITY}. Right-click a Mushroom Bed to sow the empty beds in the
 * 3x3 patch around it, one spore each. What's left shows as a bar in the spores' colour.
 */
public class SporeJarItem extends Item {
    public static final int SPORES_PER_FILL = 4;
    public static final int CAPACITY = 16;
    public static final int SOW_RADIUS = 1;

    public SporeJarItem(Properties properties) {
        super(properties);
    }

    @Nullable
    public static Spores getSpores(ItemStack stack) {
        Spores spores = stack.get(MushroomFarm.SPORES.get());
        return spores != null && spores.mushroom() != null ? spores : null;
    }

    /** Puts {@code count} spores of {@code crop} in the jar, or empties it when there are none. */
    public static void setSpores(ItemStack stack, @Nullable MushroomCropBlock crop, int count) {
        if (crop == null || count <= 0) {
            stack.remove(MushroomFarm.SPORES.get());
        } else {
            stack.set(MushroomFarm.SPORES.get(), new Spores(crop, Math.min(CAPACITY, count)));
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = context.getPlayer();
        ItemStack jar = context.getItemInHand();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (state.getBlock() instanceof MushroomCropBlock crop) {
            return collect(level, pos, state, crop, player, jar);
        }
        if (state.getBlock() instanceof MushroomBedBlock) {
            return sow(level, pos, player, jar).isEmpty() ? InteractionResult.FAIL : InteractionResult.sidedSuccess(level.isClientSide());
        }
        return InteractionResult.PASS;
    }

    /** Shakes spores off a ripe crop into the jar. The crop drops back one stage. */
    public static InteractionResult collect(Level level, BlockPos pos, BlockState state, MushroomCropBlock crop, Player player, ItemStack jar) {
        Spores spores = getSpores(jar);
        Component problem = null;
        if (!crop.isMaxAge(state)) {
            problem = Component.translatable("item.reikosfarming.spore_jar.not_ripe");
        } else if (spores != null && spores.crop() != crop) {
            problem = Component.translatable("item.reikosfarming.spore_jar.other_kind", spores.mushroom().spawn().asItem().getDescription());
        } else if (spores != null && spores.count() >= CAPACITY) {
            problem = Component.translatable("item.reikosfarming.spore_jar.full");
        } else if (!level.mayInteract(player, pos) || !player.mayBuild()) {
            return InteractionResult.FAIL;
        }
        if (problem != null) {
            if (!level.isClientSide()) {
                player.displayClientMessage(problem, true);
            }
            return InteractionResult.FAIL;
        }
        if (level instanceof ServerLevel serverLevel) {
            int count = (spores == null ? 0 : spores.count()) + SPORES_PER_FILL;
            setSpores(jar, crop, count);
            serverLevel.setBlock(pos, crop.getStateForAge(crop.getMaxAge() - 1), Block.UPDATE_CLIENTS);
            serverLevel.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            serverLevel.playSound(null, pos, SoundEvents.BOTTLE_FILL_DRAGONBREATH, SoundSource.PLAYERS, 0.8F, 1.2F);
            serverLevel.sendParticles(ParticleTypes.MYCELIUM, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 20, 0.3, 0.25, 0.3, 0.0);
            player.awardStat(Stats.ITEM_USED.get(jar.getItem()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * Sows the empty Mushroom Beds in the 3x3 patch around {@code bed}, the clicked one first, one
     * spore each, until the jar runs out. Returns where young crops sprouted (on the client, where
     * they would).
     */
    public static List<BlockPos> sow(Level level, BlockPos bed, Player player, ItemStack jar) {
        Spores spores = getSpores(jar);
        if (spores == null) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("item.reikosfarming.spore_jar.empty"), true);
            }
            return List.of();
        }
        MushroomCropBlock crop = spores.mushroom();
        List<BlockPos> beds = new ArrayList<>();
        beds.add(bed);
        for (BlockPos other : BlockPos.betweenClosed(bed.offset(-SOW_RADIUS, 0, -SOW_RADIUS), bed.offset(SOW_RADIUS, 0, SOW_RADIUS))) {
            if (!other.equals(bed)) {
                beds.add(other.immutable());
            }
        }
        int left = spores.count();
        List<BlockPos> sown = new ArrayList<>();
        for (BlockPos other : beds) {
            BlockPos spot = other.above();
            if (left > 0 && level.getBlockState(other).getBlock() instanceof MushroomBedBlock && level.isEmptyBlock(spot)
                    && player.mayUseItemAt(spot, Direction.UP, jar) && level.mayInteract(player, spot)) {
                sown.add(spot);
                left--;
            }
        }
        if (sown.isEmpty()) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("item.reikosfarming.spore_jar.no_room"), true);
            }
            return sown;
        }
        if (level instanceof ServerLevel serverLevel) {
            BlockState sprout = crop.getStateForAge(0);
            for (BlockPos spot : sown) {
                serverLevel.setBlock(spot, sprout, Block.UPDATE_ALL);
                serverLevel.gameEvent(GameEvent.BLOCK_PLACE, spot, GameEvent.Context.of(player, sprout));
                serverLevel.sendParticles(ParticleTypes.MYCELIUM, spot.getX() + 0.5, spot.getY() + 0.2, spot.getZ() + 0.5, 6, 0.25, 0.1, 0.25, 0.0);
            }
            serverLevel.playSound(null, bed, SoundEvents.FUNGUS_PLACE, SoundSource.PLAYERS, 1.0F, 1.0F);
            player.awardStat(Stats.ITEM_USED.get(jar.getItem()));
            if (!player.hasInfiniteMaterials()) {
                setSpores(jar, crop, left);
            }
        }
        return sown;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getSpores(stack) != null;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        Spores spores = getSpores(stack);
        return spores == null ? 0 : Math.round(13.0F * spores.count() / CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        Spores spores = getSpores(stack);
        if (spores == null || spores.crop() == MushroomFarm.BROWN_MUSHROOM_CROP.get()) {
            return 0xB08A64;
        }
        return spores.crop() == MushroomFarm.RED_MUSHROOM_CROP.get() ? 0xD9483B : 0x8A7FA0;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Spores spores = getSpores(stack);
        if (spores != null) {
            tooltip.add(Component.translatable("item.reikosfarming.spore_jar.spores", spores.mushroom().spawn().asItem().getDescription(),
                    spores.count(), CAPACITY).withStyle(ChatFormatting.DARK_AQUA));
        } else {
            tooltip.add(Component.translatable("item.reikosfarming.spore_jar.no_spores").withStyle(ChatFormatting.DARK_AQUA));
        }
        tooltip.add(Component.translatable("item.reikosfarming.spore_jar.hint").withStyle(ChatFormatting.GRAY));
    }
}
