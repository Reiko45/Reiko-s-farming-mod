package io.github.reiko45.reikosfarming.livestock;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.feature.AnimalFeeding;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tractor.HayBaling;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A Feeding Trough's feed and its timer. It takes Animal Feed, and hay bales from a Hay Baler as
 * {@value HayBaling#FEED_PER_BALE} feed each. Every {@link #INTERVAL} ticks it gives one Animal Feed to
 * one animal in its reach, picked like this:
 * <ol>
 *   <li>A grown animal that can breed, if it will have a partner: either another of its kind is
 *       already in love and waiting, or there is a second one ready to feed next time. This way
 *       feed is never spent on an animal that has nobody to breed with. Kinds that already number
 *       {@code troughAnimalLimit} or more around the trough are skipped.</li>
 *   <li>Otherwise a baby, which grows up faster.</li>
 *   <li>Otherwise a grown animal that needs to graze ({@link Grazing}): a sheared sheep, to grow its
 *       wool back, or a milked goat, to have milk again. It only grazes: it isn't bred.</li>
 * </ol>
 * Grown animals still waiting to breed again are left alone, to save feed: the trough breeds them
 * as soon as they are ready.
 *
 * <p>Once a minute each grown farm animal in its reach (in {@code reikosfarming:makes_manure}) may
 * leave a Manure behind it, for a Turning Bin, until {@value #MAX_MANURE_AROUND} lie about.
 */
public class FeedingTroughBlockEntity extends BlockEntity {
    /** How much feed fits: one stack. */
    public static final int CAPACITY = 64;
    /** Ticks between feedings (two seconds), well inside the 30 seconds an animal stays in love. */
    public static final int INTERVAL = 40;
    /** How far up and down it reaches, so a pen on a slope still counts. */
    public static final int HEIGHT = 2;
    /** Ticks between the animals' chances to leave Manure: a minute. */
    public static final int MANURE_INTERVAL = 1200;
    /** Animals leave no more Manure while this much lies in its reach. */
    public static final int MAX_MANURE_AROUND = 8;

    private int feed;
    private int cooldown = INTERVAL;
    private int manureClock;
    private final IItemHandler itemHandler = new TroughItemHandler();

    public FeedingTroughBlockEntity(BlockPos pos, BlockState state) {
        super(Livestock.FEEDING_TROUGH_BLOCK_ENTITY.get(), pos, state);
    }

    public int feed() {
        return feed;
    }

    public void setFeed(int amount) {
        feed = Math.max(0, Math.min(CAPACITY, amount));
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            int fill = FeedingTroughBlock.feedLevel(feed);
            if (state.hasProperty(FeedingTroughBlock.FEED) && state.getValue(FeedingTroughBlock.FEED) != fill) {
                level.setBlock(worldPosition, state.setValue(FeedingTroughBlock.FEED, fill), Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Puts up to {@code amount} feed in and returns how many fit. */
    public int insert(int amount, boolean simulate) {
        int moved = Math.max(0, Math.min(amount, CAPACITY - feed));
        if (moved > 0 && !simulate) {
            setFeed(feed + moved);
        }
        return moved;
    }

    /** Whether the trough takes {@code stack}: Animal Feed, or hay bales, each worth {@value HayBaling#FEED_PER_BALE} feed. */
    public static boolean accepts(ItemStack stack) {
        return stack.is(ModRegistries.ANIMAL_FEED.get()) || HayBaling.isHayBale(stack);
    }

    /**
     * Puts as much of {@code stack} in as fits: Animal Feed one for one, hay bales as {@value HayBaling#FEED_PER_BALE}
     * feed each (Haylage Bales as {@value HayBaling#HAYLAGE_FEED}), and only whole bales. Returns how many items went in.
     */
    public int insertItems(ItemStack stack, boolean simulate) {
        if (stack.is(ModRegistries.ANIMAL_FEED.get())) {
            return insert(stack.getCount(), simulate);
        }
        if (!HayBaling.isHayBale(stack)) {
            return 0;
        }
        int perBale = HayBaling.feedPerBale(stack);
        int bales = Math.min(stack.getCount(), (CAPACITY - feed) / perBale);
        if (bales > 0 && !simulate) {
            setFeed(feed + bales * perBale);
        }
        return Math.max(0, bales);
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** The space it feeds animals in. */
    public AABB reach() {
        int radius = Config.TROUGH_RADIUS.get();
        return new AABB(worldPosition).inflate(radius, HEIGHT, radius);
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, FeedingTroughBlockEntity trough) {
        if (++trough.manureClock >= MANURE_INTERVAL) {
            trough.manureClock = 0;
            trough.dropManure((ServerLevel) level, trough.reach(), Composting.manureChance());
        }
        if (--trough.cooldown > 0) {
            return;
        }
        trough.cooldown = INTERVAL;
        if (trough.feed > 0) {
            trough.feedOne((ServerLevel) level, trough.reach());
        }
    }

    /**
     * Gives one feed to the animal in {@code area} that needs it most (see the class notes).
     * Returns that animal, or null if no animal there needed feeding or the trough is empty.
     */
    @Nullable
    public Animal feedOne(ServerLevel level, AABB area) {
        if (feed <= 0) {
            return null;
        }
        // Animals riding in a livestock trailer parked by the pen aren't fed: they'd breed in the trailer.
        List<Animal> animals = level.getEntitiesOfClass(Animal.class, area,
                animal -> animal.isAlive() && !animal.isPassenger() && AnimalFeeding.eatsFeed(animal));
        Vec3 here = Vec3.atCenterOf(worldPosition);
        Animal choice = choose(animals, here, Config.TROUGH_ANIMAL_LIMIT.get());
        boolean fed = choice != null && AnimalFeeding.feed(choice, null);
        if (!fed) {
            // Nobody to breed or grow up: let a sheared sheep or a milked goat graze.
            choice = chooseGrazer(animals, here);
            fed = choice != null && AnimalFeeding.graze(choice);
        }
        if (!fed) {
            return null;
        }
        setFeed(feed - 1);
        return choice;
    }

    /** Picks which of {@code animals} to let graze, nearest to {@code trough} first, or null if none needs to. */
    @Nullable
    public static Animal chooseGrazer(List<Animal> animals, Vec3 trough) {
        return animals.stream()
                .filter(Grazing::needsGrazing)
                .min(Comparator.comparingDouble(animal -> animal.distanceToSqr(trough)))
                .orElse(null);
    }

    /** Picks which of {@code animals} to feed, nearest to {@code trough} first. */
    @Nullable
    public static Animal choose(List<Animal> animals, Vec3 trough, int limit) {
        List<Animal> nearestFirst = new ArrayList<>(animals);
        nearestFirst.sort(Comparator.comparingDouble(animal -> animal.distanceToSqr(trough)));
        Map<EntityType<?>, List<Animal>> byKind = new LinkedHashMap<>();
        for (Animal animal : nearestFirst) {
            byKind.computeIfAbsent(animal.getType(), type -> new ArrayList<>()).add(animal);
        }

        // Breeding first: a ready animal that will have a partner.
        for (List<Animal> kind : byKind.values()) {
            if (kind.size() >= limit) {
                continue;
            }
            List<Animal> ready = new ArrayList<>();
            int inLove = 0;
            for (Animal animal : kind) {
                if (animal.getAge() != 0) {
                    continue;
                }
                if (animal.isInLove()) {
                    inLove++;
                } else if (AnimalFeeding.isTameEnough(animal)) {
                    ready.add(animal);
                }
            }
            if (!ready.isEmpty() && (inLove % 2 == 1 || ready.size() >= 2)) {
                return ready.getFirst();
            }
        }

        // Then babies, to grow them up.
        for (Animal animal : nearestFirst) {
            if (animal.getAge() < 0) {
                return animal;
            }
        }
        return null;
    }

    // --- Manure

    /**
     * Gives each grown farm animal in {@code area} a {@code chance} to leave a Manure behind it, until
     * {@value #MAX_MANURE_AROUND} lie there. Returns how many it left.
     */
    public int dropManure(ServerLevel level, AABB area, double chance) {
        int lying = 0;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, area, item -> item.getItem().is(Composting.MANURE.get()))) {
            lying += item.getItem().getCount();
        }
        if (lying >= MAX_MANURE_AROUND || chance <= 0.0) {
            return 0;
        }
        List<Animal> animals = level.getEntitiesOfClass(Animal.class, area,
                animal -> animal.isAlive() && !animal.isBaby() && animal.getType().is(Composting.MAKES_MANURE));
        int dropped = 0;
        for (Animal animal : animals) {
            if (lying + dropped >= MAX_MANURE_AROUND) {
                break;
            }
            if (level.getRandom().nextDouble() >= chance) {
                continue;
            }
            Vec3 behind = animal.position().subtract(Vec3.directionFromRotation(0.0F, animal.yBodyRot).scale(animal.getBbWidth() * 0.6));
            ItemEntity manure = new ItemEntity(level, behind.x, animal.getY() + 0.2, behind.z, new ItemStack(Composting.MANURE.get()),
                    0.0, 0.05, 0.0);
            manure.setDefaultPickUpDelay();
            level.addFreshEntity(manure);
            level.playSound(null, animal.getX(), animal.getY(), animal.getZ(), SoundEvents.MUD_PLACE, SoundSource.NEUTRAL, 0.4F, 1.2F);
            dropped++;
        }
        return dropped;
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Feed", feed);
        tag.putInt("Cooldown", cooldown);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        feed = Math.max(0, Math.min(CAPACITY, tag.getInt("Feed")));
        cooldown = tag.contains("Cooldown") ? tag.getInt("Cooldown") : INTERVAL;
    }

    /**
     * Slot 0 holds the Animal Feed, and takes more feed in. Slot 1 takes hay bales in and always looks empty, so a hopper
     * can keep filling it whatever feed is already there. Hoppers can fill the trough but not empty it, so a hopper under
     * it doesn't steal the feed.
     */
    private final class TroughItemHandler implements IItemHandler {
        private static final int FEED_SLOT = 0;
        private static final int HAY_SLOT = 1;

        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == FEED_SLOT && feed > 0 ? new ItemStack(ModRegistries.ANIMAL_FEED.get(), feed) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!isItemValid(slot, stack)) {
                return stack;
            }
            int moved = insertItems(stack, simulate);
            return moved == 0 ? stack : stack.copyWithCount(stack.getCount() - moved);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == FEED_SLOT ? CAPACITY : 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == FEED_SLOT ? stack.is(ModRegistries.ANIMAL_FEED.get()) : HayBaling.isHayBale(stack);
        }
    }
}
