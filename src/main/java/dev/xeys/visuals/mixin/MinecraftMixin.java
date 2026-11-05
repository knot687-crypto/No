package dev.xeys.visuals.mixin;

import dev.xeys.visuals.core.combat.HitTracker;
import dev.xeys.visuals.ui.menu.MenuHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	@Shadow
	public @Nullable HitResult hitResult;

	/** Swaps every vanilla title screen for the XEYS moon menu, wherever it is created. */
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private @Nullable Screen xeys$replaceTitleScreen(@Nullable Screen screen) {
		return MenuHooks.replace(screen);
	}

	/** An attack swing that is not at a block counts toward hit accuracy. */
	@Inject(method = "startAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/HitResult;getType()Lnet/minecraft/world/phys/HitResult$Type;"))
	private void xeys$attackAttempt(CallbackInfoReturnable<Boolean> cir) {
		HitResult hit = this.hitResult;
		if (hit != null && hit.getType() != HitResult.Type.BLOCK) {
			HitTracker.onSwingAttempt();
		}
	}
}
