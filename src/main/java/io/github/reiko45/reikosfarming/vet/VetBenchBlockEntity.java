package io.github.reiko45.reikosfarming.vet;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.grazing.RotationalGrazing;
import io.github.reiko45.reikosfarming.guinea.Ticks;
import io.github.reiko45.reikosfarming.herbs.HerbalRemedyItem;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

/**
 * A Vet Bench: its medicine cabinet of {@value #SIZE} slots for the vet's supplies (see {@link Vet#VET_SUPPLIES}), and the
 * treating of its patients, the farm animals brought within {@value Vet#PATIENT_REACH} blocks of it.
 */
public class VetBenchBlockEntity extends BaseContainerBlockEntity {
    public static final int SIZE = 9;
    /** What the menu is told: how far round the bench its board reaches. */
    public static final int DATA_RADIUS = 0;
    public static final int DATA_SIZE = 1;

    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final IItemHandler itemHandler = new InvWrapper(this);
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return index == DATA_RADIUS ? Vet.benchRadius() : 0;
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_SIZE;
        }
    };

    public VetBenchBlockEntity(BlockPos pos, BlockState state) {
        super(Vet.VET_BENCH_BLOCK_ENTITY.get(), pos, state);
    }

    /** Whether the cabinet takes {@code stack}: anything in {@link Vet#VET_SUPPLIES}. */
    public static boolean accepts(ItemStack stack) {
        return stack.is(Vet.VET_SUPPLIES);
    }

    /** What hoppers, pipes and other mods' machines put supplies in through, and take them out. */
    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    // ---- patients

    /** Whether {@code animal} has been brought to the bench: it's within {@link Vet#PATIENT_REACH} blocks of its middle. */
    public boolean isPatient(Animal animal) {
        Vec3 center = worldPosition.getCenter();
        double dx = animal.getX() - center.x;
        double dz = animal.getZ() - center.z;
        return dx * dx + dz * dz <= Vet.PATIENT_REACH * Vet.PATIENT_REACH && Math.abs(animal.getY() - worldPosition.getY()) <= Vet.HEIGHT
                && AnimalCare.isCaredFor(animal) && animal.isAlive();
    }

    /** What treating an animal came to: what was done for it, and what it needed that the cabinet didn't have. */
    public record Treatment(List<Component> done, List<Component> wanted) {
        public boolean any() {
            return !done.isEmpty();
        }

        /** What to tell the player, e.g. "Treated Cow: cured, dressed its wound (it needs a splint)". */
        public Component summary(Animal animal) {
            if (done.isEmpty() && wanted.isEmpty()) {
                return Component.translatable("vet.reikosfarming.bench.nothing_to_do", animal.getDisplayName());
            }
            Component wants = join(wanted);
            if (done.isEmpty()) {
                return Component.translatable("vet.reikosfarming.bench.needs", animal.getDisplayName(), wants);
            }
            Component treated = Component.translatable("vet.reikosfarming.bench.treated", animal.getDisplayName(), join(done));
            return wanted.isEmpty() ? treated
                    : Component.translatable("vet.reikosfarming.bench.treated_but_needs", treated, wants);
        }

        private static Component join(List<Component> parts) {
            var joined = Component.empty();
            for (int i = 0; i < parts.size(); i++) {
                if (i > 0) {
                    joined.append(", ");
                }
                joined.append(parts.get(i));
            }
            return joined;
        }
    }

    /**
     * Treats {@code animal} with what's in the cabinet: medicine if it's sick, a bandage on an open wound, a splint on a lame
     * leg, a dewormer if it has worms, a brush for its ticks, a Herbal Remedy if it's hurt (with no open wound to heal first),
     * and a vaccine if it isn't vaccinated. Bottles go back in the cabinet (or drop, if it's full). Doesn't check that it's a
     * patient: the menu does.
     */
    public Treatment treat(ServerLevel level, Animal animal) {
        List<Component> done = new ArrayList<>();
        List<Component> wanted = new ArrayList<>();
        if (AnimalCare.isSick(animal)) {
            apply(level, stack -> stack.is(AnimalCare.MEDICINE), () -> AnimalCare.cure(animal), "cured", "medicine", done, wanted);
        }
        if (Injuries.hasOpenWound(animal)) {
            apply(level, stack -> stack.is(Vet.BANDAGES), () -> Injuries.bandage(animal), "bandaged", "bandage", done, wanted);
        }
        if (Injuries.needsSplint(animal)) {
            apply(level, stack -> stack.is(Vet.SPLINTS), () -> Injuries.splint(animal), "splinted", "splint", done, wanted);
        }
        if (RotationalGrazing.hasWorms(animal)) {
            apply(level, stack -> stack.is(Vet.DEWORMERS), () -> Injuries.deworm(animal), "dewormed", "dewormer", done, wanted);
        }
        if (Ticks.hasTicks(animal)) {
            int brush = find(stack -> stack.is(AnimalCare.BRUSHES));
            if (brush < 0) {
                wanted.add(Component.translatable("vet.reikosfarming.bench.wants.brush"));
            } else if (Ticks.remove(animal)) {
                items.get(brush).hurtAndBreak(1, level, (ServerPlayer) null, item -> { });
                done.add(Component.translatable("vet.reikosfarming.bench.did.combed"));
            }
        }
        if (animal.getHealth() < animal.getMaxHealth() && !Injuries.hasOpenWound(animal) && !animal.hasEffect(MobEffects.REGENERATION)) {
            apply(level, stack -> stack.getItem() instanceof HerbalRemedyItem, () -> HerbalRemedyItem.heal(animal), "healed", null, done, wanted);
        }
        if (!Injuries.isVaccinated(animal)) {
            apply(level, stack -> stack.is(Vet.VACCINES), () -> Injuries.vaccinate(animal), "vaccinated", null, done, wanted);
        }
        if (!done.isEmpty()) {
            Injuries.refresh(animal);
            level.playSound(null, animal.getX(), animal.getY(), animal.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.BLOCKS,
                    0.8F, 1.2F);
            level.sendParticles(ParticleTypes.HEART, animal.getX(), animal.getY() + animal.getBbHeight(), animal.getZ(), 4,
                    animal.getBbWidth() * 0.3, 0.2, animal.getBbWidth() * 0.3, 0.0);
            setChanged();
        }
        return new Treatment(done, wanted);
    }

    private interface Remedy {
        boolean apply();
    }

    /**
     * Uses one of the supplies {@code fits} picks on the animal with {@code remedy}, noting it under {@code doneKey}; with none
     * in the cabinet, notes what was wanted under {@code wantedKey} (if it's needed, not just nice to have).
     */
    private void apply(ServerLevel level, Predicate<ItemStack> fits, Remedy remedy, String doneKey, String wantedKey, List<Component> done,
            List<Component> wanted) {
        int slot = find(fits);
        if (slot < 0) {
            if (wantedKey != null) {
                wanted.add(Component.translatable("vet.reikosfarming.bench.wants." + wantedKey));
            }
            return;
        }
        if (!remedy.apply()) {
            return;
        }
        ItemStack stack = items.get(slot);
        ItemStack left = stack.getCraftingRemainingItem();
        stack.shrink(1);
        if (!left.isEmpty()) {
            putBack(level, left);
        }
        done.add(Component.translatable("vet.reikosfarming.bench.did." + doneKey));
    }

    /** The first slot holding something {@code fits} picks, or -1. */
    private int find(Predicate<ItemStack> fits) {
        for (int slot = 0; slot < SIZE; slot++) {
            if (!items.get(slot).isEmpty() && fits.test(items.get(slot))) {
                return slot;
            }
        }
        return -1;
    }

    /** Puts an empty bottle back in the cabinet, or drops it on the bench when there's no room. */
    private void putBack(ServerLevel level, ItemStack left) {
        for (int slot = 0; slot < SIZE && !left.isEmpty(); slot++) {
            ItemStack there = items.get(slot);
            if (there.isEmpty()) {
                items.set(slot, left);
                return;
            }
            if (ItemStack.isSameItemSameComponents(there, left) && there.getCount() < there.getMaxStackSize()) {
                int moved = Math.min(left.getCount(), there.getMaxStackSize() - there.getCount());
                there.grow(moved);
                left.shrink(moved);
            }
        }
        if (!left.isEmpty()) {
            Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, left);
        }
    }

    // ---- the container

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return accepts(stack);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.reikosfarming.vet_bench");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new VetBenchMenu(id, inventory, this, data);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
    }
}
