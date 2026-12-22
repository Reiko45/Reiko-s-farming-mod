package io.github.reiko45.reikosfarming.ape;

import io.github.reiko45.reikosfarming.guinea.Ticks;
import io.github.reiko45.reikosfarming.rainforest.MoundGoal;
import io.github.reiko45.reikosfarming.rainforest.Rainforest;
import io.github.reiko45.reikosfarming.wildbird.WildBirds;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * A chimpanzee: clever, loud, and good with its hands.
 *
 * <ul>
 *   <li>With a stick it goes fishing: it sits by a Termite Mound, pokes the stick down a hole and draws it out covered in termites. A
 *       wild one strips a twig off a tree for itself, and licks them up. Give a trusting one a stick and it hands you
 *       {@linkplain Rainforest#TERMITES what it catches}, until the stick breaks ({@value #STICK_USES} dips).</li>
 *   <li>It'll sit for hours picking through another's coat; and if it trusts people, through the farm animals', which rids them of
 *       ticks.</li>
 *   <li>At dawn one hoots, and the whole troop joins in.</li>
 * </ul>
 */
public class ChimpanzeeEntity extends PrimateEntity {
    public static final List<String> COATS = List.of("black", "dark", "grey");
    /** How many times a stick can be poked down a mound before it snaps. */
    public static final int STICK_USES = 12;
    /** How far off it goes to groom a farm animal, in blocks. */
    public static final double GROOM_SEARCH = 12.0;
    /** How far off it tosses you termites, in blocks. */
    private static final double TOSS_RANGE = 12.0;

    /** How many more dips its stick is good for: 0 if it hasn't got one. */
    private int stick;
    private int caught;

    public ChimpanzeeEntity(EntityType<? extends ChimpanzeeEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 22.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void addOwnGoals() {
        goalSelector.addGoal(7, new FishGoal());
        goalSelector.addGoal(10, new NestGoal(this));
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    public TagKey<Item> food() {
        return Apes.CHIMPANZEE_FOOD;
    }

    @Override
    protected ItemStack snack() {
        return new ItemStack(random.nextBoolean() ? Items.APPLE : Items.GLOW_BERRIES);
    }

    // --- Its stick

    /** How many more dips its stick is good for: 0 if it hasn't got one. */
    public int stick() {
        return stick;
    }

    /** It takes a stick, good for {@value #STICK_USES} dips. */
    public void giveStick() {
        stick = STICK_USES;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Tags.Items.RODS_WOODEN) && isTrusting() && !isBaby() && !isAsleep()) {
            if (!level().isClientSide() && stick < STICK_USES) {
                held.consume(1, player);
                giveStick();
                playSound(Apes.CHIMP_HOOT.get(), 0.8F, getVoicePitch() * 1.1F);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    /** It breaks a twig off the leaves within reach of where it is and strips it. Returns whether there were any. */
    public boolean findTwig() {
        BlockPos at = blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-6, -1, -6), at.offset(6, 6, 6))) {
            if (level().getBlockState(pos).is(BlockTags.LEAVES)) {
                giveStick();
                return true;
            }
        }
        return false;
    }

    /** It draws its stick out of the mound at {@code mound}, covered in termites: they're yours if it trusts you. */
    public void haul(ServerLevel level, BlockPos mound) {
        caught++;
        playSound(SoundEvents.ROOTED_DIRT_HIT, 0.6F, 1.4F);
        if (--stick <= 0) {
            playSound(SoundEvents.ITEM_BREAK, 0.6F, 1.3F);
        }
        if (!isTrusting()) {
            heal(1.0F);
            playSound(SoundEvents.GENERIC_EAT, 0.5F, 1.3F);
            return;
        }
        Player friend = level.getNearestPlayer(this, TOSS_RANGE);
        ItemEntity toss = new ItemEntity(level, getX(), getY() + 0.7, getZ(), new ItemStack(Rainforest.TERMITES.get()));
        Vec3 to = friend == null || friend.isSpectator() ? Vec3.ZERO : friend.position().subtract(position());
        toss.setDeltaMovement(to.x * 0.08, 0.22 + Math.max(0.0, to.y) * 0.05, to.z * 0.08);
        toss.setDefaultPickUpDelay();
        level.addFreshEntity(toss);
    }

    /** How many times it has hauled termites out of a mound. Not saved. */
    public int caught() {
        return caught;
    }

    // --- Grooming

    /** One that trusts people goes over a farm animal that has ticks before it sees to its own kind. */
    @Nullable
    @Override
    protected LivingEntity someoneToGroom() {
        if (isTrusting()) {
            Animal itching = level().getEntitiesOfClass(Animal.class, getBoundingBox().inflate(GROOM_SEARCH, 3.0, GROOM_SEARCH),
                            animal -> animal.isAlive() && Ticks.hasTicks(animal) && hasLineOfSight(animal))
                    .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
            if (itching != null) {
                return itching;
            }
        }
        return super.someoneToGroom();
    }

    @Override
    protected void groom(LivingEntity other) {
        super.groom(other);
        if (other instanceof Animal animal && Ticks.remove(animal)) {
            playSound(SoundEvents.GENERIC_EAT, 0.5F, 1.4F); // waste not, want not
        }
    }

    @Override
    protected int groomInterval() {
        return isTrusting() ? 200 : super.groomInterval();
    }

    // --- Its voice

    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel level && !isBaby() && !isAsleep() && WildBirds.isDawn(level) && random.nextInt(900) == 0) {
            hoot();
        }
    }

    /** It hoots, louder and louder, and whoever else of its troop is awake joins in. Returns how many did. */
    public int hoot() {
        playSound(Apes.CHIMP_PANT_HOOT.get(), 2.5F, getVoicePitch());
        List<PrimateEntity> others = troop().stream().filter(other -> !other.isAsleep() && !other.isBaby()).toList();
        others.forEach(other -> other.playSound(Apes.CHIMP_PANT_HOOT.get(), 2.0F, other.getVoicePitch() * 1.08F));
        return others.size();
    }

    @Override
    protected SoundEvent getCall() {
        return Apes.CHIMP_HOOT.get();
    }

    @Override
    protected SoundEvent getAlarmCall() {
        return Apes.CHIMP_SCREAM.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Apes.CHIMP_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Apes.CHIMP_DEATH.get();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Stick", stick);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        stick = tag.getInt("Stick");
    }

    /** It sits by a Termite Mound with its stick, and fishes. */
    private final class FishGoal extends MoundGoal {
        FishGoal() {
            super(ChimpanzeeEntity.this, 1.0, 45);
        }

        @Override
        protected boolean isUpForIt() {
            return !level().isNight() && !isBaby() && isAtEase();
        }

        @Override
        protected boolean canSetOut() {
            return stick > 0 || !isTrusting() && findTwig();
        }

        @Override
        protected boolean wantsMore() {
            return stick > 0;
        }

        @Override
        protected void settle() {
            carry(new ItemStack(Items.STICK));
            setAction(Action.FISH);
        }

        @Override
        protected void take(ServerLevel level, BlockPos mound) {
            haul(level, mound);
        }

        @Override
        protected void leave() {
            carry(ItemStack.EMPTY);
            setAction(Action.NONE);
        }
    }
}
