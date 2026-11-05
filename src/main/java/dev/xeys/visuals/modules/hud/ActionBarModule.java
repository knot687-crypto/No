package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.core.module.Category;
import dev.xeys.visuals.core.module.Module;
import dev.xeys.visuals.mixin.GuiAccessor;
import dev.xeys.visuals.render.Draw;
import dev.xeys.visuals.theme.Theme;
import dev.xeys.visuals.ui.Icons;
import dev.xeys.visuals.util.Colors;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Action bar messages on a glass pill that rises into place and fades away. */
public final class ActionBarModule extends Module {
	/** Vanilla shows each message for this many ticks. */
	private static final float SHOWN = 60f;

	public ActionBarModule() {
		super("action_bar", "Action Bar", Category.HUD, Icons.MESSAGE_CIRCLE, "Action bar messages on a glass pill");
		HudElementRegistry.replaceElement(VanillaHudElements.OVERLAY_MESSAGE, vanilla -> (g, delta) -> {
			if (this.isEnabled()) {
				this.render(g, delta);
			} else {
				vanilla.render(g, delta);
			}
		});
	}

	private void render(GuiGraphics g, DeltaTracker delta) {
		GuiAccessor gui = (GuiAccessor) Minecraft.getInstance().gui;
		Component message = gui.xeys$overlayMessage();
		int time = gui.xeys$overlayMessageTime();
		if (message == null || time <= 0) {
			return;
		}
		float left = time - delta.getGameTimeDeltaPartialTick(false);
		float alpha = Math.min(1f, left / 20f);
		if (alpha <= 0.01f) {
			return;
		}
		float rise = Math.min(1f, (SHOWN - left) / 5f);
		float dy = (1f - rise) * (1f - rise) * 5f;
		Font font = Minecraft.getInstance().font;
		int w = font.width(message);
		float cx = g.guiWidth() * 0.5f;
		float y = g.guiHeight() - 68f - 4f + dy;
		float padX = 6f;
		Draw.glass(g, cx - w * 0.5f - padX, y - 3f, w + padX * 2f, 15f, Colors.withAlpha(0x060607, 0.78f)).radius(7.5f).alpha(alpha)
			.border(0.75f, Theme.GLASS_BORDER).submit();
		int color = gui.xeys$animateOverlayMessageColor() ? Mth.hsvToArgb(left / 50f, 0.7f, 0.85f, Math.round(alpha * 255f))
			: Colors.withAlpha(0xFFFFFF, alpha);
		g.drawString(font, message, Math.round(cx - w * 0.5f), Math.round(y + 0.5f), color, true);
	}
}
