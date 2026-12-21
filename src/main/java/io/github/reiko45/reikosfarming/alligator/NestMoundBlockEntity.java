package io.github.reiko45.reikosfarming.alligator;

import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What's in a Nest Mound: the eggs, how far along each is and which way its warmth has pushed it, and how much rotting plant matter
 * is left to keep it warm. See {@link NestMoundBlock} and {@link MoundWarmth}.
 *
 * <p>Every second the rot burns down and, if the mound is warm enough, the eggs develop; one that's had {@code nestMoundHatchTime}
 * ticks of warmth hatches on top of the mound. An egg kept hot for more than a third of that more than it was kept cool hatches a
 * male, the other way a female, and anything in between either.
 */
public class NestMoundBlockEntity extends BlockEntity {
    /** How many eggs fit in a mound. */
    public static final int MAX_EGGS = 8;
    /** How many fillings' worth of rotting plants a mound holds at most. */
    public static final int MAX_FILLINGS = 10;
    /** How many fillings' worth of rot a freshly made mound starts with: one heaped up from leaves and mud, or by an alligator. */
    public static final int FRESH_FILLINGS = 4;
    private static final int INTERVAL = 20;

    /** Ticks of rotting warmth left. */
    private int rot;
    private final List<Egg> eggs = new ArrayList<>();
    private int clock;

    /** An egg in the mound: how many ticks of warmth it's had, and how many more of them hot than cool. */
    private static final class Egg {
        int time;
        int heat;

        Egg(int time, int heat) {
            this.time = time;
            this.heat = heat;
        }
    }

    public NestMoundBlockEntity(BlockPos pos, BlockState state) {
        super(Alligators.NEST_MOUND_BLOCK_ENTITY.get(), pos, state);
    }

    // --- Reading it

    public int eggCount() {
        return eggs.size();
    }

    /** How many more eggs fit. */
    public int room() {
        return MAX_EGGS - eggs.size();
    }

    /** Ticks of rotting warmth left. */
    public int rot() {
        return rot;
    }

    /** The most rot it holds. */
    public static int maxRot() {
        return Alligators.fillTime() * MAX_FILLINGS;
    }

    /** How far along its furthest egg is, from 0 to 1, or 0 with none. */
    public float progress() {
        int most = 0;
        for (Egg egg : eggs) {
            most = Math.max(most, egg.time);
        }
        return Mth.clamp(most / (float) Math.max(1, Alligators.hatchTime()), 0.0F, 1.0F);
    }

    /** How warm it keeps its eggs right now: from its rotting plants, the sun on it and the climate (see {@link MoundWarmth}). */
    public MoundWarmth warmth() {
        if (level == null) {
            return MoundWarmth.COLD;
        }
        int score = rot > 0 ? 2 : 0;
        // In the sun: open to the sky, or under glass.
        if (level.canSeeSky(worldPosition.above())) {
            score++;
        }
        score += switch (Yaks.climate(level, worldPosition)) {
            case COLD -> -2;
            case HOT -> 1;
            case MILD -> level.getBiome(worldPosition).value().getBaseTemperature() >= 0.8F ? 1 : 0;
        };
        return MoundWarmth.of(score);
    }

    // --- Changing it

    /** Lays {@code count} eggs in it, as many as fit. Returns how many went in. */
    public int addEggs(int count) {
        int added = Math.max(0, Math.min(count, room()));
        for (int i = 0; i < added; i++) {
            eggs.add(new Egg(0, 0));
        }
        if (added > 0) {
            changed();
        }
        return added;
    }

    /** Takes out the egg least far along, or nothing if there are none. */
    public ItemStack takeEgg() {
        if (eggs.isEmpty()) {
            return ItemStack.EMPTY;
        }
        Egg youngest = eggs.getFirst();
        for (Egg egg : eggs) {
            if (egg.time < youngest.time) {
                youngest = egg;
            }
        }
        eggs.remove(youngest);
        changed();
        return new ItemStack(Alligators.ALLIGATOR_EGG.get());
    }

    /** Tops it up with rotting plants: one of {@code stack} (a hay bale is worth nine). Returns false if it's already full. */
    public boolean fill(ItemStack stack) {
        int max = maxRot();
        if (rot >= max) {
            return false;
        }
        int worth = stack.is(Items.HAY_BLOCK) || stack.is(io.github.reiko45.reikosfarming.tractor.HayBaling.HAY_BALES) ? 9 : 1;
        rot = Math.min(max, rot + Alligators.fillTime() * worth);
        changed();
        return true;
    }

    /** Sets how much rot it has left, in ticks: a fresh mound starts with {@value #FRESH_FILLINGS} fillings' worth. */
    public void setRot(int ticks) {
        rot = Math.max(0, Math.min(maxRot(), ticks));
        changed();
    }

    /** For game tests: sets how far along every egg in it is, and which way each has been pushed. */
    public void setEggs(int time, int heat) {
        for (Egg egg : eggs) {
            egg.time = time;
            egg.heat = heat;
        }
        setChanged();
    }

    // --- Working

