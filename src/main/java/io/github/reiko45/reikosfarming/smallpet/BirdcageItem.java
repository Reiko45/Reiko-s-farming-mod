package io.github.reiko45.reikosfarming.smallpet;

import io.github.reiko45.reikosfarming.critter.KeptAnimal;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * A Birdcage to carry about, bird and all. Use an empty one on a budgie or a canary that knows you. Sneak and use a full one on the ground
 * to let the bird out. A canary in it warns whoever's carrying it.
 */
public class BirdcageItem extends BlockItem {
    private static final String WARNED = "reikosfarming.canary_warned";
    /** How long it is before it says the same thing again, in ticks. */
    public static final int WARN_AGAIN = 600;

    public BirdcageItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** All there is to know about the bird in {@code stack}, or null. */
    @Nullable
    public static CompoundTag birdIn(ItemStack stack) {
        return stack.getItem() instanceof BirdcageItem ? KeptAnimal.on(stack) : null;
    }

    public static void putIn(ItemStack stack, @Nullable CompoundTag bird) {
        if (bird != null) {
            KeptAnimal.putOn(stack, bird, null);
        }
    }

    /** A cage with a tame bird of {@code type} in it, of {@code kind}. */
    public static ItemStack with(EntityType<? extends CageBird> type, String kind) {
        ItemStack stack = new ItemStack(SmallPets.BIRDCAGE_ITEM.get());
        CompoundTag tag = new CompoundTag();
        tag.putString("id", EntityType.getKey(type).toString());
        tag.putString("Kind", kind);
        tag.putBoolean("Trusting", true);
        putIn(stack, tag);
        return stack;
    }

    private static boolean isCanary(@Nullable CompoundTag bird) {
        return KeptAnimal.typeOf(bird) == SmallPets.CANARY.get();
    }

    // --- Catching one

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (birdIn(stack) != null) {
            return InteractionResult.PASS;
        }
        if (target.getType().is(SmallPets.PINES_IN_A_CAGE)) {
            // You've read the story.
            if (!player.level().isClientSide()) {
                player.displayClientMessage(Component.translatable("item.reikosfarming.birdcage.pines", target.getDisplayName()), true);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide());
        }
        if (!(target instanceof CageBird bird) || bird.isBaby()) {
            return InteractionResult.PASS;
        }
        if (!player.level().isClientSide()) {
            if (!bird.isTrusting()) {
                player.displayClientMessage(Component.translatable("item.reikosfarming.birdcage.wary", bird.getDisplayName()), true);
                return InteractionResult.CONSUME;
            }
            ItemStack full = new ItemStack(this);
            putIn(full, KeptAnimal.pack(bird));
            bird.discard();
            stack.consume(1, player);
            player.level().playSound(null, bird.blockPosition(), SmallPets.CAGE_DOOR.get(), SoundSource.NEUTRAL, 0.8F, 1.0F);
            if (player.getItemInHand(hand).isEmpty()) {
                player.setItemInHand(hand, full);
            } else {
                player.getInventory().placeItemBackInInventory(full);
            }
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide());
    }

    /** Sneaking: the door open, and the cage still in the hand. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        CompoundTag bird = birdIn(context.getItemInHand());
        if (player == null || !player.isSecondaryUseActive() || bird == null) {
            return super.useOn(context);
        }
        if (context.getLevel() instanceof ServerLevel level) {
            BlockPos spot = context.getClickedPos().relative(context.getClickedFace());
            CageBird out = KeptAnimal.unpack(level, bird, CageBird.class);
            if (out != null) {
                out.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, context.getRotation() + 180.0F, 0.0F);
                out.setPersistenceRequired();
                level.addFreshEntity(out);
            }
            context.getItemInHand().remove(DataComponents.ENTITY_DATA);
            level.playSound(null, spot, SmallPets.CAGE_DOOR.get(), SoundSource.NEUTRAL, 0.8F, 1.2F);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }

    // --- Down the mine with it

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        if (holder instanceof Player player && level instanceof ServerLevel server && (level.getGameTime() + player.getId()) % 20 == 0 && isCanary(birdIn(stack))) {
            warn(server, player);
        }
    }

    /** The canary {@code player} is carrying speaks up if there's anything to say, and it hasn't just said it. Returns what it feels. */
    public static CanaryEntity.Danger warn(ServerLevel level, Player player) {
        CanaryEntity.Danger danger = CanaryEntity.danger(level, player.blockPosition());
        CompoundTag data = player.getPersistentData();
        CompoundTag last = data.getCompound(WARNED);
        long now = level.getGameTime();
        if (danger == CanaryEntity.Danger.NONE) {
            data.remove(WARNED);
        } else if (last.getInt("Danger") != danger.ordinal() || now - last.getLong("At") >= WARN_AGAIN) {
            last.putInt("Danger", danger.ordinal());
            last.putLong("At", now);
            data.put(WARNED, last);
            level.playSound(null, player.blockPosition(), SmallPets.CANARY_ALARM.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
            player.displayClientMessage(Component.translatable("item.reikosfarming.birdcage.warns_" + (danger == CanaryEntity.Danger.LAVA ? "lava" : "monster"))
                    .withStyle(ChatFormatting.GOLD), true);
        }
        return danger;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag bird = birdIn(stack);
        EntityType<?> type = KeptAnimal.typeOf(bird);
        if (type != null) {
            String kind = isCanary(bird) && bird.contains("OrangeUntil") ? CanaryEntity.ORANGE : bird.getString("Kind");
            tooltip.add((kind.isEmpty() ? type.getDescription().copy()
                    : Component.translatable("item.reikosfarming.birdcage.bird", Component.translatable(type.getDescriptionId() + ".kind." + kind), type.getDescription()))
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            Tune tune = Tune.load(bird);
            if (!tune.isEmpty()) {
                tooltip.add(Component.translatable("item.reikosfarming.birdcage.tune", tune.size()).withStyle(ChatFormatting.AQUA));
            }
        }
        tooltip.add(Component.translatable("item.reikosfarming.birdcage.hint" + (type == null ? "" : isCanary(bird) ? "_canary" : "_budgie")).withStyle(ChatFormatting.GRAY));
    }
}
