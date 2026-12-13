package io.github.reiko45.reikosfarming.llama;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.care.CareState;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.tractor.HayBaling;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringUtil;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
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
 * Llama fiber: llamas grow a soft fleece that shears off, by hand or by a Shearing Station, into Llama Fiber in the
 * llama's own colour (cream and white llamas give natural fiber, brown and grey ones brown and grey fiber).
 *
 * <ul>
 *   <li>A shorn llama looks trim (its body slimmer under the neck's fluff) until its fleece grows back: by itself after
 *       {@code llamaFleeceRegrowTime} ticks, or at once from a hay bale by hand or a feed from a Feeding Trough.</li>
 *   <li>Llamas are farm animals for animal care: a sick llama grows no fleece to shear, and a happy one gives one more
 *       fiber (two when very happy).</li>
 *   <li>The Weaving Loom weaves two fiber into a Llama Cloth (in its colour), the Dye Vat dyes fiber and cloth, and four
 *       fiber spin into a block of wool of their colour.</li>
 * </ul>
 *
 * <p>Llamas take shears through NeoForge's {@link IShearable} (see {@code LlamaMixin}), so any mod's shears and shearing
 * machines work on them too.
 */
public final class LlamaFleece {
    /** Combed out of a llama's fleece: soft, warm fiber in the llama's colour. */
    public static final DeferredItem<Item> LLAMA_FIBER = ModRegistries.ITEMS.registerSimpleItem("llama_fiber");
    /** Woven from Llama Fiber on the Weaving Loom: soft, thick cloth, which the Dye Vat colours. */
    public static final DeferredItem<Item> LLAMA_CLOTH = ModRegistries.ITEMS.registerSimpleItem("llama_cloth");

    /**
     * When a shorn llama's fleece has grown back, as a game time. Saved on the llama and synced, so it looks shorn; 0
     * (never shorn, or fed since) means it has its fleece.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> FLEECE_BACK =
            ModRegistries.ATTACHMENT_TYPES.register("llama_fleece_back",
                    () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG, time -> time != 0L).sync(ByteBufCodecs.VAR_LONG).build());

    /** Animals that grow a llama's fleece: llamas and trader llamas. Only llamas can be in it. */
    public static final TagKey<EntityType<?>> FLEECY = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("fleecy_llamas"));

    /** How slim a shorn llama's body looks, across and up and down. */
    public static final float SHORN_SCALE = 0.75F;
    /** The least fiber a llama gives (before animal care adds to it), and how many more it may give. */
    public static final int MIN_FIBER = 2;
    public static final int EXTRA_FIBER = 2;
    /** Fiber the Weaving Loom weaves into one Llama Cloth, and spins into one wool. */
    public static final int FIBER_PER_CLOTH = 2;
    public static final int FIBER_PER_WOOL = 4;

    /** The fiber and the cloth, in the creative tab right after the Silk Cloth. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(LLAMA_FIBER, LLAMA_CLOTH);

    private LlamaFleece() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(LlamaFleece::onEntityInteract);
    }

    // ---- the fleece

    /** Whether {@code entity} is a llama that grows a fleece. */
    public static boolean isFleecy(Entity entity) {
        return entity instanceof Llama && entity.getType().is(FLEECY);
    }

    /** Whether {@code llama} has its fleece (it may still be too poorly to shear: see {@link #canShear}). */
    public static boolean hasFleece(Llama llama) {
        return ticksUntilFleece(llama) <= 0;
    }

    /** Ticks until a shorn llama's fleece has grown back by itself, or 0 if it has it now. */
    public static long ticksUntilFleece(Llama llama) {
        long back = llama.getData(FLEECE_BACK);
        return back == 0L ? 0L : Math.max(0L, back - llama.level().getGameTime());
    }

    /** Whether {@code llama} looks shorn: a grown fleecy llama whose fleece hasn't grown back. Works on the client too. */
    public static boolean looksShorn(Llama llama) {
        return isFleecy(llama) && !llama.isBaby() && !hasFleece(llama);
    }

    /** Whether {@code llama} can be shorn now: a grown, healthy fleecy llama with its fleece. */
    public static boolean canShear(Llama llama) {
        return isFleecy(llama) && llama.isAlive() && !llama.isBaby() && hasFleece(llama) && !AnimalCare.isSick(llama);
    }

    /**
     * Shears {@code llama}, by {@code player} (null for a machine), and returns its fiber. On the client, or if it can't
     * be shorn, it changes nothing and returns nothing.
     */
    public static List<ItemStack> shear(Llama llama, @Nullable Player player) {
        if (llama.level().isClientSide() || !canShear(llama)) {
            return List.of();
        }
        int count = MIN_FIBER + llama.getRandom().nextInt(EXTRA_FIBER + 1) + AnimalCare.extraWool(llama);
        ItemStack fiber = fiberFrom(llama, count);
        llama.setData(FLEECE_BACK, llama.level().getGameTime() + Config.LLAMA_FLEECE_REGROW_TIME.get());
        llama.level().playSound(null, llama, SoundEvents.SHEEP_SHEAR, player == null ? SoundSource.BLOCKS : SoundSource.PLAYERS,
                1.0F, 0.85F);
        FarmLedger.recordGoods(llama, player, fiber);
        return List.of(fiber);
    }

    /** Gives a shorn llama its fleece back, as a hay bale or a feed does. */
    public static void regrow(Llama llama) {
        llama.removeData(FLEECE_BACK);
    }

    /** {@code count} Llama Fiber in {@code llama}'s colour: natural for cream and white llamas, else brown or grey. */
    public static ItemStack fiberFrom(Llama llama, int count) {
        ItemStack fiber = new ItemStack(LLAMA_FIBER.get(), count);
        DyeColor color = naturalColor(llama.getVariant());
        return color == null ? fiber : Dyeing.dyed(fiber, color);
    }

    /** The colour of a llama's fiber, or null for natural (undyed) fiber. */
    @Nullable
    public static DyeColor naturalColor(Llama.Variant variant) {
        return switch (variant) {
            case BROWN -> DyeColor.BROWN;
            case GRAY -> DyeColor.GRAY;
            default -> null;
        };
    }

    // ---- shears and food by hand

    /**
     * Shears in hand on a llama: runs before the llama's own interaction, where a wild llama would rear up at anything but
     * its food. A shorn llama says when its fleece will be back, and a sick one that it's too poorly.
     */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!Shearing.isShears(stack) || !(event.getTarget() instanceof Llama llama) || !isFleecy(llama) || llama.isBaby()) {
            return;
        }
        event.setCanceled(true);
        Player player = event.getEntity();
        if (event.getLevel().isClientSide()) {
            event.setCancellationResult(canShear(llama) ? InteractionResult.SUCCESS : InteractionResult.CONSUME);
            return;
        }
        if (AnimalCare.isSick(llama)) {
            player.displayClientMessage(Component.translatable("care.reikosfarming.no_fiber", llama.getDisplayName()), true);
            event.setCancellationResult(InteractionResult.CONSUME);
            return;
        }
        if (!hasFleece(llama)) {
            String wait = StringUtil.formatTickDuration((int) Math.min(Integer.MAX_VALUE, ticksUntilFleece(llama)),
                    llama.level().tickRateManager().tickrate());
            player.displayClientMessage(Component.translatable("entity.reikosfarming.llama.shorn", wait), true);
            event.setCancellationResult(InteractionResult.CONSUME);
            return;
        }
        IShearable shearable = (IShearable) llama;
        for (ItemStack drop : shearable.onSheared(player, stack, llama.level(), llama.blockPosition())) {
            shearable.spawnShearedDrop(llama.level(), llama.blockPosition(), drop);
        }
        llama.gameEvent(GameEvent.SHEAR, player);
        stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(event.getHand()));
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    /**
     * A llama ate (or was offered) its food by hand: wheat or a hay bale. A hay bale grows a shorn llama's fleece back; for
     * animal care a hay bale is a meal and wheat a snack, and a hungry tame llama eats even when vanilla would leave it.
     * Returns true if it ate here when vanilla wouldn't have (so the food is used up).
     */
    public static boolean onHandFed(Llama llama, ItemStack stack, boolean ate) {
        if (llama.level().isClientSide()) {
            return false;
        }
        boolean bale = HayBaling.isHayBale(stack);
        boolean regrew = false;
        if (bale && isFleecy(llama) && !llama.isBaby() && !hasFleece(llama) && !AnimalCare.isSick(llama)) {
            regrow(llama);
            regrew = true;
        }
        boolean cared = AnimalCare.enabled() && AnimalCare.isCaredFor(llama);
        float amount = bale ? AnimalCare.MEAL : AnimalCare.SNACK;
        if (ate) {
            if (cared) {
                AnimalCare.feed(llama, amount);
            }
            return false;
        }
        boolean hungry = cared && llama.isTamed() && !llama.isBaby()
                && AnimalCare.state(llama).fullness() <= CareState.MAX - AnimalCare.SNACK / 2.0F;
        if (!regrew && !hungry) {
            return false;
        }
        if (cared) {
            AnimalCare.feed(llama, amount);
        }
        llama.playSound(SoundEvents.LLAMA_EAT, 1.0F, 0.9F + llama.getRandom().nextFloat() * 0.2F);
        llama.gameEvent(GameEvent.EAT);
        return true;
    }
}
