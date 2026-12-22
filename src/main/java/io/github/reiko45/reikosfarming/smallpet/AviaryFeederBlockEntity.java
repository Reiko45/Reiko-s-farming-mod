package io.github.reiko45.reikosfarming.smallpet;

import io.github.reiko45.reikosfarming.shorebird.ShoreBird;
import io.github.reiko45.reikosfarming.woodland.Birdsong;
import io.github.reiko45.reikosfarming.woodland.CuckooEntity;
import io.github.reiko45.reikosfarming.woodland.Woodlands;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.IItemHandler;

/** What an {@link AviaryFeederBlock Aviary Feeder} has in it, and what it does for the birds in its aviary. */
public class AviaryFeederBlockEntity extends BlockEntity {
    /** How many seeds go in. */
    public static final int SEEDS = 64;
    /** How much room each bird wants before there are any more, in blocks. */
    public static final int ROOM_EACH = 12;
    /** Seeds a pair wants before it nests. */
    public static final int NEST_SEEDS = 4;
    /** How often it sees to nests and feathers, in ticks. */
    public static final int CARE_INTERVAL = 1200;
    /** How many kinds of bird make a chorus. */
    public static final int CHORUS_KINDS = 3;
    /** How far off the dawn chorus does you good, in blocks. */
    public static final double CHORUS_RANGE = 24.0;
    /** How long after sunrise it may still start, in ticks. */
    private static final long CHORUS_TIME = 2000L;

    private ItemStack seeds = ItemStack.EMPTY;
    private int birds;
    private int kinds;
    /** The day it last sang the sun up on. */
    private long sang = -1L;
    @Nullable
    private Aviaries.Look look;
    private final IItemHandler handler = new SeedHandler();

    public AviaryFeederBlockEntity(BlockPos pos, BlockState state) {
        super(SmallPets.AVIARY_FEEDER_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler handler() {
        return handler;
    }

    /** The seeds in it. Don't change the stack. */
    public ItemStack seeds() {
        return seeds;
    }

    public int birdCount() {
        return birds;
    }

    public int kindCount() {
        return kinds;
    }

    /** The aviary it's in, or null if there's a hole in it, or it's no bigger than a cage. */
    @Nullable
    public Aviaries.Enclosure aviary() {
        return look == null ? null : look.room();
    }

    /** Where birds would get out, or null if they don't, or that's anybody's guess. */
    @Nullable
    public BlockPos hole() {
        return look == null ? null : look.hole();
    }

    /** Puts as many of {@code stack} in as fit. Doesn't change {@code stack}: returns how many went in. */
    public int addSeeds(ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !stack.is(SmallPets.BIRDSEED) || !seeds.isEmpty() && !ItemStack.isSameItemSameComponents(seeds, stack)) {
            return 0;
        }
        int taken = Math.min(stack.getCount(), Math.min(SEEDS, stack.getMaxStackSize()) - seeds.getCount());
        if (taken > 0 && !simulate) {
            setSeeds(stack.copyWithCount(seeds.getCount() + taken));
        }
        return Math.max(0, taken);
    }

    private void setSeeds(ItemStack stack) {
        seeds = stack;
        setChanged();
        if (level != null && getBlockState().getBlock() instanceof AviaryFeederBlock) {
            int shown = seeds.isEmpty() ? 0 : seeds.getCount() > SEEDS / 2 ? 2 : 1;
            if (getBlockState().getValue(AviaryFeederBlock.SEED) != shown) {
                level.setBlock(worldPosition, getBlockState().setValue(AviaryFeederBlock.SEED, shown), Block.UPDATE_ALL);
            }
        }
    }

    private void eat(int many) {
        setSeeds(seeds.getCount() <= many ? ItemStack.EMPTY : seeds.copyWithCount(seeds.getCount() - many));
    }

    // --- Each tick

    public static void serverTick(Level level, BlockPos pos, BlockState state, AviaryFeederBlockEntity feeder) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        long now = Math.floorMod(level.getGameTime() + pos.asLong(), CARE_INTERVAL);
        if (feeder.look == null || now % Aviaries.LOOK_INTERVAL == 0) {
            feeder.lookRound(server);
        }
        if (now == 0) {
            feeder.care(server);
        }
    }

