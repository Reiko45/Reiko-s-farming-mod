package io.github.reiko45.reikosfarming.kelpcoast;

import io.github.reiko45.reikosfarming.reef.ReefLife;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;

/**
 * A cuttlefish: a body like a cushion with a skirt rippling all round it, and eight arms held together before its face (see
 * {@link KelpCoast}). No animal changes colour faster.
 *
 * <ul>
 *   <li>It turns the colour of whatever it's hovering over; or, once it trusts you, of the dye or the block you hold up to it.</li>
 *   <li>Hungry, it sends dark bands running over itself till a fish can't look away, then shoots out two long tentacles
 *       ({@link HypnotizeGoal}).</li>
 *   <li>Hurt, it leaves a cloud of ink behind, like an octopus. One that trusts you fills a Glass Bottle with sepia once in
 *       {@code sepiaTime} ticks.</li>
 * </ul>
 */
public class CuttlefishEntity extends SeaAnimal implements Bucketable {
    /** How long it takes a fish to be hypnotized, and how long the strike is, in ticks. */
    public static final int TRANCE_TIME = 50;
    public static final int STRIKE_TIME = 10;
    /** How close it comes before it starts, in blocks. */
    public static final double STRIKE_RANGE = 2.4;
    /** How far off it sees what you're holding, in blocks. */
    public static final double SHOW_RANGE = 6.0;
    /** The colour of one that's cross, and one that isn't over anything. */
    public static final int CROSS = 0x3B2620;
    public static final int PLAIN = 0xC9A27C;
    /** As it's painted. */
    public static final int OWN = 0xFFFFFF;

