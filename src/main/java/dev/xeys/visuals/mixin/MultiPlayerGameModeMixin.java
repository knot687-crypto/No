package dev.xeys.visuals.mixin;

import dev.xeys.visuals.core.combat.HitTracker;
import dev.xeys.visuals.core.event.GameEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
abstract class MultiPlayerGameModeMixin {
	@Inject(method = "attack", at = @At("HEAD"))
	private void xeys$attack(Player player, Entity target, CallbackInfo ci) {
		HitTracker.onAttack(player, target);
	}

	@Inject(method = "destroyBlock", at = @At("RETURN"))
	private void xeys$blockBroken(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ()) {
			GameEvents.blockBroken();
		}
	}
}
