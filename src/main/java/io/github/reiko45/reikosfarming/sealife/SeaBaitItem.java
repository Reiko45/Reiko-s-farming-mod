package io.github.reiko45.reikosfarming.sealife;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Krill or chum: use it on open water to scatter a handful there (a {@link SeaBaitEntity}). Krill is also fed from the hand. */
public class SeaBaitItem extends Item {
    private final SeaBaitEntity.Kind kind;

    public SeaBaitItem(SeaBaitEntity.Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        if (hit.getType() != HitResult.Type.BLOCK || !level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) {
            return InteractionResultHolder.pass(stack);
        }
        BlockPos at = hit.getBlockPos();
        if (level instanceof ServerLevel server) {
            Vec3 top = new Vec3(hit.getLocation().x, SeaAnimal.surfaceOver(level, at) - 0.1, hit.getLocation().z);
            SeaBaitEntity.scatter(server, top, kind);
            level.playSound(null, at, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.PLAYERS, 0.4F, 1.3F);
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        stack.consume(1, player);
        player.getCooldowns().addCooldown(this, 10);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
