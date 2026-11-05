package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.anim.Clock;
import dev.xeys.visuals.anim.Spring;
import dev.xeys.visuals.core.combat.HitTracker;
import dev.xeys.visuals.core.setting.NumberSetting;
import dev.xeys.visuals.hud.HudModule;
import dev.xeys.visuals.hud.HudPosition;
import dev.xeys.visuals.hud.HudStyle;
import dev.xeys.visuals.render.text.Text;
import dev.xeys.visuals.ui.Icons;
import dev.xeys.visuals.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;

/** Counts your hits in a row; taking damage or a pause between hits ends the combo. The number pops on each hit. */
public final class ComboCounterModule extends HudModule {
	private static final String LABEL = "COMBO";

	private final NumberSetting timeout = this.add(new NumberSetting("timeout", "Ends After", 3f, 1f, 8f, 0.5f).unit(" s").decimals(1)
		.describe("Seconds without a hit before the combo ends").group("Combo"));
	private final Spring pop = new Spring(1f, 320f, 0.45f);
	private final StringBuilder count = new StringBuilder(6);
	private int combo;
	private double lastHitAt = -100.0;
	private int lastHurt;

	public ComboCounterModule() {
		super("combo_counter", "Combo Counter", Icons.ZAP, "Your hits in a row, until you are hit", HudPosition.Anchor.CENTER, 0f, 38f);
		HitTracker.listen((target, kind) -> {
			// A kill can arrive as its own report right after the hit that caused it; count the hit once.
			if (!this.isEnabled() || kind == HitTracker.Kind.KILL && Clock.time() - this.lastHitAt < 0.3) {
				return;
			}
			this.combo++;
			this.lastHitAt = Clock.time();
			this.pop.snap(1.35f).target(1f);
		});
	}

	/** Ends the combo when you are hurt or after a pause; runs every frame, shown or not. */
	private void expire() {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player != null) {
			if (player.hurtTime > this.lastHurt) {
				this.combo = 0;
			}
			this.lastHurt = player.hurtTime;
		}
		if (Clock.time() - this.lastHitAt > this.timeout.value()) {
			this.combo = 0;
		}
	}

	@Override
	public boolean hasContent(boolean preview) {
		this.expire();
		return preview || this.combo >= 2;
	}

	@Override
	protected void layout(boolean preview) {
		this.count.setLength(0);
		this.count.append(this.combo >= 2 || !preview ? this.combo : 7);
		float pad = HudStyle.pad();
		float numberW = HudStyle.fontStrong().width(this.count, 15f);
		float labelW = HudStyle.font().width(LABEL, 6f);
		this.width = Math.max(numberW, labelW) + pad * 2f + 6f;
		this.height = 15f + 6f + pad * 2f + 2f;
	}

	@Override
	protected void draw(GuiGraphics g, float partialTick, boolean preview) {
		HudStyle.panel(g, 0f, 0f, this.width, this.height);
		int shown = this.combo >= 2 ? this.combo : 7;
		int color = shown >= 10 ? 0xFFFCD34D : (shown >= 5 ? HudStyle.accent() : HudStyle.text());
		float s = this.pop.get();
		float cx = this.width * 0.5f;
		float cy = HudStyle.pad() + 7.5f;
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().scale(s, s);
		Text.drawMiddle(g, HudStyle.fontStrong(), this.count, 0f, 0f, 15f, color, Text.Align.CENTER);
		g.pose().popMatrix();
		Text.drawMiddle(g, HudStyle.font(), LABEL, cx, this.height - HudStyle.pad() - 3f, 6f, Colors.withAlpha(HudStyle.textSecondary(), 0.9f),
			Text.Align.CENTER);
	}
}
