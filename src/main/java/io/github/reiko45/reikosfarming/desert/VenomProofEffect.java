package io.github.reiko45.reikosfarming.desert;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/** Venom-proof, from a dose of {@link AntivenomItem Antivenom}: no poison takes hold while it lasts. */
public class VenomProofEffect extends MobEffect {
    /** A pale, milky gold. */
    public static final int COLOR = 0xE3D58A;

    public VenomProofEffect() {
        super(MobEffectCategory.BENEFICIAL, COLOR);
    }

    static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance() != null && event.getEffectInstance().is(MobEffects.POISON) && event.getEntity().hasEffect(DesertAnimals.VENOM_PROOF)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }
}
