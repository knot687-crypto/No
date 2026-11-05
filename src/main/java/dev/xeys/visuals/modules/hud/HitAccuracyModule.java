package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.core.combat.HitTracker;
import dev.xeys.visuals.core.setting.ActionSetting;
import dev.xeys.visuals.core.setting.BoolSetting;
import dev.xeys.visuals.hud.HudPosition;
import dev.xeys.visuals.hud.InfoHudModule;
import dev.xeys.visuals.ui.Icons;

/** The share of your attack swings that landed a hit this session (swings at blocks do not count). */
public final class HitAccuracyModule extends InfoHudModule {
	private final BoolSetting counts = this.add(new BoolSetting("counts", "Show Counts", true).describe("Hits and swings after the percentage")
		.group("Display"));

	public HitAccuracyModule() {
		super("hit_accuracy", "Hit Accuracy", Icons.TARGET, "How many of your swings land", "Accuracy", 4f, HudPosition.Anchor.TOP_LEFT, 6f,
			170f);
		this.add(new ActionSetting("reset", "Reset", "Reset", HitTracker::resetAccuracy).describe("Start counting again").group("Display"));
	}

	@Override
	protected void update(StringBuilder out, boolean preview) {
		int attempts = HitTracker.attempts();
		int landed = Math.min(HitTracker.landed(), attempts);
		if (attempts == 0) {
			out.append(preview ? "76% · 32/42" : "-");
			return;
		}
		out.append(Math.round(landed * 100f / attempts)).append('%');
		if (this.counts.on()) {
			out.append(" · ").append(landed).append('/').append(attempts);
		}
	}
}
