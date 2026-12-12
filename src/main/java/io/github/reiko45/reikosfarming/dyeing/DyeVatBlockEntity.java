package io.github.reiko45.reikosfarming.dyeing;

import io.github.reiko45.reikosfarming.Config;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.joml.Vector3f;

/**
 * What's in a Dye Vat: water, the dye in it, and the cloth soaking.
 *
 * <p>The bath needs a full bucket of water. Each dye stirred in lets it colour {@code dyeVatClothPerDye} pieces (a dye
 * plant counts for two dyes), up to {@value #MAX_CHARGES}; one colour at a time. Cloth put in soaks for
 * {@code dyeVatSoakTime} ticks and comes out that colour, using up one piece's worth of dye each. In clear water, dyed
 * cloth soaks the colour out instead. The water itself isn't used up.
 */
public class DyeVatBlockEntity extends BlockEntity {
    /** A bucket of water: what a bath needs. */
    public static final int FULL = 1000;
    /** What a water bottle pours in. */
    public static final int BOTTLE = 250;
    /** Pieces at most that a bath holds dye for. */
    public static final int MAX_CHARGES = 64;
    /** Pieces that soak at once (Harvest Sacks one at a time: they don't stack). */
    public static final int CAPACITY = 8;
    private static final int PULL_INTERVAL = 20;
    /** Water drawn from a pipe or tank beside it, a second. */
    private static final int PULL_PER_SECOND = 250;

    private final IItemHandler automation = new AutomationHandler();
    private final IFluidHandler fluidHandler = new WaterHandler();
    private int water;
    /** The bath's dye, while it has some; null for clear water. */
    @Nullable
    private DyeColor color;
    /** Pieces the bath's dye can still colour. */
    private int charges;
    /** What's soaking (or done soaking). */
    private ItemStack soaking = ItemStack.EMPTY;
    /** The colour what's soaking takes, or null when it's being washed. */
    @Nullable
    private DyeColor soakColor;
    private int progress;
    /** Whether what's in the vat has finished soaking and waits to be taken out. */
    private boolean done;
    private int clock;

