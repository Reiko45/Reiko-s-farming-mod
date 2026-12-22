package io.github.reiko45.reikosfarming.critter;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/**
 * An animal that's out of the world for a while: asleep in a nest box, at home in a cage, or in somebody's hand. It keeps everything that
 * makes it itself (its coat, its owner, its name, what it has learned) and loses where it was and what was happening to it there.
 */
public final class KeptAnimal {
    /** What it doesn't take along: where it was, which way it was going, and what it was suffering from. */
    private static final List<String> LEFT_BEHIND = List.of("Pos", "Motion", "Rotation", "UUID", "Passengers", "leash", "Air", "ArmorDropChances", "ArmorItems",
            "HandDropChances", "HandItems", "Brain", "CanPickUpLoot", "DeathTime", "FallDistance", "FallFlying", "Fire", "HurtByTimestamp", "HurtTime", "LeftHanded",
            "NoGravity", "OnGround", "PortalCooldown", "SleepingX", "SleepingY", "SleepingZ", "Asleep", "active_effects", "body_armor_item", "body_armor_drop_chance",
            "TicksFrozen", "HasVisualFire", "neoforge:attachments", "Invulnerable");

    private KeptAnimal() {
    }

    /** Whether it's night, going by the clock: the client doesn't know how dark the sky is. */
    public static boolean isNight(Level level) {
        long time = level.getDayTime() % Level.TICKS_PER_DAY;
        return time > 13000L && time < 23000L;
    }

    /** Everything there is to know about {@code mob}, for bringing it back with {@link #unpack}. */
    public static CompoundTag pack(Mob mob) {
        CompoundTag tag = new CompoundTag();
        mob.saveWithoutId(tag);
        LEFT_BEHIND.forEach(tag::remove);
        tag.putString("id", EntityType.getKey(mob.getType()).toString());
        return tag;
    }

    /** The animal in {@code tag}, not in the world yet, or null if there's none in it (or not of {@code kind}). */
    @Nullable
    public static <T extends Mob> T unpack(Level level, @Nullable CompoundTag tag, Class<T> kind) {
        if (tag == null || !tag.contains("id")) {
            return null;
        }
        Entity entity = EntityType.create(tag, level).orElse(null);
        return kind.isInstance(entity) ? kind.cast(entity) : null;
    }

    /** Which animal is in {@code tag}, or null. */
    @Nullable
    public static EntityType<?> typeOf(@Nullable CompoundTag tag) {
        return tag == null ? null : EntityType.byString(tag.getString("id")).orElse(null);
    }

    // --- On an item

    /** Puts the animal in {@code tag} on {@code stack}, and its name with it. */
    public static void putOn(ItemStack stack, CompoundTag tag, @Nullable Component name) {
        CustomData.set(DataComponents.ENTITY_DATA, stack, tag);
        if (name != null) {
            stack.set(DataComponents.CUSTOM_NAME, name);
        }
    }

    /** The animal on {@code stack}, or null if there's none. A copy: change it as you like. */
    @Nullable
    public static CompoundTag on(ItemStack stack) {
        CustomData data = stack.get(DataComponents.ENTITY_DATA);
        return data == null || data.isEmpty() ? null : data.copyTag();
    }

    // --- While it's drawn standing in a cage or a hand

    /** Turns all of {@code animal} to {@code turn} at once, for drawing it somewhere it isn't. */
    public static void face(LivingEntity animal, float turn, float headTurn, float headTilt) {
        animal.setYRot(turn);
        animal.yRotO = turn;
        animal.yBodyRot = turn;
        animal.yBodyRotO = turn;
        animal.yHeadRot = turn + headTurn;
        animal.yHeadRotO = turn + headTurn;
        animal.setXRot(headTilt);
        animal.xRotO = headTilt;
    }
}
