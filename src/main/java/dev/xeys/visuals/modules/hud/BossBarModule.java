package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.hud.HudModule;
import dev.xeys.visuals.hud.HudPosition;
import dev.xeys.visuals.mixin.BossHealthOverlayAccessor;
import dev.xeys.visuals.render.Draw;
import dev.xeys.visuals.ui.Icons;
import dev.xeys.visuals.util.Colors;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.BossEvent;

/** Boss bars as slim, rounded bars in the boss's color, movable in the HUD editor. */
public final class BossBarModule extends HudModule {
	private static final float BAR_W = 182f;
	private static final float SPACING = 19f;
	private static final Component PREVIEW_NAME = Component.literal("Ender Dragon");

	private int bars;

	public BossBarModule() {
		super("boss_bars", "Boss Bars", Icons.SKULL, "Slim boss bars in the boss's color", HudPosition.Anchor.TOP_CENTER, 0f, 2f);
		HudElementRegistry.replaceElement(VanillaHudElements.BOSS_BAR, vanilla -> (g, delta) -> {
			if (!this.isEnabled()) {
				vanilla.render(g, delta);
			}
		});
	}

	private static Map<UUID, LerpingBossEvent> events() {
		return ((BossHealthOverlayAccessor) Minecraft.getInstance().gui.getBossOverlay()).xeys$events();
	}

	@Override
	public boolean hasContent(boolean preview) {
		return preview || !events().isEmpty();
	}

	@Override
	protected void layout(boolean preview) {
		int count = preview && events().isEmpty() ? 1 : events().size();
		// As vanilla: no more bars than fit in the top third of the screen.
		int fit = Math.max(1, (int) ((Minecraft.getInstance().getWindow().getGuiScaledHeight() / 3f - 12f) / SPACING) + 1);
		this.bars = Math.min(count, fit);
		this.width = BAR_W + 4f;
		this.height = this.bars * SPACING - 4f;
	}

	@Override
	protected void draw(GuiGraphics g, float partialTick, boolean preview) {
		Map<UUID, LerpingBossEvent> events = events();
		if (events.isEmpty()) {
			this.bar(g, 0f, PREVIEW_NAME, 0.7f, BossEvent.BossBarColor.PINK, BossEvent.BossBarOverlay.NOTCHED_10);
			return;
		}
		int i = 0;
		for (LerpingBossEvent event : events.values()) {
			if (i >= this.bars) {
				break;
			}
			this.bar(g, i * SPACING, event.getName(), event.getProgress(), event.getColor(), event.getOverlay());
			i++;
		}
	}

	private void bar(GuiGraphics g, float y, Component name, float progress, BossEvent.BossBarColor color, BossEvent.BossBarOverlay overlay) {
		Font font = Minecraft.getInstance().font;
		g.drawString(font, name, Math.round((this.width - font.width(name)) * 0.5f), Math.round(y), 0xFFFFFFFF, true);
		float x = 2f;
		float by = y + 10.5f;
		int rgb = rgb(color);
		Draw.rect(g, x - 0.5f, by - 0.5f, BAR_W + 1f, 5f).radius(2.5f).color(Colors.withAlpha(0x050505, 0.65f))
			.border(0.5f, Colors.withAlpha(0xFFFFFF, 0.1f)).submit();
		float w = BAR_W * Math.max(0f, Math.min(1f, progress));
		if (w > 0.5f) {
			Draw.glow(g, x, by, w, 4f, 2f, 4f, 0f, Colors.withAlpha(rgb, 0.3f));
			Draw.rect(g, x, by, Math.max(w, 4f), 4f).radius(2f).gradientH(Colors.withAlpha(Colors.shade(rgb, -0.25f), 1f), Colors.withAlpha(rgb, 1f))
				.submit();
		}
		int notches = switch (overlay) {
			case PROGRESS -> 0;
			case NOTCHED_6 -> 6;
			case NOTCHED_10 -> 10;
			case NOTCHED_12 -> 12;
			case NOTCHED_20 -> 20;
		};
		int notch = Colors.withAlpha(0x000000, 0.45f);
		for (int k = 1; k < notches; k++) {
			Draw.rect(g, x + BAR_W * k / notches - 0.25f, by, 0.5f, 4f, 0f, notch);
		}
	}

	private static int rgb(BossEvent.BossBarColor color) {
		return switch (color) {
			case PINK -> 0xEC4899;
			case BLUE -> 0x3B82F6;
			case RED -> 0xEF4444;
			case GREEN -> 0x22C55E;
			case YELLOW -> 0xEAB308;
			case PURPLE -> 0xA855F7;
			case WHITE -> 0xF4F4F5;
		};
	}
}