    private static final EntityDataAccessor<Integer> DATA_COLOUR = SynchedEntityData.defineId(CuttlefishEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(CuttlefishEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_FROM_BUCKET = SynchedEntityData.defineId(CuttlefishEntity.class, EntityDataSerializers.BOOLEAN);

    /** The kinds there are, and how big they are against a common one. */
    public enum Kind implements StringRepresentable {
        /** The one most seas have, striped like a zebra when it's left alone. */
        COMMON(1.0F),
        /** The biggest there is, from cold seas, with frills on its skin. */
        GIANT(1.45F),
        /** Tiny, purple, yellow and red, and it never hides: it's poisonous. */
        FLAMBOYANT(0.6F);

        private final float size;

        Kind(float size) {
            this.size = size;
        }

        public float size() {
            return size;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        static Kind byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : COMMON;
        }

        static Kind byName(String name) {
            for (Kind kind : values()) {
                if (kind.getSerializedName().equals(name)) {
                    return kind;
                }
            }
            return COMMON;
        }

        static Kind wild(Holder<Biome> biome, RandomSource random) {
            int pick = random.nextInt(10);
            if (biome.is(ReefLife.WARM_WATERS)) {
                return pick < 4 ? FLAMBOYANT : COMMON;
            }
            return pick < 4 ? GIANT : COMMON;
        }
    }

    /** What it's doing: nothing in particular, making a fish's head spin, striking, or shooting off backwards. */
    public enum Action {
        NONE, HYPNOTIZING, STRIKING, JETTING
    }

    private int crossTicks;
    /** The game time it's had its ink back by. */
    private long inkBack = NEVER;
    /** Not saved. */
    private int catches;

    /** Client side: the colour it is just now, on its way to the one it means to be. */
    private float red = -1.0F;
    private float green;
    private float blue;

    public CuttlefishEntity(EntityType<? extends CuttlefishEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.08)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FleeGoal() {
            @Override
            public void start() {
                super.start();
                setAction(Action.JETTING);
            }

            @Override
            public void stop() {
                if (getAction() == Action.JETTING) {
                    setAction(Action.NONE);
                }
            }
        });
        goalSelector.addGoal(1, new BreedGoal(this, 1.2));
        goalSelector.addGoal(2, new HypnotizeGoal());
        goalSelector.addGoal(3, new CruiseGoal(70) {
            /** Close over the bottom, so it has something to match. */
            @Nullable
            @Override
            protected Vec3 pick() {
                Vec3 spot = pickSpot(getYRot(), 120.0F, 2.0, 7.0);
                if (spot == null || random.nextInt(5) == 0) {
                    return spot;
                }
                BlockPos at = BlockPos.containing(spot);
                int deep = waterUnder(level(), at, 48);
                return deep == 0 ? spot : new Vec3(spot.x, at.getY() - deep + 1.35, spot.z);
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COLOUR, PLAIN);
        builder.define(DATA_KIND, (byte) 0);
        builder.define(DATA_FROM_BUCKET, false);
    }

    // --- What it is and what it's doing

    public Kind getKind() {
        return Kind.byId(entityData.get(DATA_KIND));
    }

    public void setKind(Kind kind) {
        entityData.set(DATA_KIND, (byte) kind.ordinal());
        var scale = getAttribute(Attributes.SCALE);
        if (scale != null) {
            scale.setBaseValue(kind.size());
        }
    }

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    private void setAction(Action action) {
        setActionId(action.ordinal());
    }

    public int catches() {
        return catches;
    }

    @Override
    protected float turnRate() {
        return 10.0F;
    }

    @Override
    protected int hungerTime() {
        return 3600;
    }

    @Override
    protected int shallowest() {
        return 1;
    }

    @Override
    protected int deepest() {
        return 40;
    }

    @Override
    protected boolean isPrey(Entity prey) {
        return Shores.isWildFish(prey) && prey.getBbWidth() < 0.8F;
    }

    // --- Its colour

    /** The colour it means to be, or {@link #OWN} as it's painted. */
    public int getColour() {
        return entityData.get(DATA_COLOUR);
    }

    /** What it means to be: cross, in its own bright colours, what somebody's holding up to it, or what it's hovering over. */
    private int wantedColour() {
        if (crossTicks > 0) {
            return CROSS;
        }
        if (isTrusting()) {
            Player friend = level().getNearestPlayer(this, SHOW_RANGE);
            if (friend != null) {
                for (InteractionHand hand : InteractionHand.values()) {
                    int shown = colourOf(friend.getItemInHand(hand));
                    if (shown >= 0) {
                        return shown;
                    }
                }
            }
        }
        return getKind() == Kind.FLAMBOYANT ? OWN : colourOfPlace();
    }

    /** The colour of the dye or the block in {@code stack}, or -1 if it's neither. */
    public static int colourOf(ItemStack stack) {
        if (stack.getItem() instanceof DyeItem dye) {
            return dye.getDyeColor().getTextureDiffuseColor() & 0xFFFFFF;
        }
        if (stack.getItem() instanceof BlockItem block) {
            MapColor colour = block.getBlock().defaultMapColor();
            return colour == MapColor.NONE ? -1 : colour.col;
        }
        return -1;
    }

    /** The colour of what's under it, or {@link #PLAIN} in open water. */
    public int colourOfPlace() {
        BlockPos at = blockPosition();
        for (int down = 0; down < 5; down++) {
            BlockPos below = at.below(down);
            BlockState state = level().getBlockState(below);
            if (state.getFluidState().isEmpty() || !state.getCollisionShape(level(), below).isEmpty()) {
                MapColor colour = state.getMapColor(level(), below);
                return colour == MapColor.NONE || colour == MapColor.WATER ? PLAIN : colour.col;
            }
        }
        return PLAIN;
    }

    /** The colour to draw it in, as it fades from one to the next. Client side. */
    public int getTint() {
        return red < 0.0F ? 0xFF000000 | getColour() : FastColor.ARGB32.color(255, (int) red, (int) green, (int) blue);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            int to = getColour();
            float pace = red < 0.0F ? 1.0F : 0.2F;
            red = Mth.lerp(pace, Math.max(0.0F, red), FastColor.ARGB32.red(to));
            green = Mth.lerp(pace, green, FastColor.ARGB32.green(to));
            blue = Mth.lerp(pace, blue, FastColor.ARGB32.blue(to));
            return;
        }
        if (crossTicks > 0) {
            crossTicks--;
        }
        if (tickCount % 5 == 0) {
            entityData.set(DATA_COLOUR, wantedColour());
        }
    }

    // --- Ink

    /** Whether it has ink to spare for a bottle. */
    public boolean hasInk() {
        return inkBack == NEVER || level().getGameTime() >= inkBack;
    }

    /** A cloud of ink about its own size: whoever's in it can't see a thing for a while. */
    public void ink() {
        crossTicks = 60;
        playSound(SoundEvents.SQUID_SQUIRT, 1.0F, 1.0F);
        spray(ParticleTypes.SQUID_INK, position().add(0.0, getBbHeight() * 0.5, 0.0), 40, 0.5, 0.4, 0.05);
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(2.5), one -> !one.isCreative() && !one.isSpectator())) {
            if (ReefLife.inkBlinds()) {
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60), this);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && isInWater() && !level().isClientSide() && source.getEntity() instanceof LivingEntity by) {
            if (by instanceof Player) {
                setTrusting(false);
            }
            ink();
            if (getKind() == Kind.FLAMBOYANT && source.getDirectEntity() == by) {
                by.addEffect(new MobEffectInstance(MobEffects.POISON, 100), this);
            }
            Vec3 away = position().subtract(by.position()).normalize();
            setDeltaMovement(away.x * 0.6, 0.15, away.z * 0.6);
            hasImpulse = true;
        }
        return hurt;
    }

    // --- From the hand

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ReefLife.OCTOPUS_FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.GLASS_BOTTLE) && isTrusting() && !isBaby() && hasInk()) {
            if (!level().isClientSide()) {
                inkBack = level().getGameTime() + KelpCoast.sepiaTime();
                playSound(SoundEvents.SQUID_SQUIRT, 0.6F, 1.4F);
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(KelpCoast.SEPIA.get())));
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        var scooped = Bucketable.bucketMobPickup(player, hand, this);
        if (scooped.isPresent()) {
            return scooped.get();
        }
        if (!isFood(stack)) {
            return super.mobInteract(player, hand);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction()) {
            if (isTrusting() && !isHungry() && getHealth() >= getMaxHealth()) {
                return InteractionResult.PASS;
            }
            usePlayerItem(player, hand, stack);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!level().isClientSide()) {
            fed();
            heal(3.0F);
            setTrusting(true);
            playSound(SoundEvents.SQUID_AMBIENT, 0.7F, 1.6F);
        }
        return result;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        CuttlefishEntity little = KelpCoast.CUTTLEFISH.get().create(level);
        if (little != null) {
            little.setTrusting(true);
            little.setKind(otherParent instanceof CuttlefishEntity other && random.nextBoolean() ? other.getKind() : getKind());
        }
        return little;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        if (spawnType != MobSpawnType.BREEDING && spawnType != MobSpawnType.BUCKET) {
            setKind(Kind.wild(level.getBiome(blockPosition()), level.getRandom()));
        }
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Buckets

    @Override
    public boolean fromBucket() {
        return entityData.get(DATA_FROM_BUCKET);
    }

    @Override
    public void setFromBucket(boolean fromBucket) {
        entityData.set(DATA_FROM_BUCKET, fromBucket);
    }

    @Override
    public void saveToBucketTag(ItemStack stack) {
        Bucketable.saveDefaultDataToBucketTag(this, stack);
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA, stack, tag -> {
            tag.putString("Kind", getKind().getSerializedName());
            tag.putInt("Age", getAge());
            tag.putBoolean("Trusting", isTrusting());
        });
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        Bucketable.loadDefaultDataFromBucketTag(this, tag);
        if (tag.contains("Kind")) {
            setKind(Kind.byName(tag.getString("Kind")));
        }
        setAge(tag.getInt("Age"));
        setTrusting(tag.getBoolean("Trusting"));
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(KelpCoast.CUTTLEFISH_BUCKET.get());
    }

    @Override
    public SoundEvent getPickupSound() {
        return SoundEvents.BUCKET_FILL_FISH;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return super.requiresCustomPersistence() || fromBucket();
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return super.removeWhenFarAway(distanceToClosestPlayer) && !fromBucket();
    }

    // --- Sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SQUID_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SQUID_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SQUID_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 0.3F;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind().getSerializedName());
        tag.putBoolean("FromBucket", fromBucket());
        if (inkBack != NEVER) {
            tag.putLong("InkBack", inkBack);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.byName(tag.getString("Kind")));
        setFromBucket(tag.getBoolean("FromBucket"));
        inkBack = tag.contains("InkBack") ? tag.getLong("InkBack") : NEVER;
    }

    // --- Goals

    /** It drifts up to a fish, and lets band after band of shadow run over it, till the fish forgets to swim away. Then it strikes. */
    private final class HypnotizeGoal extends Goal {
        @Nullable
        private Entity prey;
        private int ticks;
        private int trance;

        HypnotizeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || !isInWater() || !isHungry() || (tickCount + getId()) % 20 > 1) {
                return false;
            }
            prey = null;
            for (Entity one : level().getEntities(CuttlefishEntity.this, getBoundingBox().inflate(12.0, 6.0, 12.0), CuttlefishEntity.this::isPrey)) {
                if ((prey == null || one.distanceToSqr(CuttlefishEntity.this) < prey.distanceToSqr(CuttlefishEntity.this)) && isClearTo(one.position())) {
                    prey = one;
                }
            }
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && ticks < 500 && isInWater() && isPrey(prey);
        }

        @Override
        public void start() {
            ticks = 0;
            trance = 0;
        }

        @Override
        public void stop() {
            prey = null;
            if (getAction() == Action.HYPNOTIZING || getAction() == Action.STRIKING) {
                setAction(Action.NONE);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (prey == null) {
                return;
            }
            ticks++;
            Vec3 to = prey.position().add(0.0, (prey.getBbHeight() - getBbHeight()) / 2.0, 0.0);
            if (trance == 0 && position().distanceTo(to) > STRIKE_RANGE) {
                swimTo(to, 1.8);
                return;
            }
            trance++;
            Vec3 way = to.subtract(position());
            setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F, 12.0F));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
            prey.setDeltaMovement(Vec3.ZERO);
            if (prey instanceof Mob mob) {
                mob.getNavigation().stop();
            }
            if (trance < TRANCE_TIME) {
                if (getAction() != Action.HYPNOTIZING) {
                    setAction(Action.HYPNOTIZING);
                }
                return;
            }
            if (getAction() != Action.STRIKING) {
                setAction(Action.STRIKING);
                playSound(KelpCoast.CUTTLEFISH_STRIKE.get(), 0.7F, 1.0F);
            }
            if (trance >= TRANCE_TIME + STRIKE_TIME) {
                spray(ParticleTypes.BUBBLE, prey.position(), 10, 0.2, 0.2, 0.08);
                prey.discard();
                prey = null;
                catches++;
                fed();
                heal(4.0F);
            }
        }
    }
}