    public DyeVatBlockEntity(BlockPos pos, BlockState state) {
        super(Dyeing.DYE_VAT_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler getItemHandler() {
        return automation;
    }

    public IFluidHandler getFluidHandler() {
        return fluidHandler;
    }

    public int getWater() {
        return water;
    }

    public boolean isFull() {
        return water >= FULL;
    }

    /** The bath's dye, or null for clear water. */
    @Nullable
    public DyeColor getColor() {
        return charges > 0 ? color : null;
    }

    public int getCharges() {
        return charges;
    }

    /** What's soaking, or done soaking. Don't change it. */
    public ItemStack getSoaking() {
        return soaking;
    }

    @Nullable
    public DyeColor getSoakColor() {
        return soakColor;
    }

    public boolean isDone() {
        return done;
    }

    public boolean isSoaking() {
        return !soaking.isEmpty() && !done;
    }

    /** How far the soak is, from 0 to 1. */
    public float fraction() {
        return done ? 1.0F : soaking.isEmpty() ? 0.0F : Mth.clamp((float) progress / soakTime(), 0.0F, 1.0F);
    }

    public static int soakTime() {
        return Math.max(1, Config.DYE_VAT_SOAK_TIME.get());
    }

    /** The colour the bath shows: its dye, or the dye still soaking into the cloth. Null for clear water. */
    @Nullable
    public DyeColor shownColor() {
        if (charges > 0 && color != null) {
            return color;
        }
        return isSoaking() ? soakColor : null;
    }

    // --- Water

    /** Pours in {@code amount} mB of water, if there's room for all of it. */
    public boolean addWater(int amount) {
        if (water + amount > FULL) {
            return false;
        }
        water += amount;
        changed();
        return true;
    }

    /** Fills the vat, however much was in it. False if it was already full. */
    public boolean fillWithWater() {
        if (water >= FULL) {
            return false;
        }
        water = FULL;
        changed();
        return true;
    }

    /** Scoops the bath out with a bucket: only a full one, with nothing soaking in it. Any dye in it goes too. */
    public boolean scoopWater() {
        if (water < FULL || !soaking.isEmpty()) {
            return false;
        }
        water = 0;
        color = null;
        charges = 0;
        changed();
        return true;
    }

    // --- Dye

    /** Why the bath took no dye, or {@link Refusal#NONE} if it took some. */
    public enum Refusal {
        NONE,
        /** It needs a full bucket of water first. */
        NO_WATER,
        /** It has another colour in it. */
        OTHER_COLOR,
        /** It has as much dye as it holds. */
        FULL_OF_DYE,
        /** Dyed cloth is being washed in it. */
        WASHING,
        /** Not a dye, or not something it dyes. */
        NOT_DYE,
        /** Something finished soaking waits to be taken out. */
        TAKE_OUT_FIRST,
        /** Something else is soaking (or the same thing in another colour). */
        BUSY,
        /** Clear water only washes dyed things. */
        NOT_DYED,
        /** It's already the bath's colour. */
        SAME_COLOR,
        /** As much is soaking as fits. */
        NO_ROOM
    }

    /** Why the bath won't take {@code stack} as dye. */
    public Refusal dyeRefusal(ItemStack stack) {
        VatDye dye = Dyeing.vatDye(stack);
        if (dye == null) {
            return Refusal.NOT_DYE;
        }
        if (water < FULL) {
            return Refusal.NO_WATER;
        }
        if (charges > 0 && color != dye.color()) {
            return Refusal.OTHER_COLOR;
        }
        if (isSoaking() && soakColor == null) {
            return Refusal.WASHING;
        }
        if (charges + chargesOf(dye) > MAX_CHARGES) {
            return Refusal.FULL_OF_DYE;
        }
        return Refusal.NONE;
    }

    private static int chargesOf(VatDye dye) {
        // Capped, so a strong dye still fits in an empty bath.
        return Math.min(MAX_CHARGES, dye.dyes() * Dyeing.clothPerDye());
    }

    /** Stirs in as much of {@code stack} as the bath takes. Doesn't change {@code stack}: returns how many were taken. */
    public int addDye(ItemStack stack, boolean simulate) {
        if (dyeRefusal(stack) != Refusal.NONE) {
            return 0;
        }
        VatDye dye = Dyeing.vatDye(stack);
        int each = chargesOf(dye);
        int taken = Math.min(stack.getCount(), (MAX_CHARGES - charges) / each);
        if (taken > 0 && !simulate) {
            color = dye.color();
            charges += taken * each;
            changed();
        }
        return taken;
    }

    // --- Cloth

    /** The colour cloth put in now would take: the bath's dye, or null for clear water (which washes). */
    @Nullable
    private DyeColor targetColor() {
        return charges > 0 ? color : null;
    }

    /** Why the vat won't take {@code stack} to soak. */
    public Refusal clothRefusal(ItemStack stack) {
        if (!Dyeing.isDyeable(stack)) {
            return Refusal.NOT_DYE;
        }
        if (water < FULL) {
            return Refusal.NO_WATER;
        }
        if (done) {
            return Refusal.TAKE_OUT_FIRST;
        }
        DyeColor target = targetColor();
        if (!soaking.isEmpty() && (!ItemStack.isSameItemSameComponents(soaking, stack) || soakColor != target)) {
            return Refusal.BUSY;
        }
        if (target == null && Dyeing.colorOf(stack) == null) {
            return Refusal.NOT_DYED;
        }
        if (target != null && Dyeing.colorOf(stack) == target) {
            return Refusal.SAME_COLOR;
        }
        if (soaking.getCount() >= Math.min(CAPACITY, stack.getMaxStackSize())) {
            return Refusal.NO_ROOM;
        }
        return Refusal.NONE;
    }

    /**
     * Puts as much of {@code stack} in to soak as fits and the dye stretches to. The soak starts over. Doesn't change
     * {@code stack}: returns how many were taken.
     */
    public int addCloth(ItemStack stack, boolean simulate) {
        if (clothRefusal(stack) != Refusal.NONE) {
            return 0;
        }
        DyeColor target = targetColor();
        int room = Math.min(CAPACITY, stack.getMaxStackSize()) - soaking.getCount();
        int taken = Math.min(stack.getCount(), room);
        if (target != null) {
            taken = Math.min(taken, charges);
        }
        if (taken <= 0 || simulate) {
            return Math.max(0, taken);
        }
        soaking = stack.copyWithCount(soaking.getCount() + taken);
        soakColor = target;
        if (target != null) {
            charges -= taken;
        }
        progress = 0;
        if (level != null) {
            level.playSound(null, worldPosition, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.3F, 1.2F);
        }
        changed();
        return taken;
    }

    /** Takes out what's done soaking. Empty while it's still soaking. */
    public ItemStack takeResults() {
        if (!done) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = soaking;
        clearSoaking();
        return taken;
    }

    /**
     * Takes out whatever's in the vat, done or not. Cloth taken out early comes out as it went in, and gets its dye back
     * if the bath is still that colour.
     */
    public ItemStack takeAll() {
        ItemStack taken = soaking;
        if (!done && soakColor != null && (charges == 0 || color == soakColor)) {
            color = soakColor;
            charges = Math.min(MAX_CHARGES, charges + taken.getCount());
        }
        clearSoaking();
        return taken;
    }

    private void clearSoaking() {
        soaking = ItemStack.EMPTY;
        soakColor = null;
        progress = 0;
        done = false;
        changed();
    }

    // --- Soaking

    public static void serverTick(Level level, BlockPos pos, BlockState state, DyeVatBlockEntity vat) {
        if (++vat.clock >= PULL_INTERVAL) {
            vat.clock = 0;
            vat.drawWater();
        }
        vat.soak(1);
    }

    /** Lets {@code ticks} pass for what's soaking, and finishes it once it's had its time. */
    public void soak(int ticks) {
        if (!isSoaking()) {
            return;
        }
        progress += ticks;
        if (progress >= soakTime()) {
            finish();
        } else {
            setChanged();
        }
    }

    private void finish() {
        soaking = soakColor != null ? Dyeing.dyed(soaking, soakColor) : Dyeing.washed(soaking);
        done = true;
        progress = 0;
        if (charges == 0) {
            color = null;
        }
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, worldPosition, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.6F, 1.1F);
            Vec3 top = Vec3.atCenterOf(worldPosition).add(0, 0.4, 0);
            if (soakColor != null) {
                int rgb = soakColor.getTextureDiffuseColor();
                Vector3f dust = new Vector3f(FastColor.ARGB32.red(rgb) / 255F, FastColor.ARGB32.green(rgb) / 255F, FastColor.ARGB32.blue(rgb) / 255F);
                serverLevel.sendParticles(new DustParticleOptions(dust, 1.0F), top.x, top.y, top.z, 8, 0.25, 0.05, 0.25, 0.0);
            } else {
                serverLevel.sendParticles(ParticleTypes.SPLASH, top.x, top.y, top.z, 8, 0.25, 0.05, 0.25, 0.0);
            }
        }
        changed();
    }

