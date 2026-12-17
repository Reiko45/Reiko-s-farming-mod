package io.github.reiko45.reikosfarming.reindeer;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.deer.Deer;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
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
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A reindeer: a sturdy deer of the snowy north, with a pale mane hanging under its neck, a white rump, broad hooves and, on cows
 * and bulls alike, long sweeping antlers with a shovel-shaped tine over the face. It's milked like a cow (for Reindeer Milk),
 * and pulls a sled. See {@link Reindeer} for the whole of it.
 *
 * <ul>
 *   <li>Its coat is brown, grey or, now and then, white.</li>
 *   <li>It keeps to its herd ({@link HerdTogetherGoal}), and when one is hurt the whole herd round it bolts.</li>
 *   <li>A grown reindeer's antlers grow in velvet for the first part of its year, are hard for most of it, and come off at the
 *       end: two Reindeer Antlers drop, and soon the velvet starts again. While it's sick its velvet doesn't grow.</li>
 *   <li>A carrot from your hand is a treat, once a day; it follows anyone holding one.</li>
 *   <li>Cold doesn't trouble it: it never freezes in powder snow, walks over it, and is happiest where it's cold enough to
 *       snow.</li>
 *   <li>Hitched to a {@link ReindeerSledEntity Reindeer Sled}, it rides along in the traces in front of it, trotting and
 *       galloping as the sled goes.</li>
 * </ul>
 */
public class ReindeerEntity extends Cow {
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(ReindeerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ANTLERS = SynchedEntityData.defineId(ReindeerEntity.class, EntityDataSerializers.INT);
    /** What share of its year a reindeer spends bare-headed after shedding, in velvet, and in hard antler. */
    public static final double BARE_SHARE = 0.1;
    public static final double VELVET_SHARE = 0.3;
    public static final double HARD_SHARE = 0.6;
    /** How many Reindeer Antlers a reindeer drops at the end of its year. */
    public static final int ANTLERS_SHED = 2;
    /** How far round a hurt reindeer the herd bolts with it. */
    public static final double HERD_ALARM = 12.0;
    /** How much deeper a reindeer's grunt is than a fallow deer's bleat. */
    private static final float VOICE = 0.75F;

    /** Its coat. */
    public enum Variant {
        BROWN("brown"),
        GREY("grey"),
        WHITE("white");

        private final String name;

        Variant(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Variant byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : BROWN;
        }

        public static Variant byName(String name) {
            for (Variant variant : values()) {
                if (variant.name.equals(name)) {
                    return variant;
                }
            }
            return BROWN;
        }
    }

    /** What it has on its head. */
    public enum Antlers {
        /** Nothing: a calf, or a reindeer that has just shed. */
        NONE,
        /** Growing, in soft velvet. */
        VELVET,
        /** Full grown and hard. */
        HARD;

        public static Antlers byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : NONE;
        }
    }

    /** Ticks until a grown reindeer's antlers move on to the next part of its year. */
    public long antlerTime;
    /** How far it trotted last tick in a sled's traces, on the client: its legs keep pace with the sled. */
    private float stride;

