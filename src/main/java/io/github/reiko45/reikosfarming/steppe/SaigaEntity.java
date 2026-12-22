package io.github.reiko45.reikosfarming.steppe;

import io.github.reiko45.reikosfarming.savanna.MigratingHerdAnimal;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A saiga: a small, sandy antelope with a great soft trunk of a nose that hangs down over its mouth. A buck has ringed horns the colour of
 * amber. See {@link Steppes}.
 *
 * <ul>
 *   <li>In the cold it wears a thick white coat, with a ruff, and it's half as big again; away from it, a thin sandy one.</li>
 *   <li>A herd never stays long. Every few days ({@code saigaMigrationDays}) it moves on, in a line, as wildebeest do.</li>
 *   <li>Two in three calves are twins ({@code saigaTwinChance}), so a herd is soon back on its feet.</li>
 *   <li>Where it grazes it treads grass seed in: {@link FeatherGrassBlock Feather Grass} comes up after it ({@code saigaSowChance}).</li>
 * </ul>
 */
public class SaigaEntity extends MigratingHerdAnimal {
    public static final List<String> COATS = List.of("saiga");
    public static final float SHY_DISTANCE = 10.0F;
    /** How big a herd grows by itself. */
    public static final int BIG_HERD = 12;
    /** How much Feather Grass there may be about before it stops sowing more, and how near, in blocks. */
    private static final int ENOUGH_GRASS = 6;
    private static final int GRASS_NEAR = 4;
    private static final EntityDataAccessor<Boolean> DATA_WINTER = SynchedEntityData.defineId(SaigaEntity.class, EntityDataSerializers.BOOLEAN);

    public SaigaEntity(EntityType<? extends SaigaEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 16.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_WINTER, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    /** Whether it has its thick white coat on. Works on the client too. */
    public boolean isInWinterCoat() {
        return entityData.get(DATA_WINTER);
    }

    public void setInWinterCoat(boolean winter) {
        entityData.set(DATA_WINTER, winter);
    }

    /** It puts on the coat for where it is. */
    public void dressForTheWeather() {
        setInWinterCoat(Yaks.climate(level(), blockPosition()) == Yaks.Climate.COLD);
    }

    /** The name of its coat's texture. */
    public String look() {
        return "saiga/" + (isBaby() ? "calf" : isInWinterCoat() ? "winter" : "summer");
    }

    @Override
    protected TagKey<Item> food() {
        return Steppes.SAIGA_FOOD;
    }

    @Override
    protected float shyDistance() {
        return SHY_DISTANCE;
    }

    @Override
    public double warnDistance() {
        return 0.0;
    }

    @Override
    public double guardDistance() {
        return 0.0;
    }

    @Override
    protected boolean charges() {
        return false;
    }

    /** One of the fastest things on four legs. */
    @Override
    protected double runSpeed() {
        return 1.95;
    }

    @Override
    protected int herdFull() {
        return BIG_HERD;
    }

    @Override
    protected int cowsPerBull() {
        return 4;
    }

    @Override
    protected int migrationDays() {
        return Steppes.saigaMigrationDays();
    }

    @Override
    protected SoundEvent moveOnCall() {
        return Steppes.SAIGA_BLEAT.get();
    }

    @Override
    public boolean canFreeze() {
        return !isInWinterCoat() && super.canFreeze();
    }

    // --- Twins

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        AgeableMob young = super.getBreedOffspring(level, partner);
        if (young instanceof SaigaEntity calf) {
            calf.setInWinterCoat(isInWinterCoat());
        }
        return young;
    }

    /** In the wild as often as not there are two. */
    @Nullable
    @Override
    public SafariAnimal bearYoung(ServerLevel level, SafariAnimal father) {
        SafariAnimal calf = super.bearYoung(level, father);
        if (calf != null && random.nextDouble() < Steppes.saigaTwinChance()) {
            super.bearYoung(level, father);
        }
        return calf;
    }

    /** And on a farm. */
    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal mate) {
        super.spawnChildFromBreeding(level, mate);
        if (mate instanceof SafariAnimal father && random.nextDouble() < Steppes.saigaTwinChance()) {
            super.bearYoung(level, father);
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setInWinterCoat(Yaks.climate(level, blockPosition()) == Yaks.Climate.COLD);
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Grass

    /** It treads a bit of grass seed in by its feet, if there isn't plenty growing there. Returns where it comes up, or null. */
    @Nullable
    public BlockPos sowGrass(ServerLevel level) {
        BlockPos at = blockPosition();
        int growing = 0;
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-GRASS_NEAR, -1, -GRASS_NEAR), at.offset(GRASS_NEAR, 1, GRASS_NEAR))) {
            if (level.getBlockState(pos).is(Steppes.FEATHER_GRASS.get()) && ++growing >= ENOUGH_GRASS) {
                return null;
            }
        }
        BlockState grass = Steppes.FEATHER_GRASS.get().defaultBlockState();
        for (int tries = 0; tries < 8; tries++) {
            BlockPos spot = at.offset(random.nextInt(3) - 1, random.nextInt(2), random.nextInt(3) - 1);
            if (level.getBlockState(spot).isAir() && level.getBlockState(spot.below()).is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)
                    && grass.canSurvive(level, spot)) {
                level.setBlock(spot, grass, Block.UPDATE_ALL);
                level.playSound(null, spot, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 0.4F, 1.2F);
                return spot;
            }
        }
        return null;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if ((tickCount + getId()) % 200 == 0) {
            dressForTheWeather();
        }
        if (isHeadDown() && (tickCount + getId()) % 40 == 0 && random.nextDouble() < Steppes.saigaSowChance() && EventHooks.canEntityGrief(level, this)) {
            sowGrass(level);
        }
    }

    // --- The rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return Steppes.SAIGA_BLEAT.get();
    }

    @Override
    protected SoundEvent getWarningSound() {
        return Steppes.SAIGA_SNORT.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return Steppes.SAIGA_SNORT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Steppes.SAIGA_SNORT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Steppes.SAIGA_SNORT.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.GOAT_STEP, 0.12F, 1.1F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("WinterCoat", isInWinterCoat());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setInWinterCoat(tag.getBoolean("WinterCoat"));
    }
}
