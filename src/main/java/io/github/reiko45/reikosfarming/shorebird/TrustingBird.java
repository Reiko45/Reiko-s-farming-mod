package io.github.reiko45.reikosfarming.shorebird;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A bird that flies like the birds of the shore, comes in more than one kind, and takes its food from the hand, after which it trusts
 * people: the birds of the wetlands, the showy birds, and the cleanup crew.
 */
public abstract class TrustingBird extends ShoreBird {
    protected TrustingBird(EntityType<? extends TrustingBird> type, Level level) {
        super(type, level);
    }

    /** The names of the kinds it comes in, the commonest first. */
    public abstract List<String> kinds();

    /** What it eats from the hand, follows and breeds on. */
    protected abstract TagKey<Item> foodTag();

    /** Which of {@link #kinds} it is. Works on the client too. */
    public String getKind() {
        List<String> kinds = kinds();
        int id = kindId();
        return kinds.get(id >= 0 && id < kinds.size() ? id : 0);
    }

    public void setKind(String kind) {
        setKindId(Math.max(0, kinds().indexOf(kind)));
    }

    // --- Hand feeding and chicks

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(foodTag());
    }

    /** {@code player} has just fed it. Server side. */
    protected void onFed(ServerLevel level, Player player) {
    }

    /** Whether it takes food even though it has eaten. */
    protected boolean wantsMore() {
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isFood(stack)) {
            return super.mobInteract(player, hand);
        }
        ItemStack eaten = stack.copyWithCount(1);
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction()) {
            if (isBaby() || isTrusting() && !isHungry() && !wantsMore()) {
                return InteractionResult.PASS;
            }
            usePlayerItem(player, hand, stack);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (level() instanceof ServerLevel level) {
            fed();
            setTrusting(true);
            heal(2.0F);
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, eaten), getX(), getEyeY(), getZ(), 5, 0.1, 0.05, 0.1, 0.03);
            playSound(SoundEvents.PARROT_EAT, 0.8F, 0.7F);
            onFed(level, player);
        }
        return result;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        if (!(getType().create(level) instanceof TrustingBird chick)) {
            return null;
        }
        chick.setKind(otherParent instanceof TrustingBird other && random.nextBoolean() ? other.getKind() : getKind());
        chick.setTrusting(true);
        chick.setHome(getHome());
        return chick;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isBaby() ? Shorebirds.CHICK.get() : super.getAmbientSound();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(tag.getString("Kind"));
    }
}
