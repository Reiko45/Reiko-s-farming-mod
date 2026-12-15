package io.github.reiko45.reikosfarming.grazing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Grazing Plan: a board with a sketch of the paddocks on it. Right-click a Pasture Gate with it to put the gate in the
 * plan (or take it out again), up to {@value #MAX_GATES} gates. Right-click with it to see every paddock behind those gates,
 * how much grass each has, which the herd is on and for how long, and which to move the herd to next: the one with the most
 * grass that's had the longest rest. Sneak and right-click to start a new plan.
 */
public class GrazingPlanItem extends Item {
    /** The most gates one plan keeps. */
    public static final int MAX_GATES = 8;

    public GrazingPlanItem(Properties properties) {
        super(properties);
    }

    /** The gates in the plan {@code stack}. */
    public static List<GlobalPos> gates(ItemStack stack) {
        return stack.getOrDefault(RotationalGrazing.PLAN_GATES.get(), List.of());
    }

    /** Puts the gate at {@code gate} in the plan, or takes it out if it's in already. Returns whether it's in the plan now. */
    public static boolean toggle(ItemStack stack, GlobalPos gate) {
        List<GlobalPos> gates = new ArrayList<>(gates(stack));
        boolean added;
        if (gates.remove(gate)) {
            added = false;
        } else if (gates.size() < MAX_GATES) {
            gates.add(gate);
            added = true;
        } else {
            return false;
        }
        stack.set(RotationalGrazing.PLAN_GATES.get(), List.copyOf(gates));
        return added;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!(level.getBlockState(pos).getBlock() instanceof PastureGateBlock)) {
            return InteractionResult.PASS;
        }
        Player player = context.getPlayer();
        if (!level.isClientSide()) {
            ItemStack stack = context.getItemInHand();
            GlobalPos gate = GlobalPos.of(level.dimension(), pos.immutable());
            boolean wasIn = gates(stack).contains(gate);
            boolean nowIn = toggle(stack, gate);
            String key = "item.reikosfarming.grazing_plan." + (nowIn ? "added" : wasIn ? "removed" : "full");
            if (player != null) {
                player.displayClientMessage(Component.translatable(key, pos.getX(), pos.getY(), pos.getZ(), gates(stack).size(), MAX_GATES), true);
            }
            level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            if (player.isSecondaryUseActive()) {
                stack.remove(RotationalGrazing.PLAN_GATES.get());
                player.displayClientMessage(Component.translatable("item.reikosfarming.grazing_plan.cleared"), true);
            } else {
                for (Component line : plan(server, gates(stack))) {
                    player.sendSystemMessage(line);
                }
            }
            level.playSound(null, player, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** One paddock in a plan: its number, the gate it was found from and on which side, a look over it, and its timers. */
    public record Entry(int number, BlockPos gate, Direction side, Paddock.Survey survey, @Nullable PastureData.Record record) {
        public int animals() {
            return (int) survey.grazers().stream().filter(animal -> !animal.isBaby()).count();
        }

        public long rested() {
            return record == null ? 0L : record.resting;
        }

        /** Whether its herd should be moved on: it's grazed bare, or they've grazed it long enough to get worms. */
        public boolean needsMoving() {
            return animals() > 0 && (survey.condition() == Paddock.Condition.BARE
                    || record != null && record.grazing > RotationalGrazing.wormTime());
        }
    }

    /** Every paddock behind the gates in a plan, each once, numbered in the order the gates were added. */
    public static List<Entry> paddocks(ServerLevel level, List<GlobalPos> gates) {
        List<Entry> entries = new ArrayList<>();
        List<Long> seen = new ArrayList<>();
        PastureData data = PastureData.get(level);
        for (GlobalPos gate : gates) {
            if (!gate.dimension().equals(level.dimension()) || !level.isLoaded(gate.pos())) {
                continue;
            }
            BlockState state = level.getBlockState(gate.pos());
            if (!(state.getBlock() instanceof PastureGateBlock)) {
                continue;
            }
            Direction facing = state.getValue(FenceGateBlock.FACING);
            for (Direction side : new Direction[] {facing, facing.getOpposite()}) {
                Paddock.Survey survey = Paddock.survey(level, gate.pos(), side, RotationalGrazing.reach());
                if (!survey.isPaddock() || seen.contains(survey.key())) {
                    continue;
                }
                seen.add(survey.key());
                entries.add(new Entry(entries.size() + 1, gate.pos(), side, survey, data.find(survey.key())));
            }
        }
        return entries;
    }

    /** Where to move a herd from {@code from}: the paddock with no herd on it with the most grass (and the longest rest), if it beats {@code from}'s. */
    @Nullable
    public static Entry moveTo(List<Entry> entries, Entry from) {
        return entries.stream()
                .filter(entry -> entry != from && entry.animals() == 0 && entry.survey().cover() > from.survey().cover())
                .max(Comparator.<Entry>comparingDouble(entry -> entry.survey().cover()).thenComparingLong(Entry::rested))
                .orElse(null);
    }

    /** The plan, as lines for the chat: a heading, a line for each paddock, and what to do next. */
    public static List<Component> plan(ServerLevel level, List<GlobalPos> gates) {
        String key = "item.reikosfarming.grazing_plan.";
        List<Component> lines = new ArrayList<>();
        List<Entry> entries = paddocks(level, gates);
        lines.add(Component.translatable(key + "heading", entries.size()).withStyle(ChatFormatting.GOLD));
        if (entries.isEmpty()) {
            lines.add(Component.translatable(key + "empty").withStyle(ChatFormatting.GRAY));
            return lines;
        }
        for (Entry entry : entries) {
            lines.add(Component.translatable(key + "entry", entry.number(), RotationalGrazing.sideName(entry.side()),
                    entry.gate().getX(), entry.gate().getY(), entry.gate().getZ(), RotationalGrazing.describe(entry.survey(), entry.record())));
        }
        List<Entry> herds = entries.stream().filter(entry -> entry.animals() > 0).toList();
        if (herds.isEmpty()) {
            Entry best = entries.stream().max(Comparator.comparingDouble(entry -> entry.survey().cover())).orElseThrow();
            lines.add(Component.translatable(key + "no_herd", best.number(), best.survey().percent()).withStyle(ChatFormatting.GREEN));
            return lines;
        }
        for (Entry herd : herds) {
            if (!herd.needsMoving()) {
                lines.add(Component.translatable(key + "stay", herd.number(), herd.survey().percent()).withStyle(ChatFormatting.GREEN));
                continue;
            }
            Entry next = moveTo(entries, herd);
            lines.add(next != null
                    ? Component.translatable(key + "move", herd.number(), next.number(), next.survey().percent(),
                            RotationalGrazing.days(next.rested())).withStyle(ChatFormatting.YELLOW)
                    : Component.translatable(key + "nowhere", herd.number()).withStyle(ChatFormatting.RED));
        }
        return lines;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int count = gates(stack).size();
        if (count > 0) {
            tooltip.add(Component.translatable("item.reikosfarming.grazing_plan.gates", count, MAX_GATES).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("item.reikosfarming.grazing_plan.hint").withStyle(ChatFormatting.GRAY));
    }
}
