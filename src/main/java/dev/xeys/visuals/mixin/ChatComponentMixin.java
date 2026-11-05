package dev.xeys.visuals.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.xeys.visuals.hud.vanilla.ChatFx;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
abstract class ChatComponentMixin {
	private static final String DRAW = "Lnet/minecraft/client/gui/components/ChatComponent;render(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IIZ)V";

	/** The restyled background, drawn under the lines, and the smooth scroll. */
	@Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;IIIZZ)V", at = @At(value = "INVOKE", target = DRAW))
	private void xeys$beforeLines(GuiGraphics g, Font font, int tick, int mouseX, int mouseY, boolean focused, boolean hover, CallbackInfo ci) {
		ChatFx.beforeRender((ChatComponent) (Object) this, g, font, tick, focused);
	}

	@Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;IIIZZ)V",
		at = @At(value = "INVOKE", target = DRAW, shift = At.Shift.AFTER))
	private void xeys$afterLines(GuiGraphics g, Font font, int tick, int mouseX, int mouseY, boolean focused, boolean hover, CallbackInfo ci) {
		ChatFx.afterRender(g);
	}

	/** Vanilla's black line backgrounds give way to the restyled one. */
	@ModifyExpressionValue(method = "render(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IIZ)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;", ordinal = 0),
		slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;textBackgroundOpacity()Lnet/minecraft/client/OptionInstance;")))
	private Object xeys$hideLineBackground(Object opacity) {
		return ChatFx.replacesBackground() ? (Object) 0.0 : opacity;
	}

	@ModifyVariable(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
		at = @At("HEAD"), argsOnly = true)
	private Component xeys$timestamp(Component message) {
		return ChatFx.stamp(message);
	}
}
