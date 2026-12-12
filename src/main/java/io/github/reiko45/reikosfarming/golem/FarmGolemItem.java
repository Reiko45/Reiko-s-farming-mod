package io.github.reiko45.reikosfarming.golem;

import io.github.reiko45.reikosfarming.Config;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * A Farm Golem, ready to set down: right-click the ground and it stands up there, and makes that spot its home. One that
 * was picked up keeps its basket and its name, and shows what's in the basket in the tooltip.
 */
public class FarmGolemItem extends Item {
    /** How many kinds of thing the tooltip lists before "and N more". */
    private static final int TOOLTIP_LINES = 4;

    public FarmGolemItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = context.getClickedPos();
        if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
            pos = pos.relative(context.getClickedFace()); // stand on the block clicked, not in it
        }
        Vec3 at = Vec3.atBottomCenterOf(pos);
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        FarmGolemEntity golem = FarmGolems.ENTITY.get().create(level);
        if (golem == null) {
            return InteractionResult.FAIL;
        }
        // Facing the player who set it down.
        float yaw = player != null ? player.getYRot() + 180.0F : 0.0F;
        golem.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        golem.setYHeadRot(yaw);
        golem.setYBodyRot(yaw);
        if (!level.noCollision(golem, golem.getBoundingBox())) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("golem.reikosfarming.no_room", stack.getHoverName()), true);
            }
            return InteractionResult.FAIL;
        }
        golem.setHome(pos);
        golem.loadFromItem(stack);
        level.addFreshEntity(golem);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GRASS_PLACE, SoundSource.NEUTRAL, 1.0F, 0.8F);
        level.gameEvent(player, GameEvent.ENTITY_PLACE, at);
        ((ServerLevel) level).sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, at.y + 1.0, at.z,
                8, 0.3, 0.5, 0.3, 0.0);
        if (player != null) {
            player.displayClientMessage(Component.translatable("golem.reikosfarming.placed", golem.getDisplayName(),
                    FarmGolemEntity.fieldRadius(), FarmGolemEntity.STORAGE_REACH), true);
        }
        stack.consume(1, player);
        return InteractionResult.CONSUME;
    }

    /** A golem with a full basket doesn't go inside other containers (a shulker box, a bundle). */
    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ItemContainerContents contents = stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        int shown = 0;
        int more = 0;
        for (ItemStack held : contents.nonEmptyItems()) {
            if (shown < TOOLTIP_LINES) {
                tooltip.add(Component.translatable("item.reikosfarming.attachment.holds", held.getHoverName(), held.getCount())
                        .withStyle(ChatFormatting.GRAY));
                shown++;
            } else {
                more++;
            }
        }
        if (more > 0) {
            tooltip.add(Component.translatable("item.reikosfarming.attachment.more", more).withStyle(ChatFormatting.GRAY));
        }
        int radius = Config.SPEC.isLoaded() ? FarmGolemEntity.fieldRadius() : Config.FARM_GOLEM_RADIUS.getDefault();
        tooltip.add(Component.translatable(getDescriptionId() + ".hint", radius * 2 + 1, FarmGolemEntity.STORAGE_REACH)
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
