package io.github.reiko45.reikosfarming.stable;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tractor.HayBaling;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A Horse Stall: home to one horse, with a manger that feeds it and a hook for a brush that grooms it. See
 * {@link Stables}.
 *
 * <p>Every {@value Stables#SCAN_INTERVAL} ticks it looks in on its horse. With none, the nearest tamed, grown horse
 * within {@code stallRadius} blocks that has no stall of its own moves in. While its horse is in the stall, the manger
 * feeds it a meal whenever it isn't well fed (or, with animal care off, whenever it's hurt), and a hung-up brush grooms
 * it once a day, wearing down a little each time. The manger holds {@value #CAPACITY} meals: a hay bale is nine, Animal
 * Feed or wheat one each. Hoppers and pipes can fill it.
 */
public class HorseStallBlockEntity extends BlockEntity {
    /** How many meals the manger holds. */
    public static final int CAPACITY = 64;
    /** How far up and down a stall looks for horses. */
    public static final int HEIGHT = 2;
    /** How soon after being brushed a stall's brush grooms its horse again: a little under a day, so it never lapses. */
    public static final long GROOM_AGAIN = AnimalCare.DAY - 1200L;
    /** How much a meal from the manger heals a hurt horse, besides filling it up. */
    public static final float MEAL_HEALING = 2.0F;

    private int meals;
    private ItemStack brush = ItemStack.EMPTY;
    /** The horse that lives here, and its name, to show on the stall's name plate. */
    @Nullable
    private UUID horseId;
    private String horseName = "";
    private final IItemHandler itemHandler = new MangerHandler();

    public HorseStallBlockEntity(BlockPos pos, BlockState state) {
        super(Stables.HORSE_STALL_BLOCK_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HorseStallBlockEntity stall) {
        if (level instanceof ServerLevel serverLevel && Math.floorMod(level.getGameTime() + Mth.getSeed(pos), Stables.SCAN_INTERVAL) == 0) {
            stall.lookIn(serverLevel);
        }
    }

    /**
     * Looks in on the horse: takes one in if there's none, keeps it in its stall, feeds it if it's hungry and grooms it if
     * it's due. Returns the horse that lives here, if it's about.
     */
    @Nullable
    public AbstractHorse lookIn(ServerLevel level) {
        AbstractHorse horse = horse(level);
        if (horseId == null) {
            horse = nearestHomeless(level);
            if (horse != null) {
                take(horse);
            }
        }
        if (horse == null) {
            return null;
        }
        if (!worldPosition.equals(horse.hasData(Stables.HOME) ? horse.getData(Stables.HOME) : null)) {
            letGo(level); // it lives somewhere else now
            return null;
        }
        Stables.keepNear(horse, worldPosition);
        if (inStall(horse)) {
            feed(level, horse);
            groom(level, horse);
        }
        String name = horse.getName().getString();
        if (!name.equals(horseName)) {
            horseName = name; // renamed with a name tag
            changed();
        }
        return horse;
    }

    /** The horse that lives here, if it's loaded and alive. */
    @Nullable
    public AbstractHorse horse(ServerLevel level) {
        if (horseId == null) {
            return null;
        }
        Entity entity = level.getEntity(horseId);
        return entity instanceof AbstractHorse horse && horse.isAlive() ? horse : null;
    }

    /** Whether {@code horse} is the one that lives here. */
    public boolean isHome(AbstractHorse horse) {
        return horse.getUUID().equals(horseId);
    }

    /** Whether a horse lives here, loaded or not. */
    public boolean isTaken() {
        return horseId != null;
    }

    /** The name of the horse that lives here, for the name plate: empty when there's none. */
    public String horseName() {
        return horseName;
    }

    /** The space a stall takes horses in from. */
    public AABB reach() {
        int radius = Stables.radius();
        return new AABB(worldPosition).inflate(radius, HEIGHT, radius);
    }

    /** Whether {@code horse} is in the stall, close enough to eat from the manger and be brushed. */
    public boolean inStall(AbstractHorse horse) {
        double reach = Stables.radius() + 1.5;
        return worldPosition.distToCenterSqr(horse.position()) <= reach * reach;
    }

    /** The nearest tamed, grown horse in reach with no stall of its own, or null. */
    @Nullable
    private AbstractHorse nearestHomeless(ServerLevel level) {
        List<AbstractHorse> horses = new ArrayList<>(level.getEntitiesOfClass(AbstractHorse.class, reach(),
                horse -> horse.isAlive() && Stables.isStabled(horse) && horse.isTamed() && !horse.isBaby() && Stables.home(horse) == null));
        horses.sort(Comparator.comparingDouble(horse -> worldPosition.distToCenterSqr(horse.position())));
        return horses.isEmpty() ? null : horses.getFirst();
    }

    /** Makes {@code horse} live here. */
    public void take(AbstractHorse horse) {
        horseId = horse.getUUID();
        horseName = horse.getName().getString();
        Stables.moveIn(horse, worldPosition);
        changed();
    }

    /** Lets the horse that lives here go: it's free to wander, and the stall is free for the next. */
    public void letGo(ServerLevel level) {
        AbstractHorse horse = horse(level);
        if (horse != null && horse.hasData(Stables.HOME) && worldPosition.equals(horse.getData(Stables.HOME))) {
            Stables.leaveHome(horse);
        }
        horseId = null;
        horseName = "";
        changed();
    }

    // ---- the manger

    public int meals() {
        return meals;
    }

    public void setMeals(int amount) {
        meals = Mth.clamp(amount, 0, CAPACITY);
        changed();
    }

    /**
     * Puts as much of {@code stack} in the manger as fits, as meals (see {@link Stables#mealsIn}): only whole hay bales go
     * in. Returns how many items went in.
     */
    public int insertFood(ItemStack stack, boolean simulate) {
        int each = Stables.mealsIn(stack);
        if (each <= 0) {
            return 0;
        }
        int items = Math.min(stack.getCount(), (CAPACITY - meals) / each);
        if (items > 0 && !simulate) {
            setMeals(meals + items * each);
        }
        return Math.max(0, items);
    }

    /**
     * Feeds {@code horse} a meal from the manger if it isn't well fed (with animal care off, if it's hurt). A meal heals a
     * hurt horse a little too. Returns whether it ate.
     */
    public boolean feed(ServerLevel level, AbstractHorse horse) {
        if (meals <= 0) {
            return false;
        }
        boolean cared = AnimalCare.enabled() && AnimalCare.isCaredFor(horse);
        boolean hungry = cared ? AnimalCare.state(horse).fullness() < AnimalCare.WELL_FED : horse.getHealth() < horse.getMaxHealth();
        if (!hungry) {
            return false;
        }
        if (cared) {
            AnimalCare.eat(horse, AnimalCare.MEAL);
        }
        if (horse.getHealth() < horse.getMaxHealth()) {
            horse.heal(MEAL_HEALING);
        }
        setMeals(meals - 1);
        level.playSound(null, horse.getX(), horse.getY(), horse.getZ(),
                horse.getType() == EntityType.DONKEY || horse.getType() == EntityType.MULE ? SoundEvents.DONKEY_EAT : SoundEvents.HORSE_EAT,
                SoundSource.NEUTRAL, 0.8F, 1.0F);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, worldPosition.getX() + 0.5, worldPosition.getY() + 0.9, worldPosition.getZ() + 0.5,
                4, 0.3, 0.1, 0.3, 0.0);
        return true;
    }

    // ---- the brush

    /** The brush hung on the stall, or an empty stack. Don't change it. */
    public ItemStack brush() {
        return brush;
    }

    /** Hangs {@code stack} (one brush of it) on the stall's hook. Returns false if one's hung there already. */
    public boolean hangBrush(ItemStack stack) {
        if (!brush.isEmpty() || !stack.is(AnimalCare.BRUSHES)) {
            return false;
        }
        brush = stack.copyWithCount(1);
        changed();
        return true;
    }

    /** Takes the brush down and returns it (empty if there was none). */
    public ItemStack takeBrush() {
        ItemStack taken = brush;
        brush = ItemStack.EMPTY;
        changed();
        return taken;
    }

    /** Brushes {@code horse} with the hung-up brush, if it's due (see {@link #GROOM_AGAIN}). Returns whether it did. */
    public boolean groom(ServerLevel level, AbstractHorse horse) {
        if (brush.isEmpty() || !AnimalCare.groom(level, horse, GROOM_AGAIN)) {
            return false;
        }
        brush.hurtAndBreak(1, level, null, item -> level.playSound(null, worldPosition, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 0.8F, 1.0F));
        changed();
        return true;
    }

    // ---- what's in it when it's broken

    /** What the stall drops when it's broken: its brush, and what's in the manger as hay bales and Animal Feed. */
    public List<ItemStack> drops() {
        List<ItemStack> drops = new ArrayList<>();
        if (!brush.isEmpty()) {
            drops.add(brush.copy());
        }
        int bales = meals / HayBaling.FEED_PER_BALE;
        int feed = meals % HayBaling.FEED_PER_BALE;
        if (bales > 0) {
            drops.add(new ItemStack(Items.HAY_BLOCK, bales));
        }
        if (feed > 0) {
            drops.add(new ItemStack(ModRegistries.ANIMAL_FEED.get(), feed));
        }
        return drops;
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** Saves, tells the client (for the name plate), and shows the hay in the manger and the brush on its hook. */
    private void changed() {
        setChanged();
        // Not once the stall's been broken: setting its state again would put it back.
        if (level != null && !level.isClientSide() && !isRemoved() && level.getBlockState(worldPosition).getBlock() instanceof HorseStallBlock) {
            BlockState state = getBlockState();
            BlockState shown = state;
            if (state.hasProperty(HorseStallBlock.HAY)) {
                shown = shown.setValue(HorseStallBlock.HAY, HorseStallBlock.hayLevel(meals)).setValue(HorseStallBlock.BRUSH, !brush.isEmpty());
            }
            if (shown != state) {
                level.setBlock(worldPosition, shown, Block.UPDATE_ALL);
            } else {
                level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
            }
        }
    }

    // ---- saving, and what the client hears

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Meals", meals);
        if (!brush.isEmpty()) {
            tag.put("Brush", brush.save(registries));
        }
        if (horseId != null) {
            tag.putUUID("Horse", horseId);
            tag.putString("HorseName", horseName);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        meals = Mth.clamp(tag.getInt("Meals"), 0, CAPACITY);
        brush = tag.contains("Brush") ? ItemStack.parseOptional(registries, tag.getCompound("Brush")) : ItemStack.EMPTY;
        horseId = tag.hasUUID("Horse") ? tag.getUUID("Horse") : null;
        horseName = tag.getString("HorseName");
    }

    /** The client only hears the horse's name, for the name plate. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putString("HorseName", horseName);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        horseName = tag.getString("HorseName");
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet,
            HolderLookup.Provider registries) {
        handleUpdateTag(packet.getTag(), registries);
    }

    /** One slot that takes manger food in and always looks empty, so hoppers keep filling it. Nothing comes out. */
    private final class MangerHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            int moved = insertFood(stack, simulate);
            return moved == 0 ? stack : stack.copyWithCount(stack.getCount() - moved);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return Stables.mealsIn(stack) > 0;
        }
    }
}