    /** Tops the bath up from pipes and tanks beside and under the vat. */
    private void drawWater() {
        if (level == null || water >= FULL) {
            return;
        }
        for (Direction side : Direction.values()) {
            if (side == Direction.UP) {
                continue;
            }
            BlockPos next = worldPosition.relative(side);
            if (!level.isLoaded(next)) {
                continue;
            }
            IFluidHandler source = level.getCapability(Capabilities.FluidHandler.BLOCK, next, side.getOpposite());
            if (source == null || source == fluidHandler || source instanceof WaterHandler) {
                continue;
            }
            int room = Math.min(PULL_PER_SECOND, FULL - water);
            FluidStack drawn = source.drain(new FluidStack(Fluids.WATER, room), IFluidHandler.FluidAction.EXECUTE);
            if (!drawn.isEmpty() && drawn.getFluid().isSame(Fluids.WATER)) {
                water += drawn.getAmount();
                changed();
                return; // one source a second is plenty
            }
        }
    }

    /** Saves, shows the water and its colour on the block, and sends what's soaking to players nearby. */
    private void changed() {
        setChanged();
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (state.hasProperty(DyeVatBlock.LEVEL)) {
            DyeColor shown = shownColor();
            BlockState updated = state.setValue(DyeVatBlock.LEVEL, Mth.clamp(water / BOTTLE, 0, DyeVatBlock.MAX_LEVEL))
                    .setValue(DyeVatBlock.DYED, shown != null)
                    .setValue(DyeVatBlock.COLOR, shown != null ? shown : DyeColor.WHITE);
            if (updated != state) {
                level.setBlock(worldPosition, updated, Block.UPDATE_CLIENTS);
            }
        }
        level.sendBlockUpdated(worldPosition, state, getBlockState(), Block.UPDATE_CLIENTS);
    }

