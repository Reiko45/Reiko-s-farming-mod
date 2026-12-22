package io.github.reiko45.reikosfarming.critter;

import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * An animal small enough for a pocket, in the hand: a hamster, or a dormouse that hasn't noticed. It keeps everything about it (see
 * {@link KeptAnimal}). Use it on a block to put it down there.
 */
public class PocketPetItem extends Item {
    private final Supplier<? extends EntityType<? extends Mob>> type;

    public PocketPetItem(Supplier<? extends EntityType<? extends Mob>> type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public EntityType<? extends Mob> type() {
        return type.get();
    }

    /** The animal that {@code stack} is, not in the world yet: a new one, at {@code pos}, if there's nothing on record about it. */
    @Nullable
    public Mob make(ServerLevel level, ItemStack stack, BlockPos pos) {
        Mob pet = KeptAnimal.unpack(level, KeptAnimal.on(stack), Mob.class);
        if (pet == null || pet.getType() != type()) {
            pet = type().create(level);
            if (pet != null) {
                pet.moveTo(Vec3.atBottomCenterOf(pos));
                pet.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.MOB_SUMMONED, null);
            }
        }
        if (pet != null && stack.has(DataComponents.CUSTOM_NAME)) {
            pet.setCustomName(stack.get(DataComponents.CUSTOM_NAME));
        }
        return pet;
    }

    /** {@code pet} is down again. */
    protected void putDown(Mob pet, @Nullable Player player) {
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Direction side = context.getClickedFace();
        BlockPos clicked = context.getClickedPos();
        Level world = context.getLevel();
        BlockPos spot = world.getBlockState(clicked).getCollisionShape(world, clicked).isEmpty() ? clicked : clicked.relative(side);
        if (context.getPlayer() != null && !context.getPlayer().mayUseItemAt(spot, side, context.getItemInHand())
                || !world.getBlockState(spot).getCollisionShape(world, spot).isEmpty()) {
            return InteractionResult.PASS;
        }
        if (world instanceof ServerLevel level) {
            Mob pet = make(level, context.getItemInHand(), spot);
            if (pet == null) {
                return InteractionResult.FAIL;
            }
            Vec3 at = context.getClickLocation();
            boolean onTop = side == Direction.UP;
            // Looking back at whoever put it there.
            float turn = context.getRotation() + 180.0F;
            pet.moveTo(onTop ? at.x : spot.getX() + 0.5, onTop ? at.y : spot.getY() + 0.05, onTop ? at.z : spot.getZ() + 0.5, turn, 0.0F);
            pet.yBodyRot = turn;
            pet.yHeadRot = turn;
            pet.setPersistenceRequired();
            putDown(pet, context.getPlayer());
            level.addFreshEntity(pet);
            level.playSound(null, spot, SoundEvents.WOOL_PLACE, SoundSource.NEUTRAL, 0.5F, 1.5F);
            context.getItemInHand().consume(1, context.getPlayer());
        }
        return InteractionResult.sidedSuccess(world.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming." + BuiltInRegistries.ITEM.getKey(this).getPath() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
