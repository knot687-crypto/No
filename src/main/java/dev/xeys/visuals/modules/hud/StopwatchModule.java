package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.anim.Clock;
import dev.xeys.visuals.core.Keybinds;
import dev.xeys.visuals.core.setting.KeybindSetting;
import dev.xeys.visuals.hud.HudModule;
import dev.xeys.visuals.hud.HudPosition;
import dev.xeys.visuals.hud.HudStyle;
import dev.xeys.visuals.render.Draw;
import dev.xeys.visuals.render.text.Text;
import dev.xeys.visuals.ui.Icons;
import dev.xeys.visuals.util.Colors;
import dev.xeys.visuals.util.Fmt;
import net.minecraft.client.gui.GuiGraphics;

/** A stopwatch started, paused and reset with your own keys; it shows minutes, seconds and hundredths. */
public final class StopwatchModule extends HudModule {
	private final KeybindSetting startStop = this.add(new KeybindSetting("start_stop", "Start / Pause", KeybindSetting.NONE).group("Keys"));
	private final KeybindSetting reset = this.add(new KeybindSetting("reset", "Reset", KeybindSetting.NONE).group("Keys"));
	private final StringBuilder text = new StringBuilder(12);
	private double startedAt;
	private double banked;
	private boolean running;

	public StopwatchModule() {
		super("stopwatch", "Stopwatch", Icons.TIMER, "A stopwatch on your own keys", HudPosition.Anchor.TOP_LEFT, 6f, 190f);
		Keybinds.action(this.startStop, () -> {
			if (this.isEnabled()) {
				this.startOrPause();
			}
		});
		Keybinds.action(this.reset, () -> {
			if (this.isEnabled()) {
				this.resetTime();
			}
		});
	}

	private void startOrPause() {
		if (this.running) {
			this.banked += Clock.time() - this.startedAt;
		} else {
			this.startedAt = Clock.time();
		}
		this.running = !this.running;
	}

	private void resetTime() {
		this.running = false;
		this.banked = 0.0;
	}

	private double elapsed() {
		return this.banked + (this.running ? Clock.time() - this.startedAt : 0.0);
	}

	@Override
	protected void layout(boolean preview) {
		double t = this.elapsed();
		long hundredths = (long) (t * 100.0);
		this.text.setLength(0);
		long minutes = hundredths / 6000L;
		if (minutes >= 60L) {
			this.text.append(minutes / 60L).append(':');
			Fmt.pad2(this.text, (int) (minutes % 60L));
		} else {
			Fmt.pad2(this.text, (int) minutes);
		}
		this.text.append(':');
		Fmt.pad2(this.text, (int) (hundredths / 100L % 60L)).append('.');
		Fmt.pad2(this.text, (int) (hundredths % 100L));
		float pad = HudStyle.pad();
		this.width = pad * 2f + 10f + HudStyle.fontStrong().width("00:00.00", HudStyle.textSize() + 1f) + (minutes >= 60L ? 14f : 0f);
		this.height = HudStyle.textSize() + 1f + pad * 2f + 1f;
	}

	@Override
	protected void draw(GuiGraphics g, float partialTick, boolean preview) {
		HudStyle.panel(g, 0f, 0f, this.width, this.height);
		float pad = HudStyle.pad();
		float cy = this.height * 0.5f;
		// A dot that breathes while running, dim when paused.
		float a = this.running ? 0.55f + 0.45f * (float) Math.abs(Math.sin(Clock.time() * 3.0)) : 0.3f;
		Draw.circle(g, pad + 3f, cy, 2.2f, Colors.withAlpha(this.running ? 0x4ADE80 : 0xF4F4F6, a));
		Text.drawMiddle(g, HudStyle.fontStrong(), this.text, pad + 10f, cy, HudStyle.textSize() + 1f, HudStyle.text(), Text.Align.LEFT);
	}
}