    public static void serverTick(Level level, BlockPos pos, BlockState state, NestMoundBlockEntity mound) {
        if (++mound.clock % INTERVAL == 0) {
            mound.work(INTERVAL);
        }
    }

    /**
     * {@code ticks} more of the mound: the rot burns down, and if it's warm enough the eggs develop and those that are ready hatch.
     * Returns the hatchlings.
     */
    public List<AlligatorEntity> work(int ticks) {
        List<AlligatorEntity> hatched = new ArrayList<>();
        boolean wasFresh = rot > 0;
        MoundWarmth warmth = warmth();
        rot = Math.max(0, rot - ticks);
        if (warmth.develops() && !eggs.isEmpty()) {
            int hatchTime = Alligators.hatchTime();
            for (Iterator<Egg> it = eggs.iterator(); it.hasNext(); ) {
                Egg egg = it.next();
                egg.time += ticks;
                egg.heat += warmth.heat() * ticks;
                if (egg.time >= hatchTime) {
                    AlligatorEntity hatchling = hatch(egg);
                    if (hatchling != null) {
                        hatched.add(hatchling);
                    }
                    it.remove();
                }
            }
        }
        if (!hatched.isEmpty() || wasFresh != rot > 0) {
            changed();
        } else {
            setChanged();
        }
        return hatched;
    }

    /** Whether an egg that's had {@code time} ticks of warmth, {@code heat} more of them hot than cool, hatches a male. */
    public static boolean hatchesMale(int time, int heat, boolean coinFlip) {
        if (heat * 3 > time) {
            return true;
        }
        if (heat * 3 < -time) {
            return false;
        }
        return coinFlip;
    }

    private AlligatorEntity hatch(Egg egg) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        AlligatorEntity hatchling = Alligators.ENTITY.get().create(serverLevel);
        if (hatchling == null) {
            return null;
        }
        hatchling.setAge(AlligatorEntity.HATCHLING_AGE);
        hatchling.setMale(hatchesMale(egg.time, egg.heat, serverLevel.random.nextBoolean()));
        hatchling.setVariant(AlligatorEntity.Variant.wild(serverLevel.random));
        hatchling.moveTo(worldPosition.getX() + 0.5, worldPosition.getY() + 0.6, worldPosition.getZ() + 0.5,
                serverLevel.random.nextFloat() * 360.0F, 0.0F);
        serverLevel.addFreshEntity(hatchling);
        serverLevel.playSound(null, worldPosition, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 0.7F, 0.9F);
        serverLevel.playSound(null, worldPosition, Alligators.CHIRP.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
        serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, worldPosition.getX() + 0.5, worldPosition.getY() + 0.7,
                worldPosition.getZ() + 0.5, 4, 0.3, 0.1, 0.3, 0.0);
        return hatchling;
    }

    /** How the mound is getting on: its eggs, how warm it is and what that'll hatch, and how long its rot will last. */
    public Component describe() {
        MoundWarmth warmth = warmth();
        Component rotting = rot > 0
                ? Component.translatable("block.reikosfarming.nest_mound.rotting", Math.max(1, rot / 1200))
                : Component.translatable("block.reikosfarming.nest_mound.spent");
        if (eggs.isEmpty()) {
            return Component.translatable("block.reikosfarming.nest_mound.no_eggs", warmth.displayName(), rotting);
        }
        if (!warmth.develops()) {
            return Component.translatable("block.reikosfarming.nest_mound.too_cold", eggs.size(), rotting);
        }
        int percent = Math.min(99, Math.round(progress() * 100));
        return Component.translatable("block.reikosfarming.nest_mound.eggs", eggs.size(), warmth.displayName(),
                Component.translatable("block.reikosfarming.nest_mound.hatches." + warmth.getSerializedName()), percent, rotting);
    }

    /** Saves, and shows whether it's still fresh and has eggs in it in the block state. */
    private void changed() {
        setChanged();
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(NestMoundBlock.FRESH)) {
            return;
        }
        BlockState shown = state.setValue(NestMoundBlock.FRESH, rot > 0).setValue(NestMoundBlock.EGGS, !eggs.isEmpty());
        if (shown != state) {
            level.setBlock(worldPosition, shown, Block.UPDATE_ALL);
        }
        level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
    }

    /** The eggs still in it, as items: what it leaves when it's broken. */
    public List<ItemStack> eggItems() {
        List<ItemStack> items = new ArrayList<>();
        if (!eggs.isEmpty()) {
            items.add(new ItemStack(Alligators.ALLIGATOR_EGG.get(), eggs.size()));
        }
        return items;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Rot", rot);
        ListTag list = new ListTag();
        for (Egg egg : eggs) {
            CompoundTag entry = new CompoundTag();
            entry.putInt("Time", egg.time);
            entry.putInt("Heat", egg.heat);
            list.add(entry);
        }
        tag.put("Eggs", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        rot = tag.getInt("Rot");
        eggs.clear();
        ListTag list = tag.getList("Eggs", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size() && eggs.size() < MAX_EGGS; i++) {
            CompoundTag entry = list.getCompound(i);
            eggs.add(new Egg(entry.getInt("Time"), entry.getInt("Heat")));
        }
    }
}
