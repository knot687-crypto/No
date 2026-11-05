package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.core.module.Category;
import dev.xeys.visuals.core.module.Module;
import dev.xeys.visuals.core.setting.BoolSetting;
import dev.xeys.visuals.mixin.GuiAccessor;
import dev.xeys.visuals.render.Draw;
import dev.xeys.visuals.ui.Icons;
import dev.xeys.visuals.util.Colors;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Titles that settle into place: they grow in slightly larger and ease down to size, the subtitle
 * follows a beat later, and a soft band behind them keeps them readable. Timing is the server's.
 */
public final class TitleModule extends Module {
	private final BoolSetting backdrop = this.add(new BoolSetting("backdrop", "Backdrop", true)
		.describe("A soft dark band behind the title").group("Titles"));
	private final BoolSetting motion = this.add(new BoolSetting("motion", "Motion", true).describe("Ease in from slightly larger").group("Titles"));

	public TitleModule() {
		super("titles", "Titles", Category.HUD, Icons.TYPE, "Titles that ease in over a soft backdrop");
		HudElementRegistry.replaceElement(VanillaHudElements.TITLE_AND_SUBTITLE, vanilla -> (g, delta) -> {
			if (this.isEnabled()) {
				this.render(g, delta);
			} else {
				vanilla.render(g, delta);
			}
		});
	}

	private void render(GuiGraphics g, DeltaTracker delta) {
		GuiAccessor gui = (GuiAccessor) Minecraft.getInstance().gui;
		Component title = gui.xeys$title();
		int time = gui.xeys$titleTime();
		if (title == null || time <= 0) {
			return;
		}
		int fadeIn = gui.xeys$titleFadeInTime();
		int stay = gui.xeys$titleStayTime();
		int fadeOut = gui.xeys$titleFadeOutTime();
		float left = time - delta.getGameTimeDeltaPartialTick(false);
		float elapsed = fadeIn + stay + fadeOut - left;
		float alpha = 1f;
		if (elapsed < fadeIn) {
			alpha = elapsed / fadeIn;
		} else if (left <= fadeOut) {
			alpha = left / Math.max(1, fadeOut);
		}
		alpha = Math.max(0f, Math.min(1f, alpha));
		if (alpha <= 0.01f) {
			return;
		}
		// Motion runs over at least six ticks, even when the server fades in instantly.
		float appear = Math.min(1f, elapsed / Math.max(6f, fadeIn));
		float settle = this.motion.on() ? 1f - (1f - appear) * (1f - appear) * (1f - appear) : 1f;
		float subAppear = this.motion.on() ? Math.max(0f, Math.min(1f, (elapsed - 3f) / Math.max(6f, fadeIn))) : 1f;
		float subSettle = 1f - (1f - subAppear) * (1f - subAppear);

		Font font = Minecraft.getInstance().font;
		float cx = g.guiWidth() * 0.5f;
		float cy = g.guiHeight() * 0.5f;
		Component subtitle = gui.xeys$subtitle();
		if (this.backdrop.on()) {
			float bandTop = cy - 46f;
			float bandH = subtitle != null ? 82f : 60f;
			float half = g.guiWidth() * 0.5f;
			int edge = Colors.withAlpha(0x000000, 0f);
			int mid = Colors.withAlpha(0x000000, 0.42f * alpha);
			Draw.rect(g, 0f, bandTop, half, bandH).gradientH(edge, mid).submit();
			Draw.rect(g, half, bandTop, half, bandH).gradientH(mid, edge).submit();
		}
		int color = Colors.withAlpha(0xFFFFFF, alpha);
		float scale = 4f * (1f + 0.14f * (1f - settle));
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().pushMatrix();
		g.pose().scale(scale, scale);
		int w = font.width(title);
		g.drawString(font, title, -w / 2, -10, color, true);
		g.pose().popMatrix();
		if (subtitle != null && subAppear > 0f) {
			g.pose().pushMatrix();
			g.pose().translate(0f, (1f - subSettle) * 6f);
			g.pose().scale(2f, 2f);
			int sw = font.width(subtitle);
			g.drawString(font, subtitle, -sw / 2, 5, Colors.withAlpha(0xFFFFFF, alpha * subAppear), true);
			g.pose().popMatrix();
		}
		g.pose().popMatrix();
	}
}
