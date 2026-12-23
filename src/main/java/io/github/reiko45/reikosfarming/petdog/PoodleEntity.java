package io.github.reiko45.reikosfarming.petdog;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.dog.DogCoat;
import io.github.reiko45.reikosfarming.voice.Voices;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.IShearable;
import net.neoforged.neoforge.common.Tags;

/**
 * A Poodle: a dancer under a cloud of curls. Shears give it a {@link Clip clip}, and you the wool, white, black or orange after its
 * coat: first the show clip, all pompons, and then the short sporting clip. The curls are back {@code poodleCurlTime} ticks after the last
 * one. Told to work, it puts on a show now and then, up on its hind legs, and the farm animals round it cheer up.
 */
public class PoodleEntity extends PetDogEntity implements IShearable {
    /** How long it dances, in ticks, how often about, how far off it's seen, and how much it cheers an animal up. */
    public static final int DANCE_TIME = 80;
    public static final int DANCE_EVERY = 900;
    public static final double AUDIENCE = 10.0;
    public static final float CHEER = 6.0F;
    private static final List<DogCoat> COATS = List.of(DogCoat.WHITE, DogCoat.BLACK, DogCoat.APRICOT);

    /** How its coat's cut. */
    public enum Clip {
        /** Curls all over. */
        CURLY,
        /** A mane, bracelets round its legs, and pompons: the full show clip. */
        SHOW,
        /** Short all over, but for its topknot and the end of its tail. */
        SPORTING;

        private static final Clip[] VALUES = values();

        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        static Clip byId(int id) {
            return VALUES[Math.floorMod(id, VALUES.length)];
        }
    }

    private static final EntityDataAccessor<Byte> DATA_CLIP = SynchedEntityData.defineId(PoodleEntity.class, EntityDataSerializers.BYTE);

    private int curlsIn;
    private int cheered;

    public PoodleEntity(EntityType<? extends PoodleEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createDogAttributes(20.0, 0.33, 3.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CLIP, (byte) 0);
    }

    @Override
    protected void addWorkGoals() {
        goalSelector.addGoal(3, new DanceGoal());
    }

    @Override
    public List<DogCoat> coats() {
        return COATS;
    }

    @Override
    public int fieldRadius() {
        return (int) AUDIENCE;
    }

    @Override
    protected String workMessageKey() {
        return "dog.reikosfarming.mode.work.poodle";
    }

    @Override
    protected Component workStatus() {
        return Component.translatable("dog.reikosfarming.status.poodle", getDisplayName(), cheered);
    }

    /** How many times its dancing has cheered an animal up. */
    public int cheered() {
        return cheered;
    }

    // --- Its clip

    public Clip getClip() {
        return Clip.byId(entityData.get(DATA_CLIP));
    }

    /** Gives it {@code clip}: if it's short of its full curls, they start to grow back. */
    public void setClip(Clip clip) {
        entityData.set(DATA_CLIP, (byte) clip.ordinal());
        curlsIn = clip == Clip.CURLY ? 0 : PetDogs.poodleCurlTime();
    }

    /** The wool its curls make. */
    public ItemStack wool() {
        return new ItemStack(switch (getCoat()) {
            case BLACK -> Items.BLACK_WOOL;
            case APRICOT -> Items.ORANGE_WOOL;
            default -> Items.WHITE_WOOL;
        });
    }

    /** Shears are for clipping it, not for telling it what to do. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        return held.is(Tags.Items.TOOLS_SHEAR) && isShearable(player, held, level(), blockPosition()) ? InteractionResult.PASS : super.mobInteract(player, hand);
    }

    @Override
    public boolean isShearable(@Nullable Player player, ItemStack item, Level level, BlockPos pos) {
        return isAlive() && !isBaby() && getClip() != Clip.SPORTING;
    }

    /** Clips it, one clip shorter than it was, for a wool or two. */
    @Override
    public List<ItemStack> onSheared(@Nullable Player player, ItemStack item, Level level, BlockPos pos) {
        if (level.isClientSide() || !isShearable(player, item, level, pos)) {
            return List.of();
        }
        setClip(getClip() == Clip.CURLY ? Clip.SHOW : Clip.SPORTING);
        level.playSound(null, this, SoundEvents.SHEEP_SHEAR, player == null ? SoundSource.BLOCKS : SoundSource.PLAYERS, 1.0F, 1.2F);
        ItemStack wool = wool();
        wool.setCount(1 + random.nextInt(2));
        return List.of(wool);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && curlsIn > 0 && --curlsIn == 0) {
            setClip(Clip.CURLY);
        }
    }

    // --- Dancing

    /** The animals that can see it dance feel better for it. */
    public void cheerUp(ServerLevel level) {
        if (!AnimalCare.enabled()) {
            return;
        }
        for (Animal animal : level.getEntitiesOfClass(Animal.class, field(), animal -> animal != this && AnimalCare.isCaredFor(animal))) {
            AnimalCare.setMood(animal, AnimalCare.state(animal).mood() + CHEER);
            level.sendParticles(ParticleTypes.NOTE, animal.getX(), animal.getY() + animal.getBbHeight() + 0.3, animal.getZ(), 1, 0.2, 0.1, 0.2, 0.5);
            cheered++;
        }
    }

    @Override
    protected SoundEvent getBarkSound() {
        return Voices.SMALL_DOG_BARK.get();
    }

    @Override
    protected float pitchScale() {
        return 1.05F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("Clip", (byte) getClip().ordinal());
        tag.putInt("CurlsIn", curlsIn);
        tag.putInt("Cheered", cheered);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_CLIP, tag.getByte("Clip"));
        curlsIn = tag.getInt("CurlsIn");
        cheered = tag.getInt("Cheered");
    }

    /** Up on its hind legs, and round and round. */
    private final class DanceGoal extends Goal {
        private int ticks;
        private int nextShow = 200;

        DanceGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isWorking() && onGround() && --nextShow <= 0;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < DANCE_TIME && isWorking();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            bark();
            setDoing(Doing.DANCING);
        }

        @Override
        public void tick() {
            ticks++;
            setYRot(getYRot() + 9.0F);
            setYBodyRot(getYRot());
            setYHeadRot(getYRot());
            if (level() instanceof ServerLevel level) {
                if (ticks % 12 == 6) {
                    level.sendParticles(ParticleTypes.NOTE, getX(), getY() + getBbHeight() + 0.4, getZ(), 1, 0.3, 0.1, 0.3, 0.8);
                }
                if (ticks == DANCE_TIME / 2) {
                    cheerUp(level);
                }
            }
        }

        @Override
        public void stop() {
            setDoing(Doing.NOTHING);
            nextShow = reducedTickDelay(DANCE_EVERY / 2 + random.nextInt(DANCE_EVERY));
        }
    }
}
