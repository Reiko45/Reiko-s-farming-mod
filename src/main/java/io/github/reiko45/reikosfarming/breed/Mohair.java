package io.github.reiko45.reikosfarming.breed;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.IShearable;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Mohair: an Angora goat grows a long, curly, lustrous coat that shears off, by hand or by a Shearing Station, into Mohair.
 *
 * <ul>
 *   <li>A shorn Angora looks trim until its coat grows back: by itself after {@code mohairRegrowTime} ticks, or at once from
 *       a feed (by hand or from a Feeding Trough).</li>
 *   <li>Goats are farm animals for animal care: a sick Angora grows no mohair to shear, and a happy one gives one more (two
 *       when very happy).</li>
 *   <li>Mohair spins into Mohair Yarn on the Spinning Wheel (warm, and the clothes knitted from it last twice as long), weaves
 *       into Woolen Cloth on the Weaving Loom, takes dye in the Dye Vat, and four make a block of wool.</li>
 * </ul>
 *
 * <p>Goats take shears through NeoForge's {@link IShearable} (see {@code GoatMixin}), so shears, the Shearing Station and other
 * mods' shearing machines all work on an Angora. Other goats aren't shearable.
 */
public final class Mohair {
    /** Shorn from an Angora goat: a long, lustrous white fiber. */
    public static final DeferredItem<Item> MOHAIR = ModRegistries.ITEMS.registerSimpleItem("mohair");

    /**
     * When a shorn Angora's coat has grown back, as a game time. Saved on the goat and synced, so it looks shorn; 0 (never
     * shorn, or fed since) means it has its coat.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> MOHAIR_BACK =
            ModRegistries.ATTACHMENT_TYPES.register("mohair_back",
                    () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG, time -> time != 0L).sync(ByteBufCodecs.VAR_LONG).build());

    /** The least mohair an Angora gives (before animal care adds to it), and how many more it may give. */
    public static final int MIN_MOHAIR = 1;
    public static final int EXTRA_MOHAIR = 2;
    /** Mohair the Spinning Wheel spins into Mohair Yarn at a time, and the Weaving Loom weaves into one Woolen Cloth. */
    public static final int MOHAIR_PER_SPIN = 2;
    public static final int MOHAIR_PER_CLOTH = 2;
    /** Mohair that makes a block of wool. */
    public static final int MOHAIR_PER_WOOL = 4;

    private Mohair() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(Mohair::onEntityInteract);
    }

    // ---- the coat

    /** Whether {@code goat} is an Angora, which grows mohair. */
    public static boolean isAngora(Goat goat) {
        return Breeds.is(goat, AnimalBreed.ANGORA);
    }

    /** Ticks until a shorn Angora's coat has grown back by itself, or 0 if it has it now. */
    public static long ticksUntilMohair(Goat goat) {
        long back = goat.getData(MOHAIR_BACK);
        return back == 0L ? 0L : Math.max(0L, back - goat.level().getGameTime());
    }

    /** Whether {@code goat} has a coat of mohair (an Angora may still be too poorly to shear: see {@link #canShear}). */
    public static boolean hasMohair(Goat goat) {
        return ticksUntilMohair(goat) <= 0;
    }

    /** Whether {@code goat} looks shorn: a grown Angora whose coat hasn't grown back. Works on the client too. */
    public static boolean looksShorn(Goat goat) {
        return isAngora(goat) && !goat.isBaby() && !hasMohair(goat);
    }

    /** Whether {@code goat} needs grazing to grow its coat back: a shorn, grown, healthy Angora. */
    public static boolean needsRegrowing(Goat goat) {
        return isAngora(goat) && !goat.isBaby() && !hasMohair(goat) && !AnimalCare.isSick(goat);
    }

    /** Whether {@code goat} can be shorn now: a grown, healthy Angora with its coat. */
    public static boolean canShear(Goat goat) {
        return isAngora(goat) && goat.isAlive() && !goat.isBaby() && hasMohair(goat) && !AnimalCare.isSick(goat);
    }

    /**
     * Shears {@code goat}, by {@code player} (null for a machine), and returns its mohair. On the client, or if it can't be
     * shorn, it changes nothing and returns nothing.
     */
    public static List<ItemStack> shear(Goat goat, @Nullable Player player) {
        if (goat.level().isClientSide() || !canShear(goat)) {
            return List.of();
        }
        int count = MIN_MOHAIR + goat.getRandom().nextInt(EXTRA_MOHAIR + 1) + AnimalCare.extraWool(goat);
        ItemStack mohair = new ItemStack(MOHAIR.get(), count);
        goat.setData(MOHAIR_BACK, goat.level().getGameTime() + regrowTime());
        goat.level().playSound(null, goat, SoundEvents.SHEEP_SHEAR, player == null ? SoundSource.BLOCKS : SoundSource.PLAYERS,
                1.0F, 1.1F);
        FarmLedger.recordGoods(goat, player, mohair);
        return List.of(mohair);
    }

    /** Gives a shorn Angora its coat back, as a feed does. */
    public static void regrow(Goat goat) {
        goat.removeData(MOHAIR_BACK);
    }

    private static int regrowTime() {
        return Config.SPEC.isLoaded() ? Config.MOHAIR_REGROW_TIME.get() : Config.MOHAIR_REGROW_TIME.getDefault();
    }

    // ---- shears by hand

    /** Shears in hand on an Angora: a shorn one says when its coat will be back, and a sick one that it's too poorly. */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!Shearing.isShears(stack) || !(event.getTarget() instanceof Goat goat) || !isAngora(goat) || goat.isBaby()) {
            return;
        }
        event.setCanceled(true);
        Player player = event.getEntity();
        if (event.getLevel().isClientSide()) {
            event.setCancellationResult(canShear(goat) ? InteractionResult.SUCCESS : InteractionResult.CONSUME);
            return;
        }
        if (AnimalCare.isSick(goat)) {
            player.displayClientMessage(Component.translatable("care.reikosfarming.no_fiber", goat.getDisplayName()), true);
            event.setCancellationResult(InteractionResult.CONSUME);
            return;
        }
        if (!hasMohair(goat)) {
            String wait = StringUtil.formatTickDuration((int) Math.min(Integer.MAX_VALUE, ticksUntilMohair(goat)),
                    goat.level().tickRateManager().tickrate());
            player.displayClientMessage(Component.translatable("entity.reikosfarming.goat.shorn", wait), true);
            event.setCancellationResult(InteractionResult.CONSUME);
            return;
        }
        IShearable shearable = (IShearable) goat;
        for (ItemStack drop : shearable.onSheared(player, stack, goat.level(), goat.blockPosition())) {
            shearable.spawnShearedDrop(goat.level(), goat.blockPosition(), drop);
        }
        goat.gameEvent(GameEvent.SHEAR, player);
        stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(event.getHand()));
        event.setCancellationResult(InteractionResult.SUCCESS);
    }
}
