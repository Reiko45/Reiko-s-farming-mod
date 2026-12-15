package io.github.reiko45.reikosfarming.smithy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Horseshoes from the Blacksmith's Forge. Right-click a tamed horse, donkey or mule with a set to shoe it: it runs faster, ridden
 * or pulling a Farm Wagon, until the shoes wear through. They wear by the block, wherever it goes.
 *
 * <ul>
 *   <li>Iron Horseshoes: {@code +10%} speed, for about 24,000 blocks.</li>
 *   <li>Steel Horseshoes: {@code +15%}, and they last 64,000 blocks.</li>
 *   <li>Golden Horseshoes: light racing plates, {@code +20%}, but soft: only 8,000 blocks.</li>
 * </ul>
 *
 * <p>New shoes go on over old ones (the old ones are pried off and lost), except shoes of the same kind that still have most of
 * their wear in them. Getting on a shod horse says how worn its shoes are. {@code horseshoeWear} scales how fast they wear; 0
 * keeps them on for good.
 */
public final class Horseshoes {
    /** The speed the shoes give, as a modifier on the animal's movement speed. */
    public static final ResourceLocation SPEED = ReikosFarming.id("horseshoes");
    /** Shoes of the same kind aren't replaced until they're this worn. */
    private static final double RESHOE_AT = 0.25;
    /** A move further than this in one tick is a teleport, not a walk. */
    private static final double MAX_STEP = 4.0;

    public enum Kind implements StringRepresentable {
        IRON("iron", 10, 24_000),
        STEEL("steel", 15, 64_000),
        GOLDEN("golden", 20, 8_000);

        public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        private final String name;
        private final int speedPercent;
        private final int life;

        Kind(String name, int speedPercent, int life) {
            this.name = name;
            this.speedPercent = speedPercent;
            this.life = life;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        /** How much faster a horse in these shoes runs, in percent. */
        public int speedPercent() {
            return speedPercent;
        }

        /** How many blocks they last, at {@code horseshoeWear} 1. */
        public int life() {
            return life;
        }

        public Item item() {
            return switch (this) {
                case IRON -> Smithy.IRON_HORSESHOES.get();
                case STEEL -> Smithy.STEEL_HORSESHOES.get();
                case GOLDEN -> Smithy.GOLDEN_HORSESHOES.get();
            };
        }

        public Component displayName() {
            return item().getDescription();
        }

        public String id() {
            return name.toLowerCase(Locale.ROOT);
        }
    }

    /** A set of shoes on an animal, and how far (in blocks) they've carried it. */
    public record Shoes(Kind kind, double travelled) {
        public static final Codec<Shoes> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Kind.CODEC.fieldOf("kind").forGetter(Shoes::kind),
                Codec.DOUBLE.optionalFieldOf("travelled", 0.0).forGetter(Shoes::travelled)
        ).apply(instance, Shoes::new));

        /** How worn they are, 0 new to 1 worn through. Never worn with {@code horseshoeWear} at 0. */
        public double wear() {
            double rate = Config.HORSESHOE_WEAR.get();
            return rate <= 0.0 ? 0.0 : Math.min(1.0, travelled * rate / kind.life());
        }

