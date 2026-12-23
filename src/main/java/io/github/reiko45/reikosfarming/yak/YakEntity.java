package io.github.reiko45.reikosfarming.yak;

import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.voice.Voices;
import java.util.List;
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
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.common.IShearable;

/**
 * A yak: a big, shaggy, hump-shouldered cow of the cold mountains, with a long skirt of hair hanging to its knees, horns that
 * sweep out and up, and a bushy tail. It's milked like a cow (for Yak Milk) and breeds on wheat and barley.
 *
 * <ul>
 *   <li>Its coat is black, brown, pied (black and white) or, now and then, white. A yak of a breed has its breed's coat
 *       ({@link #coat}).</li>
 *   <li>Shears comb out its down for Yak Fiber in its colour ({@link #onSheared}). A shorn yak has lost its long skirt of hair
 *       until it grows back, by itself or on a feed from a trough.</li>
 *   <li>It loves salt: it follows anyone holding some, and a pinch by hand is a treat (once a day).</li>
 *   <li>Cold doesn't trouble it: it never freezes in powder snow, and it's happiest where it's cold enough to snow
 *       ({@link Yaks#climate}).</li>
 * </ul>
 */
public class YakEntity extends Cow implements IShearable {
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(YakEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SHORN = SynchedEntityData.defineId(YakEntity.class, EntityDataSerializers.BOOLEAN);
    /** The least fiber a yak gives (before animal care adds to it), and how many more it may give. */
    public static final int MIN_FIBER = 1;
    public static final int EXTRA_FIBER = 2;

    /** Its coat. */
    public enum Variant {
        BLACK("black", DyeColor.BLACK),
        BROWN("brown", DyeColor.BROWN),
        PIED("pied", DyeColor.GRAY),
        WHITE("white", null);

        private final String name;
        @Nullable
        private final DyeColor fiberColor;

        Variant(String name, @Nullable DyeColor fiberColor) {
            this.name = name;
            this.fiberColor = fiberColor;
        }

        public String getSerializedName() {
            return name;
        }

        /** The colour of the fiber a yak with this coat gives, or null for natural (cream) fiber. */
        @Nullable
        public DyeColor fiberColor() {
            return fiberColor;
        }

        public static Variant byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : BLACK;
        }

        public static Variant byName(String name) {
            for (Variant variant : values()) {
                if (variant.name.equals(name)) {
                    return variant;
                }
            }
            return BLACK;
        }
    }

    /** When a shorn yak's fiber has grown back, as a game time; 0 if it has its coat. */
    private long fiberBack;