    /** Looks for holes, counts its birds, feeds the hungry ones, and in the morning has them sing. */
    public void lookRound(ServerLevel level) {
        look = Aviaries.look(level, worldPosition, SmallPets.aviaryMaxSize());
        if (look.room() != null && look.room().size() < Aviaries.SMALLEST) {
            look = new Aviaries.Look(null, null);
        }
        Aviaries.put(level, worldPosition, look.room());
        List<Mob> there = residents(level);
        Set<EntityType<?>> found = new HashSet<>();
        for (Mob bird : there) {
            found.add(bird.getType());
            if (bird instanceof ShoreBird hungry && hungry.isHungry() && !seeds.isEmpty()) {
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, seeds.copyWithCount(1)), bird.getX(), bird.getEyeY(), bird.getZ(), 4, 0.1, 0.05, 0.1, 0.03);
                eat(1);
                hungry.fed();
                hungry.playSound(SoundEvents.PARROT_EAT, 0.5F, 1.2F);
            }
        }
        kinds = found.size();
        if (birds != there.size()) {
            birds = there.size();
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
        long day = level.getDayTime() / Level.TICKS_PER_DAY;
        if (kinds >= CHORUS_KINDS && sang != day && level.getDayTime() % Level.TICKS_PER_DAY < CHORUS_TIME) {
            sang = day;
            setChanged();
            chorus(level, there);
        }
    }

    /** The birds in it. */
    public List<Mob> residents(ServerLevel level) {
        Aviaries.Enclosure room = aviary();
        return room == null ? List.of()
                : level.getEntitiesOfClass(Mob.class, room.bounds(), bird -> bird.isAlive() && bird.getType().is(SmallPets.AVIARY_BIRDS) && Aviaries.around(bird) == room);
    }

    /** They sing the sun up. Everybody near by gets on with their work the better for it. */
    public void chorus(ServerLevel level, List<Mob> singers) {
        Birdsong.heardAt(level, worldPosition);
        for (Mob bird : singers) {
            bird.playAmbientSound();
            level.sendParticles(ParticleTypes.NOTE, bird.getX(), bird.getEyeY() + 0.3, bird.getZ(), 0, level.random.nextDouble(), 0.0, 0.0, 1.0);
        }
        int time = SmallPets.aviaryChorusTime();
        if (time > 0) {
            for (Player player : level.getEntitiesOfClass(Player.class, new AABB(worldPosition).inflate(CHORUS_RANGE), player -> !player.isSpectator())) {
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, time, 0, true, true));
                player.displayClientMessage(Component.translatable("block.reikosfarming.aviary_feeder.chorus"), true);
            }
        }
    }

    /** Once a minute: a feather on the floor, and maybe a pair of birds that likes the place. */
    public void care(ServerLevel level) {
        List<Mob> there = residents(level);
        if (there.isEmpty()) {
            return;
        }
        Mob bird = there.get(level.random.nextInt(there.size()));
        if (!bird.isBaby() && level.random.nextDouble() < SmallPets.aviaryFeatherChance()) {
            Item feather = bird instanceof CuckooEntity ? Woodlands.CUCKOO_FEATHER.get() : Items.FEATHER;
            bird.spawnAtLocation(feather);
        }
        if (seeds.getCount() >= NEST_SEEDS && hasRoom() && level.random.nextDouble() < SmallPets.aviaryBreedChance()) {
            pair(level, there);
        }
    }

    /** Whether there'd be room for another. */
    public boolean hasRoom() {
        Aviaries.Enclosure room = aviary();
        return room != null && birds < room.size() / ROOM_EACH;
    }

    /** Two of {@code there} have a chick, if there are two that would. Returns whether they do. */
    public boolean pair(ServerLevel level, List<Mob> there) {
        for (Mob one : there) {
            if (!(one instanceof Animal mother) || !isWilling(mother)) {
                continue;
            }
            for (Mob other : there) {
                if (other != one && other instanceof Animal father && other.getType() == one.getType() && isWilling(father)) {
                    eat(NEST_SEEDS);
                    mother.spawnChildFromBreeding(level, father);
                    level.sendParticles(ParticleTypes.HEART, mother.getX(), mother.getY() + 0.6, mother.getZ(), 5, 0.3, 0.2, 0.3, 0.0);
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isWilling(Animal bird) {
        return bird.getType().is(SmallPets.NESTS_IN_AVIARIES) && !bird.isBaby() && bird.getAge() == 0;
    }

    // --- Asking after it

    /** How it's doing; and {@code asker} sees where the hole is. */
    public Component status(Player asker) {
        String key = "block.reikosfarming.aviary_feeder.";
        if (!(level instanceof ServerLevel server)) {
            return Component.empty();
        }
        lookRound(server);
        Aviaries.Enclosure room = aviary();
        if (room != null) {
            return Component.translatable(key + (birds == 0 ? "ready" : kinds >= CHORUS_KINDS ? "choir" : "birds"), birds, room.size() / ROOM_EACH, kinds, seeds.getCount());
        }
        BlockPos hole = hole();
        if (hole == null) {
            Aviaries.Look again = Aviaries.look(server, worldPosition, SmallPets.aviaryMaxSize());
            return Component.translatable(key + (again.room() != null ? "small" : "open"));
        }
        if (asker instanceof ServerPlayer player) {
            server.sendParticles(player, ParticleTypes.END_ROD, true, hole.getX() + 0.5, hole.getY() + 0.5, hole.getZ() + 0.5, 25, 0.25, 0.25, 0.25, 0.02);
        }
        return Component.translatable(key + "hole", hole.getX(), hole.getY(), hole.getZ());
    }

    // --- Coming and going

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null) {
            Aviaries.put(level, worldPosition, null);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!seeds.isEmpty()) {
            tag.put("Seeds", seeds.save(registries));
        }
        tag.putLong("Sang", sang);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        seeds = tag.contains("Seeds") ? ItemStack.parseOptional(registries, tag.getCompound("Seeds")) : ItemStack.EMPTY;
        sang = tag.contains("Sang") ? tag.getLong("Sang") : -1L;
    }

    /** Hoppers fill it. */
    private final class SeedHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return seeds;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            int taken = addSeeds(stack, simulate);
            return taken == 0 ? stack : stack.copyWithCount(stack.getCount() - taken);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return SEEDS;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(SmallPets.BIRDSEED);
        }
    }
}
