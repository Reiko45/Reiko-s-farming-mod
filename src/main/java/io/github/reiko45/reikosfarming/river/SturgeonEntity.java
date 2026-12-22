package io.github.reiko45.reikosfarming.river;

import io.github.reiko45.reikosfarming.fishfarm.FarmFishEntity;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A sturgeon: a great armoured fish of the cold rivers, with rows of bony plates down its back and sides and whiskers under a long snout,
 * looking the way it has since there were dinosaurs. It's kept for its roe (see {@link RiverLife}).
 *
 * <ul>
 *   <li>It grows slowly: a fry needs {@code sturgeonFryMeals} meals of Fish Food.</li>
 *   <li>A grown female goes on eating Fish Food, from the hand or from a Fish Feeder, and makes roe of it. After {@code sturgeonRoeMeals}
 *       meals she's round with it, and an empty hand strokes it out of her: she's none the worse, and starts on the next lot.</li>
 *   <li>The older she is the better it gets ({@link #roeQuality}). A golden one's, one in {@value #GOLDEN_ODDS} or born to one, is the
 *       finest there is.</li>
 * </ul>
 */
public class SturgeonEntity extends FarmFishEntity {
    private static final EntityDataAccessor<Byte> DATA_COAT = SynchedEntityData.defineId(SturgeonEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_FEMALE = SynchedEntityData.defineId(SturgeonEntity.class, EntityDataSerializers.BOOLEAN);
    /** How far on her roe is, in hundredths. */
    private static final EntityDataAccessor<Byte> DATA_ROE = SynchedEntityData.defineId(SturgeonEntity.class, EntityDataSerializers.BYTE);
    public static final int GOLDEN_ODDS = 40;
    /** How many lots of roe she has to have given for the next to be bronze, silver and gold. */
    public static final int BRONZE_AFTER = 1;
    public static final int SILVER_AFTER = 3;
    public static final int GOLD_AFTER = 6;

    /** The kinds there are: grey, olive, and now and then a golden one. */
    public enum Coat implements StringRepresentable {
        GREY, OLIVE, GOLDEN;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        static Coat byName(String name) {
            for (Coat coat : values()) {
                if (coat.getSerializedName().equals(name)) {
                    return coat;
                }
            }
            return GREY;
        }

        static Coat wild(RandomSource random) {
            return random.nextInt(GOLDEN_ODDS) == 0 ? GOLDEN : random.nextInt(3) == 0 ? OLIVE : GREY;
        }
    }

    /** Meals she's had towards her roe, and how many lots she has given. */
    private int roeMeals;
    private int clutches;

    public SturgeonEntity(EntityType<? extends SturgeonEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return FarmFishEntity.createAttributes().add(Attributes.MAX_HEALTH, 14.0).add(Attributes.ARMOR, 4.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, (byte) 0);
        builder.define(DATA_FEMALE, false);
        builder.define(DATA_ROE, (byte) 0);
    }

    /** It's not shy: it comes for its dinner. */
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new PanicGoal(this, 1.25));
        goalSelector.addGoal(2, new TemptGoal(this, 1.2, stack -> stack.is(FishFarming.FRY_FOOD), false));
        goalSelector.addGoal(4, new RandomSwimmingGoal(this, 0.8, 60));
    }

    @Override
    public int getMaxSchoolSize() {
        return 3;
    }

    // --- What it is

    public Coat getCoat() {
        return Coat.values()[Mth.clamp(entityData.get(DATA_COAT), 0, Coat.values().length - 1)];
    }

    public void setCoat(Coat coat) {
        entityData.set(DATA_COAT, (byte) coat.ordinal());
    }

    public boolean isFemale() {
        return entityData.get(DATA_FEMALE);
    }

    public void setFemale(boolean female) {
        entityData.set(DATA_FEMALE, female);
    }

    /** How full of roe she is, from 0 to 1. Works on the client too. */
    public float getRoundness() {
        return isFry() ? 0.0F : entityData.get(DATA_ROE) / 100.0F;
    }

    public boolean isRipe() {
        return isFemale() && !isFry() && roeMeals >= RiverLife.sturgeonRoeMeals();
    }

    public int roeMeals() {
        return roeMeals;
    }

    public void setRoeMeals(int meals) {
        roeMeals = Math.max(0, meals);
        entityData.set(DATA_ROE, (byte) Mth.clamp(100 * roeMeals / Math.max(1, RiverLife.sturgeonRoeMeals()), 0, 100));
    }

    public int clutches() {
        return clutches;
    }

    public void setClutches(int clutches) {
        this.clutches = clutches;
    }

    // --- Growing up, and roe

    @Override
    public int fryMeals() {
        return RiverLife.sturgeonFryMeals();
    }

    /** Fry eat to grow, and grown females to fill up with roe. */
    @Override
    public boolean wantsFishFood() {
        return super.wantsFishFood() || isFemale() && !isRipe();
    }

    @Override
    public boolean feed(int count) {
        if (isFry()) {
            return super.feed(count);
        }
        if (isFemale() && !isRipe() && count > 0) {
            setRoeMeals(roeMeals + count);
            if (isRipe() && level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.3, getZ(), 8, 0.5, 0.2, 0.5, 0.0);
            }
        }
        return false;
    }

    /** How good her next roe will be, or null if it's nothing special: the more she has given, the better, and a golden one's a step better still. */
    @Nullable
    public Quality roeQuality() {
        int step = clutches >= GOLD_AFTER ? 3 : clutches >= SILVER_AFTER ? 2 : clutches >= BRONZE_AFTER ? 1 : 0;
        if (getCoat() == Coat.GOLDEN) {
            step = Math.min(3, step + 1);
        }
        return step == 0 ? null : Quality.values()[step - 1];
    }

    /** Her roe, if she's ready to give it: she starts on the next lot. Otherwise nothing. */
    public ItemStack takeRoe() {
        if (!isRipe()) {
            return ItemStack.EMPTY;
        }
        ItemStack roe = new ItemStack(RiverLife.STURGEON_ROE.get(), 2 + random.nextInt(2));
        Quality quality = roeQuality();
        clutches++;
        setRoeMeals(0);
        return quality == null ? roe : CropQuality.withQuality(roe, quality);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player.getItemInHand(hand).isEmpty() && hand == InteractionHand.MAIN_HAND) {
            if (level() instanceof ServerLevel server) {
                ItemStack roe = takeRoe();
                if (roe.isEmpty()) {
                    player.displayClientMessage(describe(), true);
                } else {
                    server.sendParticles(ParticleTypes.BUBBLE, getX(), getY() + 0.1, getZ(), 12, 0.4, 0.1, 0.4, 0.02);
                    playSound(SoundEvents.SLIME_SQUISH_SMALL, 0.7F, 1.3F);
                    if (!player.getInventory().add(roe)) {
                        player.drop(roe, false);
                    }
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    /** What there is to say about it: a male, or a female and how her roe's coming on. */
    public Component describe() {
        String key = "entity.reikosfarming.sturgeon.";
        if (isFry()) {
            return Component.translatable(key + (isFemale() ? "female_fry" : "male_fry"), meals(), fryMeals());
        }
        return isFemale() ? Component.translatable(key + "female", roeMeals, RiverLife.sturgeonRoeMeals()) : Component.translatable(key + "male");
    }

    /** One caught full of roe isn't wasted. */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (isRipe()) {
            spawnAtLocation(new ItemStack(RiverLife.STURGEON_ROE.get()));
        }
    }

    // --- Parents

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setCoat(Coat.wild(level.getRandom()));
        setFemale(level.getRandom().nextBoolean());
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    /** Fry are the colour of one parent or the other, golden ones included. */
    @Override
    public void passOn(FarmFishEntity fry, FarmFishEntity mate, RandomSource random) {
        if (fry instanceof SturgeonEntity young && mate instanceof SturgeonEntity other && young.getCoat() != Coat.GOLDEN) {
            young.setCoat((random.nextBoolean() ? this : other).getCoat());
        }
    }

    // --- Buckets

    @Override
    protected ItemStack grownBucket() {
        return new ItemStack(RiverLife.STURGEON_BUCKET.get());
    }

    @Override
    protected ItemStack fryBucket() {
        return new ItemStack(RiverLife.STURGEON_FRY_BUCKET.get());
    }

    private void saveKind(CompoundTag tag) {
        tag.putString("Coat", getCoat().getSerializedName());
        tag.putBoolean("Female", isFemale());
        tag.putInt("RoeMeals", roeMeals);
        tag.putInt("Clutches", clutches);
    }

    private void loadKind(CompoundTag tag) {
        if (tag.contains("Coat")) {
            setCoat(Coat.byName(tag.getString("Coat")));
            setFemale(tag.getBoolean("Female"));
            setRoeMeals(tag.getInt("RoeMeals"));
            clutches = tag.getInt("Clutches");
        }
    }

    @Override
    public void saveToBucketTag(ItemStack stack) {
        super.saveToBucketTag(stack);
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA, stack, this::saveKind);
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        super.loadFromBucketTag(tag);
        loadKind(tag);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        saveKind(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        loadKind(tag);
    }

    // --- Sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.COD_AMBIENT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.COD_DEATH;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.COD_HURT;
    }

    @Override
    protected SoundEvent getFlopSound() {
        return SoundEvents.COD_FLOP;
    }
}
