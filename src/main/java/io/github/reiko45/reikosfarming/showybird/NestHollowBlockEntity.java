package io.github.reiko45.reikosfarming.showybird;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What goes on inside a {@link NestHollowBlock Nest Hollow} when a hen hornbill has walled herself in: the hen herself, how much she's
 * been brought to eat, and since when. Once she has had enough meals ({@code hornbillBroodMeals}) and the egg has had its time
 * ({@code hornbillBroodTime}), she breaks the wall down and comes out with a chick, and out falls everything that has piled up in there.
 */
public class NestHollowBlockEntity extends BlockEntity {
    /** The hen shut in, or null. */
    @Nullable
    private CompoundTag hen;
    private int meals;
    private long sealedAt;
    /** When a hen may next go in. */
    private long restsUntil;
    private boolean fedByHand;

    public NestHollowBlockEntity(BlockPos pos, BlockState state) {
        super(ShowyBirds.NEST_HOLLOW_BLOCK_ENTITY.get(), pos, state);
    }

    public boolean isSealed() {
        return hen != null;
    }

    public int meals() {
        return meals;
    }

    public boolean wantsFood() {
        return isSealed() && meals < ShowyBirds.hornbillBroodMeals();
    }

    /** Whether a hen may go in now: it's empty, and it has been for a while since the last chick. */
    public boolean isReady(ServerLevel level) {
        return !isSealed() && level.getGameTime() >= restsUntil;
    }

    /** {@code mother} goes in, and walls up the hole behind her with mud. */
    public boolean seal(ServerLevel level, HornbillEntity mother) {
        CompoundTag tag = new CompoundTag();
        if (isSealed() || !mother.save(tag)) {
            return false;
        }
        mother.discard();
        hen = tag;
        meals = 0;
        fedByHand = false;
        sealedAt = level.getGameTime();
        level.setBlockAndUpdate(worldPosition, getBlockState().setValue(NestHollowBlock.SEALED, true));
        level.playSound(null, worldPosition, SoundEvents.MUD_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
        setChanged();
        return true;
    }

    /** Someone passes her a bite of {@code food} through the slit: her mate, or {@code player}. */
    public void feed(ServerLevel level, ItemStack food, @Nullable Player player) {
        if (!wantsFood()) {
            return;
        }
        meals++;
        fedByHand |= player != null;
        Vec3 hole = NestHollowBlock.hole(getBlockState(), worldPosition);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, food.copyWithCount(1)), hole.x, hole.y, hole.z, 6, 0.08, 0.08, 0.08, 0.03);
        level.playSound(null, worldPosition, SoundEvents.PARROT_EAT, SoundSource.NEUTRAL, 0.9F, 0.7F);
        setChanged();
    }

    public void tick(ServerLevel level, BlockState state) {
        if (isSealed() && !wantsFood() && level.getGameTime() % 20 == 0 && level.getGameTime() - sealedAt >= ShowyBirds.hornbillBroodTime() && level.isDay()) {
            hatch(level, state);
        }
    }

    /** Out she comes, with her chick; and the midden under the nest is full of what grew from the stones she spat out. */
    public void hatch(ServerLevel level, BlockState state) {
        HornbillEntity mother = letOut(level, state);
        if (mother == null) {
            return;
        }
        Vec3 hole = NestHollowBlock.hole(state, worldPosition);
        HornbillEntity mate = NestHollowBlock.residents(level, worldPosition).stream().filter(bird -> bird != mother && !bird.isBaby())
                .filter(HornbillEntity.class::isInstance).map(HornbillEntity.class::cast).findFirst().orElse(mother);
        if (mother.getBreedOffspring(level, mate) instanceof HornbillEntity chick) {
            chick.setBaby(true);
            chick.setTrusting(fedByHand || mother.isTrusting());
            chick.moveTo(hole.x, hole.y - 0.4, hole.z, mother.getYRot(), 0.0F);
            level.addFreshEntity(chick);
        }
        mother.setTrusting(mother.isTrusting() || fedByHand);
        restsUntil = level.getGameTime() + ShowyBirds.hornbillBroodTime();
        for (ItemStack stack : ShowyBirds.roll(level, ShowyBirds.HORNBILL_MIDDEN, hole, mother)) {
            Containers.dropItemStack(level, hole.x, hole.y - 0.3, hole.z, stack);
        }
        setChanged();
    }

    /** The hen comes out through the mud, chick or no chick. Returns her, or null if there wasn't one. */
    @Nullable
    public HornbillEntity letOut(ServerLevel level, BlockState state) {
        if (hen == null) {
            return null;
        }
        CompoundTag tag = hen;
        hen = null;
        setChanged();
        Vec3 hole = NestHollowBlock.hole(state, worldPosition);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_MUD.defaultBlockState()), hole.x, hole.y, hole.z, 24, 0.2, 0.2, 0.2, 0.05);
        level.playSound(null, worldPosition, SoundEvents.PACKED_MUD_BREAK, SoundSource.BLOCKS, 1.0F, 0.9F);
        if (level.getBlockState(worldPosition).is(ShowyBirds.NEST_HOLLOW.get())) {
            level.setBlockAndUpdate(worldPosition, state.setValue(NestHollowBlock.SEALED, false));
        }
        if (!(EntityType.create(tag, level).orElse(null) instanceof HornbillEntity mother)) {
            return null;
        }
        mother.moveTo(hole.x, hole.y - 0.4, hole.z, state.getValue(NestHollowBlock.FACING).toYRot(), 0.0F);
        mother.setDeltaMovement(Vec3.ZERO);
        return level.addFreshEntity(mother) ? mother : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (hen != null) {
            tag.put("Hen", hen);
        }
        tag.putInt("Meals", meals);
        tag.putLong("SealedAt", sealedAt);
        tag.putLong("RestsUntil", restsUntil);
        tag.putBoolean("FedByHand", fedByHand);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        hen = tag.contains("Hen", Tag.TAG_COMPOUND) ? tag.getCompound("Hen") : null;
        meals = tag.getInt("Meals");
        sealedAt = tag.getLong("SealedAt");
        restsUntil = tag.getLong("RestsUntil");
        fedByHand = tag.getBoolean("FedByHand");
    }
}