        public int wearPercent() {
            return (int) Math.round(wear() * 100.0);
        }
    }

    private Horseshoes() {
    }

    /** Whether {@code entity} is a horse, donkey or mule that can wear shoes. */
    public static boolean canBeShod(Entity entity) {
        return entity instanceof AbstractHorse && entity.getType().is(Smithy.SHOEABLE);
    }

    /** The shoes on {@code horse}, or null if it's unshod. */
    @Nullable
    public static Shoes shoesOn(Entity horse) {
        return horse.hasData(Smithy.SHOES) ? horse.getData(Smithy.SHOES) : null;
    }

    /**
     * Puts a set of {@code kind} shoes on {@code horse} for {@code player}. Returns false (and says why) if it can't take them: it
     * isn't tamed, or it already has shoes of this kind with plenty of wear left.
     */
    public static boolean shoe(AbstractHorse horse, Player player, Kind kind) {
        if (!horse.isTamed()) {
            player.displayClientMessage(Component.translatable("item.reikosfarming.horseshoes.untamed", horse.getDisplayName()), true);
            return false;
        }
        Shoes old = shoesOn(horse);
        if (old != null && old.kind() == kind && old.wear() < RESHOE_AT) {
            player.displayClientMessage(Component.translatable("item.reikosfarming.horseshoes.already", horse.getDisplayName(),
                    kind.displayName(), old.wearPercent()), true);
            return false;
        }
        horse.setData(Smithy.SHOES, new Shoes(kind, 0.0));
        updateSpeed(horse);
        horse.level().playSound(null, horse.getX(), horse.getY(), horse.getZ(), SoundEvents.ANVIL_PLACE, SoundSource.NEUTRAL, 0.35F, 1.6F);
        horse.level().playSound(null, horse.getX(), horse.getY(), horse.getZ(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.NEUTRAL, 1.0F, 0.8F);
        player.displayClientMessage(Component.translatable("item.reikosfarming.horseshoes.shod", horse.getDisplayName(), kind.displayName(),
                kind.speedPercent()), true);
        return true;
    }

    /** Takes the shoes off {@code horse}, and its speed with them. */
    public static void unshoe(AbstractHorse horse) {
        horse.removeData(Smithy.SHOES);
        updateSpeed(horse);
    }

    /** Gives {@code horse} the speed its shoes give, or takes it away if it has none. */
    public static void updateSpeed(AbstractHorse horse) {
        AttributeInstance speed = horse.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        Shoes shoes = shoesOn(horse);
        if (shoes == null) {
            if (speed.hasModifier(SPEED)) {
                speed.removeModifier(SPEED);
            }
            return;
        }
        double amount = shoes.kind().speedPercent() / 100.0;
        AttributeModifier current = speed.getModifier(SPEED);
        if (current == null || current.amount() != amount) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(SPEED, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    /**
     * Counts {@code blocks} more against {@code horse}'s shoes. When they wear through they come off, and its rider (if it has one)
     * is told. Returns whether it still has shoes.
     */
    public static boolean wear(AbstractHorse horse, double blocks) {
        Shoes shoes = shoesOn(horse);
        if (shoes == null) {
            return false;
        }
        Shoes worn = new Shoes(shoes.kind(), shoes.travelled() + blocks);
        if (worn.wear() >= 1.0) {
            unshoe(horse);
            horse.level().playSound(null, horse.getX(), horse.getY(), horse.getZ(), SoundEvents.ITEM_BREAK, SoundSource.NEUTRAL, 0.8F, 0.7F);
            if (horse.getControllingPassenger() instanceof Player rider) {
                rider.displayClientMessage(Component.translatable("item.reikosfarming.horseshoes.worn_through", horse.getDisplayName(),
                        shoes.kind().displayName()), true);
            }
            return false;
        }
        horse.setData(Smithy.SHOES, worn);
        return true;
    }

    // --- Events

    /** Right-clicking a horse, donkey or mule with horseshoes shoes it (instead of getting on or opening its inventory). */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof HorseshoeItem shoes) || !canBeShod(event.getTarget())) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (!event.getLevel().isClientSide && shoe((AbstractHorse) event.getTarget(), event.getEntity(), shoes.kind())) {
            stack.consume(1, event.getEntity());
        }
    }

    /** Each tick: a shod horse keeps its speed, and its shoes wear by how far it went. */
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof AbstractHorse horse) || horse.level().isClientSide || !horse.hasData(Smithy.SHOES)) {
            return;
        }
        double dx = horse.getX() - horse.xo;
        double dz = horse.getZ() - horse.zo;
        double step = Math.sqrt(dx * dx + dz * dz);
        if (step > 0.01 && step < MAX_STEP && !wear(horse, step)) {
            return;
        }
        updateSpeed(horse);
    }

    /** Getting on a shod horse says how worn its shoes are. */
    public static void onEntityMount(EntityMountEvent event) {
        if (!event.isMounting() || event.getLevel().isClientSide || !(event.getEntityMounting() instanceof Player rider)) {
            return;
        }
        Shoes shoes = shoesOn(event.getEntityBeingMounted());
        if (shoes != null) {
            rider.displayClientMessage(Component.translatable("item.reikosfarming.horseshoes.status", shoes.kind().displayName(),
                    shoes.wearPercent()), true);
        }
    }
}
