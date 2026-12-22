package io.github.reiko45.reikosfarming.critter;

import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * What's in a Live Trap: its bait, the cover over it, and the raccoon, skunk or opossum it has caught, kept as saved data
 * (it isn't in the world while it's in the trap). See {@link LiveTrapBlock}.
 */
public class LiveTrapBlockEntity extends BlockEntity {
    /** What's left out of a caught animal's saved data: where it was, which way it moved, and who it was to the game. */
    private static final List<String> PLACE_KEYS = List.of("Pos", "Motion", "Rotation", "FallDistance", "Fire", "Air", "OnGround",
            "PortalCooldown", "Leash", "Passengers");

    private ItemStack bait = ItemStack.EMPTY;
    private ItemStack cover = ItemStack.EMPTY;
    /** The caught animal's saved data, with its entity id; empty if there's none. */
    private CompoundTag animal = new CompoundTag();
    /** How many animals it has caught. Not saved. */
    private int caught;

    public LiveTrapBlockEntity(BlockPos pos, BlockState state) {
        super(NightCritters.LIVE_TRAP_BLOCK_ENTITY.get(), pos, state);
    }

    /** Whether {@code stack} baits a trap: what draws in a raccoon, skunk, opossum, bobcat or weasel. */
    public static boolean isBait(ItemStack stack) {
        return stack.is(NightCritters.RACCOON_TREATS) || stack.is(NightCritters.SKUNK_FOOD) || stack.is(NightCritters.OPOSSUM_FOOD)
                || stack.is(io.github.reiko45.reikosfarming.predator.Predators.BOBCAT_BAIT)
                || stack.is(io.github.reiko45.reikosfarming.smallhunter.SmallHunters.WEASEL_FOOD);
    }

    // --- What's in it

    public ItemStack bait() {
        return bait;
    }

    public void setBait(ItemStack stack) {
        bait = stack.copyWithCount(1);
        changed();
    }

    /** Takes the bait back out. */
    public ItemStack takeBait() {
        ItemStack taken = bait;
        bait = ItemStack.EMPTY;
        changed();
        return taken;
    }

    /** Throws {@code stack} (one wool, carpet or canvas) over it. */
    public void cover(ItemStack stack) {
        cover = stack.copyWithCount(1);
        setState(getBlockState().setValue(LiveTrapBlock.COVERED, true));
        changed();
    }

    /** Takes the cover off, and returns it. */
    public ItemStack uncover() {
        ItemStack taken = cover.isEmpty() ? ItemStack.EMPTY : cover;
        cover = ItemStack.EMPTY;
        setState(getBlockState().setValue(LiveTrapBlock.COVERED, false));
        changed();
        return taken;
    }

    public boolean isCovered() {
        return getBlockState().getValue(LiveTrapBlock.COVERED);
    }

    public boolean isSet() {
        return getBlockState().getValue(LiveTrapBlock.SET);
    }

    /** Props the door up ({@code true}) or lets it drop. */
    public void setDoor(boolean set) {
        setState(getBlockState().setValue(LiveTrapBlock.SET, set));
    }

    public boolean hasAnimal() {
        return !animal.isEmpty();
    }

    /** The caught animal's saved data. Don't change it. */
    public CompoundTag animal() {
        return animal;
    }

    /** The kind of animal in it, or null. */
    @Nullable
    public EntityType<?> animalType() {
        return typeOf(animal);
    }

    @Nullable
    public static EntityType<?> typeOf(CompoundTag saved) {
        ResourceLocation id = ResourceLocation.tryParse(saved.getString("id"));
        return id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
    }

    /** Whether there's a skunk in it. */
    public boolean holdsSkunk() {
        return animalType() == NightCritters.SKUNK.get();
    }

    /** How many animals it has caught. Not saved. */
    public int caught() {
        return caught;
    }

    /** Where an animal goes in and comes out: just outside its door. */
    public Vec3 door() {
        Direction facing = getBlockState().getValue(LiveTrapBlock.FACING);
        return Vec3.atBottomCenterOf(getBlockPos()).add(facing.getStepX() * 0.85, 0.0, facing.getStepZ() * 0.85);
    }

    // --- Catching

    /** Whether {@code critter} would go into it now: it's set, empty, and baited with something to its taste. */
    public boolean canCatch(NightCritter critter) {
        return isSet() && !hasAnimal() && !bait.isEmpty() && critter.isBait(bait) && critter.isAlive();
    }

