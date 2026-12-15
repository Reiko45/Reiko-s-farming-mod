package io.github.reiko45.reikosfarming.harvestdecor;

import io.github.reiko45.reikosfarming.ReikosFarming;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Carving a pumpkin: what can be carved, what it starts as, and the carving itself, sent from the carving screen.
 *
 * <p>A plain pumpkin starts with no face; the game's own carved pumpkin and jack o'lantern start with their face
 * ({@link PumpkinFace#CLASSIC}), lit or not; a Carved Pumpkin with the face already cut in it. Carving only ever cuts more away.
 */
public final class PumpkinCarving {
    /** How far from a pumpkin a player can be and still carve it. */
    private static final double REACH = 6.0;

    private PumpkinCarving() {
    }

    /** Whether {@code state} is a pumpkin the knife can carve. */
    public static boolean isCarvable(BlockState state) {
        return state.is(Blocks.PUMPKIN) || state.is(Blocks.CARVED_PUMPKIN) || state.is(Blocks.JACK_O_LANTERN)
                || state.getBlock() instanceof CarvedPumpkinBlock;
    }

    /** The face already cut in the pumpkin at {@code pos}, which carving it again starts from. */
    public static Carving existing(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.CARVED_PUMPKIN) || state.is(Blocks.JACK_O_LANTERN)) {
            return PumpkinFace.CLASSIC.carving();
        }
        return level.getBlockEntity(pos) instanceof CarvedPumpkinBlockEntity pumpkin ? pumpkin.carving() : Carving.EMPTY;
    }

    /**
     * The side a carving goes on: the face a carved pumpkin already has, or for a plain one the side that was clicked (towards the
     * player, if it was the top or bottom).
     */
    public static Direction faceFor(BlockState state, Direction clicked, Direction playerFacing) {
        if (state.hasProperty(HorizontalDirectionalBlock.FACING) && !state.is(Blocks.PUMPKIN)) {
            return state.getValue(HorizontalDirectionalBlock.FACING);
        }
        return clicked.getAxis() == Direction.Axis.Y ? playerFacing.getOpposite() : clicked;
    }

    /** The hand {@code player} holds a Carving Knife in, or null. */
    @Nullable
    public static InteractionHand knifeHand(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (player.getItemInHand(hand).getItem() instanceof CarvingKnifeItem) {
                return hand;
            }
        }
        return null;
    }

    /**
     * Carves {@code carving} into the pumpkin at {@code pos} for {@code player}, on side {@code face} (for a plain pumpkin). The
     * cuts already in it stay cut. The knife wears a little, and a plain pumpkin gives up its seeds. Returns whether it carved.
     */
    public static boolean carve(Player player, BlockPos pos, Direction face, Carving carving) {
        Level level = player.level();
        InteractionHand hand = knifeHand(player);
        BlockState state = level.getBlockState(pos);
        if (hand == null || !isCarvable(state) || face.getAxis() == Direction.Axis.Y
                || player.distanceToSqr(pos.getCenter()) > REACH * REACH) {
            return false;
        }
        Carving before = existing(level, pos);
        Carving after = before.plus(carving);
        if (after.equals(before)) {
            return false;
        }
        boolean fresh = state.is(Blocks.PUMPKIN);
        if (!(state.getBlock() instanceof CarvedPumpkinBlock)) {
            PumpkinLight light = state.is(Blocks.JACK_O_LANTERN) ? PumpkinLight.FLAME : PumpkinLight.NONE;
            Direction facing = fresh ? face : state.getValue(HorizontalDirectionalBlock.FACING);
            level.setBlock(pos, HarvestDecor.CARVED_PUMPKIN.get().defaultBlockState()
                    .setValue(CarvedPumpkinBlock.FACING, facing).setValue(CarvedPumpkinBlock.LIGHT, light), Block.UPDATE_ALL);
        }
        if (!(level.getBlockEntity(pos) instanceof CarvedPumpkinBlockEntity pumpkin)) {
            return false;
        }
        pumpkin.setCarving(after);
        level.playSound(null, pos, SoundEvents.PUMPKIN_CARVE, SoundSource.BLOCKS, 1.0F, 1.0F);
        if (fresh) {
            // The seeds scooped out, as when shears carve one.
            ItemEntity seeds = new ItemEntity(level, pos.getX() + 0.5 + face.getStepX() * 0.65, pos.getY() + 0.1,
                    pos.getZ() + 0.5 + face.getStepZ() * 0.65, new ItemStack(Items.PUMPKIN_SEEDS, 4));
            seeds.setDeltaMovement(0.05 * face.getStepX() + level.random.nextDouble() * 0.02, 0.05,
                    0.05 * face.getStepZ() + level.random.nextDouble() * 0.02);
            level.addFreshEntity(seeds);
        }
        ItemStack knife = player.getItemInHand(hand);
        player.awardStat(Stats.ITEM_USED.get(knife.getItem()));
        knife.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        level.gameEvent(player, GameEvent.SHEAR, pos);
        return true;
    }

    // --- The packet the carving screen sends

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(Carve.TYPE, Carve.STREAM_CODEC, Carve::handle);
    }

    /** Client to server: the cuts made in the carving screen. */
    public record Carve(BlockPos pos, Direction face, Carving carving) implements CustomPacketPayload {
        public static final Type<Carve> TYPE = new Type<>(ReikosFarming.id("carve_pumpkin"));

        public static final StreamCodec<RegistryFriendlyByteBuf, Carve> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Carve::pos,
                Direction.STREAM_CODEC, Carve::face,
                Carving.STREAM_CODEC.cast(), Carve::carving,
                Carve::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        private static void handle(Carve payload, IPayloadContext context) {
            carve(context.player(), payload.pos(), payload.face(), payload.carving());
        }
    }
}
