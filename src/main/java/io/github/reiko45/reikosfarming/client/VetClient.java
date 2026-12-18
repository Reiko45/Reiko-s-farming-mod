package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.vet.HealthSigns;
import io.github.reiko45.reikosfarming.vet.Vet;
import javax.annotation.Nullable;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * The vet station on the client: the Vet Bench's screen, and what a Stethoscope shows. Holding a Stethoscope (in either hand),
 * look at a farm animal up to {@value #REACH} blocks off and a little card under the crosshair shows its name, a health bar and
 * the marks for its mood, hunger and whatever ails it.
 */
public final class VetClient {
    /** How far off a Stethoscope reads an animal's health at a glance. */
    public static final double REACH = 16.0;
    private static final int CARD_MIN_WIDTH = 96;
    private static final int CARD_HEIGHT = 25;
    private static final int CARD_GAP = 12;

    private VetClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterMenuScreensEvent event) -> event.register(Vet.VET_BENCH_MENU.get(), VetBenchScreen::new));
        modEventBus.addListener((RegisterGuiLayersEvent event) ->
                event.registerAbove(VanillaGuiLayers.CROSSHAIR, ReikosFarming.id("stethoscope"), VetClient::renderCard));
    }

    /** The card for the animal the player is looking at, if they hold a Stethoscope. */
    private static void renderCard(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || minecraft.screen != null
                || !player.getMainHandItem().is(Vet.STETHOSCOPE.get()) && !player.getOffhandItem().is(Vet.STETHOSCOPE.get())) {
            return;
        }
        Animal animal = lookedAt(player, deltaTracker.getGameTimeDeltaPartialTick(true));
        if (animal == null) {
            return;
        }
        Font font = minecraft.font;
        HealthSigns signs = HealthSigns.of(animal);
        Component name = VetIcons.name(animal);
        int iconsWidth = VetIcons.icons(signs).size() * (VetIcons.SIZE + 1);
        int width = Math.max(CARD_MIN_WIDTH, Math.max(font.width(name), 44 + iconsWidth) + 8);
        int x = (graphics.guiWidth() - width) / 2;
        int y = graphics.guiHeight() / 2 + CARD_GAP;
        graphics.fill(x, y, x + width, y + CARD_HEIGHT, 0xB0101010);
        graphics.fill(x, y, x + width, y + 1, 0x60FFFFFF);
        graphics.drawString(font, name, x + (width - font.width(name)) / 2, y + 3, 0xFFFFFF, true);
        VetIcons.drawHealth(graphics, signs, x + 4, y + 16, 36, 3);
        VetIcons.drawSigns(graphics, signs, x + 44, y + 13, width - 48);
    }

    /** The farm animal under the crosshair within {@value #REACH} blocks, with nothing solid in the way, or null. */
    @Nullable
    private static Animal lookedAt(LocalPlayer player, float partialTick) {
        Entity camera = Minecraft.getInstance().getCameraEntity();
        if (camera == null) {
            return null;
        }
        Vec3 eye = camera.getEyePosition(partialTick);
        Vec3 look = camera.getViewVector(partialTick);
        Vec3 end = eye.add(look.scale(REACH));
        HitResult block = camera.pick(REACH, partialTick, false);
        double reach = block.getType() == HitResult.Type.MISS ? REACH * REACH : block.getLocation().distanceToSqr(eye);
        AABB sweep = camera.getBoundingBox().expandTowards(look.scale(REACH)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(camera, eye, end, sweep,
                entity -> entity instanceof Animal animal && entity != player && animal.isAlive() && AnimalCare.isCaredFor(animal), reach);
        return hit != null && hit.getEntity() instanceof Animal animal ? animal : null;
    }
}
