package io.github.reiko45.reikosfarming.bigcat;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A cougar, mountain lion or puma: the same shy cat by any name. You'll hear one before you see it, screaming in the night, and it
 * will have seen you long before that. It lives where it's steep, and jumps down from anywhere without a scratch.
 */
public class CougarEntity extends BigCatEntity {
    public static final List<String> COATS = List.of("tawny", "grey");
    /** How often, in ticks, one that isn't hunting screams at night, about. */
    private static final int SCREAM_INTERVAL = 2400;

    public CougarEntity(EntityType<? extends CougarEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attributes(26.0, 0.28, 7.0).add(Attributes.SAFE_FALL_DISTANCE, 16.0);
    }

    @Override
    public List<String> coats() {
        return COATS;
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
    public boolean huntsLargePrey() {
        return false;
    }

    @Override
    protected boolean keepsOutOfSight() {
        return true;
    }

    @Override
    public int getMaxFallDistance() {
        return 12;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && level().isNight() && !isBaby() && prey() == null && random.nextInt(SCREAM_INTERVAL) == 0) {
            call(BigCats.COUGAR_SCREAM.get(), 3.0F);
        }
    }

    @Override
    protected String wildCoat(ServerLevelAccessor level) {
        return random.nextInt(3) == 0 ? "grey" : "tawny";
    }

    @Nullable
    @Override
    protected SoundEvent getAwakeSound() {
        return BigCats.COUGAR_PURR.get();
    }
}
