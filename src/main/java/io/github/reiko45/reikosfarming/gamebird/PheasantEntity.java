package io.github.reiko45.reikosfarming.gamebird;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * A pheasant (see {@link GameBirds}): a long-tailed game bird of woods and field edges. A cock is gaudy, a hen mottled buff
 * brown; both burst up when flushed with a whirr, the cock with his harsh "kok-kok". Now and then a cock drops a long, barred
 * Pheasant Tail Feather.
 */
public class PheasantEntity extends GameBirdEntity {
    /** The chance a cock's moulted feather is one of his long tail feathers. */
    public static final float TAIL_FEATHER_CHANCE = 0.35F;

    /** A pheasant's plumage. */
    public enum Variant {
        /** The common pheasant: a copper cock with a green head, red wattles and a white collar; a buff hen. */
        RING_NECKED("ring_necked"),
        /** Dark, glossy green-black cocks and dark brown hens. */
        MELANISTIC("melanistic"),
        /** A golden pheasant: a scarlet cock with a golden crest and an orange cape barred with black; a barred brown hen. */
        GOLDEN("golden"),
        /** All white. */
        WHITE("white");

        private final String name;

        Variant(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Variant byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : RING_NECKED;
        }
    }

    public PheasantEntity(EntityType<? extends PheasantEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    public Variant getVariant() {
        return Variant.byId(getVariantId());
    }

    public void setVariant(Variant variant) {
        setVariantId(variant.ordinal());
    }

    @Override
    protected int variantCount() {
        return Variant.values().length;
    }

    @Override
    public String variantName(int id) {
        return Variant.byId(id).getSerializedName();
    }

    /** Ring-necked mostly; now and then a melanistic or a golden, and the odd white. */
    @Override
    protected int randomVariant(RandomSource random) {
        float roll = random.nextFloat();
        return (roll < 0.7F ? Variant.RING_NECKED : roll < 0.85F ? Variant.MELANISTIC : roll < 0.96F ? Variant.GOLDEN : Variant.WHITE)
                .ordinal();
    }

    @Override
    public Item eggItem() {
        return GameBirds.PHEASANT_EGG.get();
    }

    @Override
    protected SoundEvent callSound() {
        return GameBirds.PHEASANT_CALL.get();
    }

    @Override
    protected ItemStack moult() {
        if (isMale() && random.nextFloat() < TAIL_FEATHER_CHANCE) {
            return new ItemStack(GameBirds.PHEASANT_TAIL_FEATHER.get());
        }
        return new ItemStack(Items.FEATHER);
    }
}
