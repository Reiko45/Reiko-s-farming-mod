package io.github.reiko45.reikosfarming.petcat;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.voice.Voices;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A Persian: a flat face in a cloud of fur, that looks at you as if you owed it rent. Brush it with a Grooming Brush for its Cat Fluff,
 * soft enough to stuff a quilt with, every {@code catFluffTime} ticks; it purrs the whole time.
 */
public class PersianEntity extends PetCatEntity {
    private static final List<String> COATS = List.of("white", "blue", "golden");

    private long nextFluff;

    public PersianEntity(EntityType<? extends PersianEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createCatAttributes(10.0, 0.26, 2.0);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    /** Whether it has any fluff to spare. */
    public boolean isFluffy() {
        return !isBaby() && level().getGameTime() >= nextFluff;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(AnimalCare.BRUSHES) || !isTame() || isBaby()) {
            return super.mobInteract(player, hand);
        }
        if (level() instanceof ServerLevel level) {
            if (!isFluffy()) {
                player.displayClientMessage(Component.translatable("entity.reikosfarming.persian.brushed", getDisplayName()), true);
                return InteractionResult.CONSUME;
            }
            nextFluff = level.getGameTime() + PetCats.catFluffTime();
            spawnAtLocation(new ItemStack(PetCats.CAT_FLUFF.get(), 1 + random.nextInt(2)));
            held.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            playSound(Voices.CAT_PURR.get(), 1.0F, 1.0F);
            playSound(SoundEvents.BRUSH_GENERIC, 0.8F, 1.1F);
            level.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight() + 0.2, getZ(), 3, 0.25, 0.1, 0.25, 0.0);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("NextFluff", nextFluff);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        nextFluff = tag.getLong("NextFluff");
    }
}
