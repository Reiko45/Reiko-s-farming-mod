package io.github.reiko45.reikosfarming.mini;

import io.github.reiko45.reikosfarming.petcat.PetBreeding;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * A Wicker Carrier: a lidded wicker basket to carry a mini animal about in. Use it on a mini (anything in
 * {@code reikosfarming:wicker_carrier_animals}) to pick it up, and on a block to set it down there, just as it went in: its
 * coat, age, mood, name and all ({@link MiniAnimals#CARRIED_ANIMAL}). One with only an animal's kind in it (a wandering
 * trader's) lets out a new one, in a coat at random.
 */
public class WickerCarrierItem extends Item {
    /** What's left out of a carried animal's saved data: where it was, which way it moved, and who it was to the game. */
    private static final List<String> PLACE_KEYS = List.of("Pos", "Motion", "Rotation", "UUID", "FallDistance", "Fire", "Air",
            "OnGround", "PortalCooldown", "Leash");

    public WickerCarrierItem(Properties properties) {
        super(properties);
    }

    /** A Wicker Carrier with a new {@code type} in it, as a wandering trader sells one. */
    public static ItemStack holding(EntityType<?> type) {
        CompoundTag data = new CompoundTag();
        data.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
        ItemStack stack = new ItemStack(MiniAnimals.WICKER_CARRIER.get());
        stack.set(MiniAnimals.CARRIED_ANIMAL.get(), CustomData.of(data));
        return stack;
    }

    /** Whether {@code stack} has an animal in it. */
    public static boolean isFull(ItemStack stack) {
        return stack.has(MiniAnimals.CARRIED_ANIMAL.get());
    }

    /** The saved animal {@code stack} carries, or an empty tag. */
    public static CompoundTag carried(ItemStack stack) {
        CustomData data = stack.get(MiniAnimals.CARRIED_ANIMAL.get());
        return data == null ? new CompoundTag() : data.copyTag();
    }

    /** The kind of animal {@code stack} carries, or null. */
    @Nullable
    public static EntityType<?> carriedType(ItemStack stack) {
        CompoundTag data = carried(stack);
        ResourceLocation id = ResourceLocation.tryParse(data.getString("id"));
        return id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
    }

    /** Whether a Wicker Carrier can pick {@code entity} up. */
    public static boolean canCarry(Entity entity) {
        return entity.isAlive() && entity.getType().is(MiniAnimals.CARRIABLE) && !entity.isPassenger() && !entity.isVehicle();
    }

    /** Puts {@code entity} in {@code carrier} (which must be empty) and takes it out of the world. */
    public static void pickUp(ItemStack carrier, Entity entity) {
        CompoundTag data = new CompoundTag();
        entity.save(data);
        PLACE_KEYS.forEach(data::remove);
        carrier.set(MiniAnimals.CARRIED_ANIMAL.get(), CustomData.of(data));
        entity.discard();
    }

    /**
     * Lets the animal {@code stack} carries out at {@code at}, facing {@code yaw}, and empties the carrier. Returns it, or null if
     * there was nothing to let out or it couldn't be made.
     */
    @Nullable
    public static Entity release(ServerLevel level, ItemStack stack, Vec3 at, float yaw, @Nullable Player player) {
        CompoundTag data = carried(stack);
        EntityType<?> type = carriedType(stack);
        if (type == null) {
            return null;
        }
        Entity entity;
        if (data.size() <= 1) {
            // Only its kind: a new one, made like a spawn egg's.
            entity = type.create(level, null, BlockPos.containing(at), MobSpawnType.BUCKET, false, false);
        } else {
            PLACE_KEYS.forEach(data::remove);
            Optional<Entity> loaded = EntityType.create(data, level);
            entity = loaded.orElse(null);
        }
        if (entity == null) {
            return null;
        }
        entity.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        if (entity instanceof LivingEntity living) {
            living.setYHeadRot(yaw);
            living.setYBodyRot(yaw);
        }
        if (entity instanceof Mob mob) {
            mob.setPersistenceRequired();
        }
        level.addFreshEntity(entity);
        if (data.size() <= 1) {
            PetBreeding.welcome(entity, player);
        }
        stack.remove(MiniAnimals.CARRIED_ANIMAL.get());
        level.playSound(null, BlockPos.containing(at), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 0.8F, 1.1F);
        level.gameEvent(player, GameEvent.ENTITY_PLACE, at);
        return entity;
    }

    /** An empty carrier picks up a mini. */
    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (isFull(stack) || !canCarry(target)) {
            return InteractionResult.PASS;
        }
        if (!player.level().isClientSide()) {
            if (target instanceof Mob mob && mob.isLeashed()) {
                mob.dropLeash(true, !player.getAbilities().instabuild);
            }
            // The stack in the hand, not a copy, takes the animal.
            ItemStack held = player.getItemInHand(hand);
            pickUp(held, target);
            player.level().playSound(null, player, SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.8F, 1.0F);
            player.level().gameEvent(player, GameEvent.ENTITY_INTERACT, target.position());
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide());
    }

    /** A full carrier lets its animal out on the face clicked. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        if (!isFull(stack)) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockPos spot = level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() ? pos : pos.relative(context.getClickedFace());
        if (level instanceof ServerLevel serverLevel) {
            Player player = context.getPlayer();
            float yaw = player != null ? player.getYRot() + 180.0F : 0.0F;
            if (release(serverLevel, stack, Vec3.atBottomCenterOf(spot), yaw, player) == null) {
                return InteractionResult.FAIL;
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What's in it ("Mini Cow, Belted", and "Young" for a baby), or how to use it, when it's empty. */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        EntityType<?> type = carriedType(stack);
        if (type == null) {
            tooltip.add(Component.translatable("item.reikosfarming.wicker_carrier.empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        CompoundTag data = carried(stack);
        Component what = type.getDescription();
        if (data.contains("Coat")) {
            for (MiniKind kind : MiniKind.values()) {
                if (kind.miniType() == type) {
                    what = Component.translatable("item.reikosfarming.wicker_carrier.coat", what,
                            kind.coatDisplayName(kind.coatId(data.getString("Coat"))));
                }
            }
        }
        tooltip.add(what.copy().withStyle(ChatFormatting.GRAY));
        if (data.getInt("Age") < 0) {
            tooltip.add(Component.translatable("item.reikosfarming.wicker_carrier.young").withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("item.reikosfarming.wicker_carrier.hint").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** A baby in a carrier, as {@link AgeableMob#getAge} would read it from its saved data. */
    public static boolean carriesBaby(ItemStack stack) {
        return carried(stack).getInt("Age") < 0;
    }
}
