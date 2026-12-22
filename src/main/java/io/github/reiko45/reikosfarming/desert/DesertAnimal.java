package io.github.reiko45.reikosfarming.desert;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * What roadrunners, tortoises and rattlesnakes have in common: each comes in a few looks ({@link #coatNames}), by where it's met,
 * and takes after a parent. (Meerkats live in burrows, and are {@link MeerkatEntity} of their own.) See {@link DesertAnimals}.
 */
public abstract class DesertAnimal extends Animal {
    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(DesertAnimal.class, EntityDataSerializers.INT);

    protected DesertAnimal(EntityType<? extends DesertAnimal> type, Level level) {
        super(type, level);
    }

    /** The names of its looks, the first the usual one. */
    public abstract List<String> coatNames();

    /** The look of one met in the wild where it is now. */
    protected abstract int wildCoat(ServerLevelAccessor level, RandomSource random);

    public abstract TagKey<Item> food();

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, 0);
    }

    public int getCoat() {
        int coat = entityData.get(DATA_COAT);
        return coat >= 0 && coat < coatNames().size() ? coat : 0;
    }

    public void setCoat(int coat) {
        entityData.set(DATA_COAT, coat);
    }

    public String coatName() {
        return coatNames().get(getCoat());
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(food());
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        if (!(getType().create(level) instanceof DesertAnimal young)) {
            return null;
        }
        young.setCoat(otherParent instanceof DesertAnimal other && random.nextBoolean() ? other.getCoat() : getCoat());
        return young;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setCoat(wildCoat(level, level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", coatName());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(Math.max(0, coatNames().indexOf(tag.getString("Coat"))));
    }
}
