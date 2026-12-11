package io.github.reiko45.reikosfarming.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.reiko45.reikosfarming.client.CabWeather;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Rain and snow stop at a tractor cab's roof: for the block columns under it, the rain is drawn down to the roof instead
 * of the ground (see {@link CabWeather}).
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Inject(method = "renderSnowAndRain", at = @At("HEAD"))
    private void reikosfarming$findCabs(LightTexture lightTexture, float partialTick, double camX, double camY, double camZ, CallbackInfo ci) {
        CabWeather.prepare(partialTick, camX, camY, camZ);
    }

    @WrapOperation(method = "renderSnowAndRain", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I"))
    private int reikosfarming$stopAtCabRoofs(Level level, Heightmap.Types type, int x, int z, Operation<Integer> original) {
        return CabWeather.rainFloor(original.call(level, type, x, z), x, z);
    }
}
