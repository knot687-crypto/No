package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.anim.Clock;
import dev.xeys.visuals.core.module.Category;
import dev.xeys.visuals.core.module.Module;
import dev.xeys.visuals.core.setting.BoolSetting;
import dev.xeys.visuals.hud.HudStyle;
import dev.xeys.visuals.mixin.GuiAccessor;
import dev.xeys.visuals.render.Draw;
import dev.xeys.visuals.render.text.Text;
import dev.xeys.visuals.ui.Icons;
import dev.xeys.visuals.util.Colors;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.contextualbar.ExperienceBarRenderer;
import net.minecraft.client.player.LocalPlayer;

/**
 * A slim experience bar with a level badge. The bar fills smoothly and wraps around on level-ups; the
 * locator and mount jump bars that share its place stay vanilla's.
 */
public final class ExperienceBarModule extends Module {
	private final BoolSetting glow = this.add(new BoolSetting("glow", "Glow", true).describe("A soft glow along the filled part").group("Look"));
	private final StringBuilder level = new StringBuilder(8);
	private float shown = -1f;
	private int lastLevel = -1;

	public ExperienceBarModule() {
		super("experience_bar", "Experience Bar", Category.HUD, Icons.SPARKLE, "A slim, smooth experience bar");
		HudElementRegistry.replaceElement(VanillaHudElements.INFO_BAR, vanilla -> (g, delta) -> {
			Minecraft mc = Minecraft.getInstance();
			if (this.isEnabled() && ((GuiAccessor) mc.gui).xeys$contextualInfoBar().getValue() instanceof ExperienceBarRenderer) {
				this.bar(g);
			} else {
				vanilla.render(g, delta);
			}
		});
		HudElementRegistry.replaceElement(VanillaHudElements.EXPERIENCE_LEVEL, vanilla -> (g, delta) -> {
			if (this.isEnabled()) {
				this.levelBadge(g);
			} else {
				vanilla.render(g, delta);
			}
		});
	}

	private void bar(GuiGraphics g) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null || player.getXpNeededForNextLevel() <= 0) {
			return;
		}
		float progress = player.experienceProgress;
		if (this.shown < 0f || player.experienceLevel < this.lastLevel) {
			this.shown = progress;
		} else if (player.experienceLevel > this.lastLevel && this.lastLevel >= 0) {
			// Level up: finish the old bar first, then fill the new one from empty.
			this.shown -= 1f;
		}
		this.lastLevel = player.experienceLevel;
		this.shown += (progress - this.shown) * Clock.smoothing(10f);
		float fill = Math.max(0f, this.shown);
		float x = (g.guiWidth() - 182) / 2f;
		float y = g.guiHeight() - 29f + 1f;
		Draw.rect(g, x - 0.5f, y - 0.5f, 183f, 4f).radius(2f).color(Colors.withAlpha(0x050505, 0.6f))
			.border(0.5f, Colors.withAlpha(0xFFFFFF, 0.08f)).submit();
		if (fill > 0.002f) {
			float w = Math.max(3f, 182f * fill);
			if (this.glow.on()) {
				Draw.glow(g, x, y, w, 3f, 1.5f, 4f, 0f, Colors.withAlpha(0x84CC16, 0.35f));
			}
			Draw.rect(g, x, y, w, 3f).radius(1.5f).gradientH(0xFF4D7C0F, 0xFFA3E635).submit();
		}
	}

	private void levelBadge(GuiGraphics g) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null || player.experienceLevel <= 0) {
			return;
		}
		this.level.setLength(0);
		this.level.append(player.experienceLevel);
		float size = 8f;
		float cx = g.guiWidth() / 2f;
		float cy = g.guiHeight() - 24f - 9f - 2f + 4.5f;
		float w = HudStyle.fontStrong().width(this.level, size) + 8f;
		Draw.rect(g, cx - w * 0.5f, cy - 5.5f, w, 11f).radius(5.5f).color(Colors.withAlpha(0x050505, 0.7f))
			.border(0.5f, Colors.withAlpha(0xA3E635, 0.45f)).submit();
		Text.drawMiddle(g, HudStyle.fontStrong(), this.level, cx, cy, size, 0xFFBEF264, Text.Align.CENTER);
	}

	@Override
	protected void onEnable() {
		this.shown = -1f;
		this.lastLevel = -1;
	}
}