    /** What's in it, for dropping when it's broken. */
    public ItemStack contents() {
        return soaking;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Water", water);
        if (color != null) {
            tag.putString("Color", color.getSerializedName());
        }
        tag.putInt("Charges", charges);
        saveSoaking(tag, registries);
        tag.putInt("Progress", progress);
    }

    private void saveSoaking(CompoundTag tag, HolderLookup.Provider registries) {
        if (!soaking.isEmpty()) {
            tag.put("Soaking", soaking.save(registries));
        }
        if (soakColor != null) {
            tag.putString("SoakColor", soakColor.getSerializedName());
        }
        tag.putBoolean("Done", done);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        water = tag.getInt("Water");
        color = tag.contains("Color", Tag.TAG_STRING) ? DyeColor.byName(tag.getString("Color"), null) : null;
        charges = tag.getInt("Charges");
        soaking = tag.contains("Soaking", Tag.TAG_COMPOUND)
                ? ItemStack.parse(registries, tag.getCompound("Soaking")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        soakColor = tag.contains("SoakColor", Tag.TAG_STRING) ? DyeColor.byName(tag.getString("SoakColor"), null) : null;
        done = tag.getBoolean("Done");
        progress = tag.getInt("Progress");
    }

    /** Players nearby are told what's soaking, so it can be drawn in the bath. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveSoaking(tag, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /**
     * Hoppers put cloth in to soak (slot 0) and dye in the bath (slot 1), and take out only what's done soaking.
     */
    private final class AutomationHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 0 ? soaking : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            int taken = slot == 0 ? addCloth(stack, simulate) : slot == 1 ? addDye(stack, simulate) : 0;
            return taken == 0 ? stack : stack.copyWithCount(stack.getCount() - taken);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != 0 || !done || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack taken = soaking.copyWithCount(Math.min(amount, soaking.getCount()));
            if (!simulate) {
                if (taken.getCount() >= soaking.getCount()) {
                    clearSoaking();
                } else {
                    soaking = soaking.copyWithCount(soaking.getCount() - taken.getCount());
                    changed();
                }
            }
            return taken;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 0 ? CAPACITY : 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 ? Dyeing.isDyeable(stack) : slot == 1 && Dyeing.vatDye(stack) != null;
        }
    }

    /** Water pours in, up to a bucket; nothing comes out. */
    private final class WaterHandler implements IFluidHandler {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return water > 0 ? new FluidStack(Fluids.WATER, water) : FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return FULL;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return stack.getFluid().isSame(Fluids.WATER);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !isFluidValid(0, resource)) {
                return 0;
            }
            int filled = Math.min(resource.getAmount(), FULL - water);
            if (filled > 0 && action.execute()) {
                water += filled;
                changed();
            }
            return filled;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    }
}