    public ReindeerEntity(EntityType<? extends ReindeerEntity> type, Level level) {
        super(type, level);
        this.antlerTime = (long) (Deer.antlerYear() * BARE_SHARE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.8));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.2, stack -> stack.is(Reindeer.FOOD) || Reindeer.isTreat(stack), false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(5, new HerdTogetherGoal(this, 1.0));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, Variant.BROWN.ordinal());
        builder.define(DATA_ANTLERS, Antlers.NONE.ordinal());
    }

    /** On grass, snow, podzol or moss, wherever it's light enough. */
    public static boolean checkReindeerSpawnRules(EntityType<? extends Animal> type, ServerLevelAccessor level, MobSpawnType reason,
            BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(Reindeer.SPAWNS_ON) && isBrightEnoughToSpawn(level, pos);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Reindeer.FOOD);
    }

    /** Its thick coat keeps out the cold of powder snow. */
    @Override
    public boolean canFreeze() {
        return false;
    }

    // --- Its coat and antlers

    public Variant getVariant() {
        return Variant.byId(entityData.get(DATA_VARIANT));
    }

    public void setVariant(Variant variant) {
        entityData.set(DATA_VARIANT, variant.ordinal());
    }

    /** What it has on its head right now. */
    public Antlers getAntlers() {
        return Antlers.byId(entityData.get(DATA_ANTLERS));
    }

    public void setAntlers(Antlers antlers) {
        entityData.set(DATA_ANTLERS, antlers.ordinal());
    }

    /**
     * Moves a grown reindeer on to the next part of its year: bare to velvet, velvet to hard, and hard antlers shed (two Reindeer
     * Antlers drop) to bare again. Returns how many antlers it shed.
     */
    public int nextAntlers() {
        long year = Deer.antlerYear();
        int shed = 0;
        switch (getAntlers()) {
            case NONE -> {
                setAntlers(Antlers.VELVET);
                antlerTime = (long) (year * VELVET_SHARE);
            }
            case VELVET -> {
                setAntlers(Antlers.HARD);
                antlerTime = (long) (year * HARD_SHARE);
            }
            case HARD -> {
                setAntlers(Antlers.NONE);
                antlerTime = (long) (year * BARE_SHARE);
                ItemStack antlers = new ItemStack(Reindeer.REINDEER_ANTLER.get(), ANTLERS_SHED);
                FarmLedger.recordGoods(this, null, antlers);
                spawnAtLocation(antlers, 1.2F);
                playSound(SoundEvents.SKELETON_STEP, 1.0F, 0.6F);
                shed = ANTLERS_SHED;
            }
        }
        return shed;
    }

    // --- The herd

    /** A hurt reindeer sets the whole herd round it bolting from whoever hurt it. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide() && source.getEntity() instanceof LivingEntity attacker && attacker != this) {
            alarmHerd(attacker);
        }
        return hurt;
    }

    /** Sets every free reindeer within {@value #HERD_ALARM} blocks running from {@code attacker}. Returns how many bolted. */
    public int alarmHerd(LivingEntity attacker) {
        List<ReindeerEntity> herd = level().getEntitiesOfClass(ReindeerEntity.class, getBoundingBox().inflate(HERD_ALARM),
                other -> other != this && other.isAlive() && !other.isPassenger());
        for (ReindeerEntity other : herd) {
            other.setLastHurtByMob(attacker);
        }
        return herd.size();
    }

    // --- The sled

    /** The sled it's hitched to, if it's in one's traces. */
    @Nullable
    public ReindeerSledEntity sled() {
        return getVehicle() instanceof ReindeerSledEntity sled ? sled : null;
    }

    /** Whether it's hitched to a sled. Works on the client too. */
    public boolean isHitched() {
        return sled() != null;
    }

    /** In the traces it doesn't walk itself: the sled carries it along, and its legs keep pace (see {@link #rideTick}). */
    @Override
    protected void updateWalkAnimation(float distance) {
        if (!isHitched()) {
            super.updateWalkAnimation(distance);
        }
    }

    @Override
    public void rideTick() {
        super.rideTick();
        if (isHitched()) {
            stride = (float) Mth.length(getX() - xo, 0.0, getZ() - zo);
            // A full stride at a trot; faster still at a gallop (the renderer caps how far the legs swing).
            walkAnimation.update(Math.min(stride * 4.0F, 2.0F), 0.4F);
        }
    }

    /** How fast it's going in the traces, in blocks a tick, as of its last tick. */
    public float stride() {
        return stride;
    }

    // --- Right-clicking

    /**
     * A bucket milks it for Reindeer Milk (animal care has its say first: a sick reindeer gives no milk, a happy one creamier
     * milk). A carrot is a treat, once a day. A Reindeer Sled hitches a new sled behind it; a lead takes a hitched reindeer out
     * of its sled's traces.
     */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.BUCKET) && !isBaby()) {
            player.playSound(SoundEvents.COW_MILK, 1.0F, 1.0F);
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Reindeer.REINDEER_MILK_BUCKET.get())));
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (stack.getItem() instanceof ReindeerSledItem) {
            if (!level().isClientSide()) {
                ReindeerSledItem.hitchNew(this, player, stack);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        ReindeerSledEntity sled = sled();
        if (sled != null && stack.is(Items.LEAD)) {
            if (!level().isClientSide()) {
                sled.unhitchOnto(this, player, stack);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (Reindeer.isTreat(stack) && AnimalCare.enabled() && AnimalCare.isCaredFor(this) && !isFood(stack)) {
            if (level() instanceof ServerLevel level) {
                takeTreat(level, player, stack);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    /** A carrot from {@code player}'s hand: a treat, unless it's had one today. */
    private void takeTreat(ServerLevel level, Player player, ItemStack stack) {
        if (AnimalCare.hadATreatToday(this)) {
            player.displayClientMessage(Component.translatable("entity.reikosfarming.reindeer.had_treat", getDisplayName()), true);
            return;
        }
        stack.consume(1, player);
        AnimalCare.feed(this, AnimalCare.SNACK);
        playSound(SoundEvents.GENERIC_EAT, 1.0F, 1.0F);
        gameEvent(GameEvent.EAT, player);
        level.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight(), getZ(), 3, 0.4, 0.2, 0.4, 0.0);
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && isAlive() && !isBaby()) {
            // A sick reindeer's velvet stops growing.
            if (getAntlers() != Antlers.VELVET || !AnimalCare.isSick(this)) {
                antlerTime--;
            }
            if (antlerTime <= 0) {
                nextAntlers();
            }
        }
    }

    // --- Being born and spawned

    @Nullable
    @Override
    public ReindeerEntity getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        ReindeerEntity calf = Reindeer.ENTITY.get().create(level);
        if (calf != null) {
            Variant mine = getVariant();
            Variant theirs = otherParent instanceof ReindeerEntity other ? other.getVariant() : mine;
            // A calf takes after one parent; now and then a white one is born to coloured parents.
            calf.setVariant(random.nextInt(20) == 0 ? Variant.WHITE : random.nextBoolean() ? mine : theirs);
        }
        return calf;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        float roll = random.nextFloat();
        setVariant(roll < 0.6F ? Variant.BROWN : roll < 0.9F ? Variant.GREY : Variant.WHITE);
        // A reindeer met grown is somewhere in its year.
        long year = Deer.antlerYear();
        double into = random.nextDouble();
        if (into < BARE_SHARE) {
            setAntlers(Antlers.NONE);
            antlerTime = (long) (year * (BARE_SHARE - into)) + 1;
        } else if (into < BARE_SHARE + VELVET_SHARE) {
            setAntlers(Antlers.VELVET);
            antlerTime = (long) (year * (BARE_SHARE + VELVET_SHARE - into)) + 1;
        } else {
            setAntlers(Antlers.HARD);
            antlerTime = (long) (year * (1.0 - into)) + 1;
        }
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
        if (isBaby()) {
            setAntlers(Antlers.NONE);
            antlerTime = (long) (year * BARE_SHARE);
        }
        return data;
    }

    // --- Sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return Deer.DEER_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Deer.DEER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Deer.DEER_DEATH.get();
    }

    /** A deeper, gruntier voice than a fallow deer's; a calf's is higher. */
    @Override
    public float getVoicePitch() {
        return isBaby() ? (random.nextFloat() - random.nextFloat()) * 0.2F + 1.3F : super.getVoicePitch() * VOICE;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.GOAT_STEP, 0.15F, 0.9F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Variant", getVariant().getSerializedName());
        tag.putInt("Antlers", getAntlers().ordinal());
        tag.putLong("AntlerTime", antlerTime);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Variant")) {
            setVariant(Variant.byName(tag.getString("Variant")));
        }
        setAntlers(Antlers.byId(tag.getInt("Antlers")));
        if (tag.contains("AntlerTime")) {
            antlerTime = tag.getLong("AntlerTime");
        }
    }

    /** Whether {@code entity} is a reindeer that could be hitched to a sled: grown, alive and not in a sled already. */
    public static boolean canPull(@Nullable Entity entity) {
        return entity instanceof ReindeerEntity reindeer && reindeer.isAlive() && !reindeer.isBaby() && !reindeer.isHitched();
    }
}
