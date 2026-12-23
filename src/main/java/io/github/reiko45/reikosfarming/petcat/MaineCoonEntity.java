package io.github.reiko45.reikosfarming.petcat;

import io.github.reiko45.reikosfarming.voice.Voices;
import java.util.List;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/**
 * A Maine Coon: the biggest house cat there is, with a lion's ruff, lynx tufts on its ears and a tail like a feather duster. Born for the
 * barn: no mouse moves in within {@code maineCoonGuardRadius} blocks of one, twice as far as other cats see to.
 */
public class MaineCoonEntity extends PetCatEntity {
    private static final List<String> COATS = List.of("brown_tabby", "silver_tabby", "red_tabby");

    public MaineCoonEntity(EntityType<? extends MaineCoonEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createCatAttributes(18.0, 0.3, 5.0);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    /** It chirps and trills, and deep down. */
    @Override
    protected SoundEvent getMeowSound() {
        return Voices.MAINE_COON_AMBIENT.get();
    }
}