    /** {@code critter} goes in after the bait, eats it, and the door drops shut behind it. Returns whether it did. */
    public boolean catchAnimal(NightCritter critter) {
        if (level == null || level.isClientSide() || !canCatch(critter)) {
            return false;
        }
        critter.stopRiding();
        critter.ejectPassengers();
        CompoundTag saved = new CompoundTag();
        if (!critter.save(saved)) {
            return false;
        }
        PLACE_KEYS.forEach(saved::remove);
        saved.putBoolean("Asleep", false);
        critter.discard();
        animal = saved;
        bait = ItemStack.EMPTY;
        caught++;
        level.playSound(null, getBlockPos(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.9F, 1.4F);
        level.gameEvent(null, GameEvent.BLOCK_CHANGE, getBlockPos());
        setState(getBlockState().setValue(LiveTrapBlock.SET, false));
        changed();
        return true;
    }

    /**
     * Opens the door and lets the animal out, running off away from {@code opener}. A skunk in a trap with no cover over it
     * sprays them first. Returns the animal, or null if there was none (or it couldn't be made).
     */
    @Nullable
    public Entity release(@Nullable Player opener) {
        if (!(level instanceof ServerLevel serverLevel) || !hasAnimal()) {
            return null;
        }
        CompoundTag saved = animal.copy();
        if (saved.hasUUID("UUID") && serverLevel.getEntity(saved.getUUID("UUID")) != null) {
            saved.remove("UUID"); // a copy of it is about already: this one gets a new name
        }
        Optional<Entity> made = EntityType.create(saved, serverLevel);
        if (made.isEmpty()) {
            animal = new CompoundTag();
            changed();
            return null;
        }
        Entity entity = made.get();
        Direction facing = getBlockState().getValue(LiveTrapBlock.FACING);
        Vec3 door = door();
        entity.moveTo(door.x, door.y, door.z, facing.toYRot(), 0.0F);
        if (entity instanceof LivingEntity living) {
            living.setYHeadRot(facing.toYRot());
            living.setYBodyRot(facing.toYRot());
        }
        if (!serverLevel.addFreshEntity(entity)) {
            return null;
        }
        animal = new CompoundTag();
        setState(getBlockState().setValue(LiveTrapBlock.SET, true));
        serverLevel.playSound(null, getBlockPos(), SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.8F, 1.3F);
        if (entity instanceof SkunkEntity skunk && opener != null && !isCovered() && skunk.canSpray()) {
            skunk.sprayAt(opener);
        } else if (entity instanceof NightCritter critter) {
            if (opener != null) {
                critter.startle(opener, NightCritter.FLEE_TIME);
            } else {
                critter.startle(entity.position(), NightCritter.FLEE_TIME);
            }
        }
        changed();
        return entity;
    }

    /** The skunk inside, upset, sprays out through the mesh at {@code player}. */
    public void sprayAt(ServerLevel level, Player player) {
        Vec3 from = Vec3.atBottomCenterOf(getBlockPos()).add(0.0, 0.35, 0.0);
        SkunkedEffect.spray(level, from, player.getBoundingBox().getCenter(), null, player);
    }

    /** What a player sees when they look it over. */
    public Component status() {
        EntityType<?> type = animalType();
        if (type != null) {
            return Component.translatable(isCovered() || type != NightCritters.SKUNK.get() ? "block.reikosfarming.live_trap.holds"
                    : "block.reikosfarming.live_trap.holds_skunk", type.getDescription());
        }
        if (!isSet()) {
            return Component.translatable("block.reikosfarming.live_trap.shut");
        }
        if (bait.isEmpty()) {
            return Component.translatable("block.reikosfarming.live_trap.unbaited");
        }
        return Component.translatable("block.reikosfarming.live_trap.waiting", bait.getHoverName());
    }

    /** Drops the bait and the cover where it stood, as it's broken. */
    public void dropExtras() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockPos pos = getBlockPos();
        if (!bait.isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), bait);
            bait = ItemStack.EMPTY;
        }
        if (!cover.isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), cover);
            cover = ItemStack.EMPTY;
        }
    }

    private void setState(BlockState state) {
        if (level != null && state != getBlockState()) {
            level.setBlock(getBlockPos(), state, Block.UPDATE_ALL);
        }
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // --- Saving, and the trap as an item

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!bait.isEmpty()) {
            tag.put("Bait", bait.save(registries));
        }
        if (!cover.isEmpty()) {
            tag.put("Cover", cover.save(registries));
        }
        if (hasAnimal()) {
            tag.put("Animal", animal.copy());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        bait = tag.contains("Bait") ? ItemStack.parseOptional(registries, tag.getCompound("Bait")) : ItemStack.EMPTY;
        cover = tag.contains("Cover") ? ItemStack.parseOptional(registries, tag.getCompound("Cover")) : ItemStack.EMPTY;
        animal = tag.getCompound("Animal");
    }

    /** A trap item with an animal in it puts it back in the trap when it's placed. */
    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        CustomData data = input.get(NightCritters.TRAPPED_ANIMAL.get());
        if (data != null) {
            animal = data.copyTag();
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (hasAnimal()) {
            components.set(NightCritters.TRAPPED_ANIMAL.get(), CustomData.of(animal));
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("Animal");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