    public YakEntity(EntityType<? extends YakEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 16.0)
                .add(Attributes.MOVEMENT_SPEED, 0.19)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.2)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.6));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.2, stack -> stack.is(Yaks.FOOD) || Yaks.isSaltLick(stack), false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, Variant.BLACK.ordinal());
        builder.define(DATA_SHORN, false);
    }

    /** Like goats: on grass, snow, stone or gravel, wherever it's light enough. */
    public static boolean checkYakSpawnRules(EntityType<? extends Animal> type, ServerLevelAccessor level, MobSpawnType reason,
            BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(Yaks.SPAWNS_ON) && isBrightEnoughToSpawn(level, pos);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Yaks.FOOD);
    }

    /** A yak's thick coat keeps out the cold of powder snow. */
    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Voices.YAK.ambient().get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Voices.YAK.hurt().get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Voices.YAK.death().get();
    }

    // --- Its coat

    public Variant getVariant() {
        return Variant.byId(entityData.get(DATA_VARIANT));
    }

    public void setVariant(Variant variant) {
        entityData.set(DATA_VARIANT, variant.ordinal());
    }

    /**
     * The coat it wears, and combs out fiber in the colour of: its breed's (a Tianzhu White is white, a Jiulong black, a Maiwa
     * pied and a Datong brown), or its own variant if it's of no breed. Works on the client too.
     */
    public Variant coat() {
        Variant breedCoat = coatOf(Breeds.breed(this));
        return breedCoat == null ? getVariant() : breedCoat;
    }

    /** The coat every yak of {@code breed} wears, or null if it isn't a yak breed. */
    @Nullable
    public static Variant coatOf(AnimalBreed breed) {
        return switch (breed) {
            case TIANZHU_WHITE -> Variant.WHITE;
            case JIULONG -> Variant.BLACK;
            case MAIWA -> Variant.PIED;
            case DATONG -> Variant.BROWN;
            default -> null;
        };
    }

    /** Whether its down has been combed out and hasn't grown back yet. Works on the client too. */
    public boolean isShorn() {
        return entityData.get(DATA_SHORN);
    }

    /** Whether it can be shorn now: grown, healthy and in its full coat. */
    public boolean readyForShearing() {
        return isAlive() && !isBaby() && !isShorn() && !AnimalCare.isSick(this);
    }

    /** Ticks until a shorn yak's coat grows back by itself, or 0 if it has it. */
    public long ticksUntilFiber() {
        return isShorn() && fiberBack != 0L ? Math.max(0L, fiberBack - level().getGameTime()) : 0L;
    }

    /** Gives a shorn yak its coat back, as grazing from a trough does. */
    public void regrowFiber() {
        entityData.set(DATA_SHORN, false);
        fiberBack = 0L;
    }

    @Override
    public boolean isShearable(@Nullable Player player, ItemStack item, Level level, BlockPos pos) {
        return readyForShearing();
    }

    /**
     * Combs the down out of its coat, by {@code player} (null for a Shearing Station), for one to three Yak Fiber in its colour
     * (more from a happy yak, and one more from a Tianzhu White). On the client, or if it can't be shorn, it changes nothing and gives nothing.
     */
    @Override
    public List<ItemStack> onSheared(@Nullable Player player, ItemStack item, Level level, BlockPos pos) {
        if (level.isClientSide() || !readyForShearing()) {
            return List.of();
        }
        int count = MIN_FIBER + random.nextInt(EXTRA_FIBER + 1) + AnimalCare.extraWool(this) + Breeds.extraFiber(this);
        ItemStack fiber = Yaks.fiberFrom(coat(), count);
        entityData.set(DATA_SHORN, true);
        fiberBack = level.getGameTime() + Yaks.fiberRegrowTime();
        level.playSound(null, this, SoundEvents.SHEEP_SHEAR, player == null ? SoundSource.BLOCKS : SoundSource.PLAYERS, 1.0F, 0.8F);
        FarmLedger.recordGoods(this, player, fiber);
        return List.of(fiber);
    }

    // --- Right-clicking

    /**
     * A bucket milks it for Yak Milk (animal care has its say first: a sick yak gives no milk, a happy one creamier milk). Salt
     * is a treat, once a day. Shears on a yak that's shorn, or poorly, say so; otherwise they shear it (through
     * {@link IShearable}).
     */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.BUCKET) && !isBaby()) {
            player.playSound(SoundEvents.COW_MILK, 1.0F, 0.8F);
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Yaks.YAK_MILK_BUCKET.get())));
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (Yaks.isSaltLick(stack) && AnimalCare.enabled() && AnimalCare.isCaredFor(this)) {
            if (level() instanceof ServerLevel level) {
                lickSalt(level, player, stack);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (Shearing.isShears(stack) && !isBaby() && !readyForShearing()) {
            if (!level().isClientSide()) {
                if (AnimalCare.isSick(this)) {
                    player.displayClientMessage(Component.translatable("care.reikosfarming.no_fiber", getDisplayName()), true);
                } else {
                    String wait = StringUtil.formatTickDuration((int) Math.min(Integer.MAX_VALUE, ticksUntilFiber()),
                            level().tickRateManager().tickrate());
                    player.displayClientMessage(Component.translatable("entity.reikosfarming.yak.shorn", wait), true);
                }
            }
            return InteractionResult.CONSUME;
        }
        return super.mobInteract(player, hand);
    }

    /** A pinch of salt from {@code player}'s hand: a treat, unless it's had one today. */
    private void lickSalt(ServerLevel level, Player player, ItemStack stack) {
        if (AnimalCare.hadATreatToday(this)) {
            player.displayClientMessage(Component.translatable("entity.reikosfarming.yak.had_salt", getDisplayName()), true);
            return;
        }
        stack.consume(1, player);
        AnimalCare.feed(this, 0.0F);
        playSound(SoundEvents.GENERIC_EAT, 1.0F, 0.8F);
        gameEvent(GameEvent.EAT, player);
        level.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight(), getZ(), 3, 0.4, 0.2, 0.4, 0.0);
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && isShorn() && fiberBack != 0L && level().getGameTime() >= fiberBack) {
            regrowFiber();
        }
    }

    // --- Being born and spawned

    @Nullable
    @Override
    public YakEntity getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        YakEntity calf = Yaks.ENTITY.get().create(level);
        if (calf != null) {
            Variant mine = coat();
            Variant theirs = otherParent instanceof YakEntity other ? other.coat() : mine;
            // A calf takes after one parent; now and then parents of two colours have a pied one.
            calf.setVariant(mine != theirs && random.nextInt(4) == 0 ? Variant.PIED : random.nextBoolean() ? mine : theirs);
        }
        return calf;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        float roll = random.nextFloat();
        setVariant(roll < 0.5F ? Variant.BLACK : roll < 0.75F ? Variant.BROWN : roll < 0.92F ? Variant.PIED : Variant.WHITE);
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Variant", getVariant().getSerializedName());
        tag.putBoolean("Shorn", isShorn());
        if (fiberBack != 0L) {
            tag.putLong("FiberBack", fiberBack);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Variant")) {
            setVariant(Variant.byName(tag.getString("Variant")));
        }
        entityData.set(DATA_SHORN, tag.getBoolean("Shorn"));
        fiberBack = tag.getLong("FiberBack");
    }
}
