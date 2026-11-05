package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.core.combat.HitTracker;
import dev.xeys.visuals.hud.HudPosition;
import dev.xeys.visuals.hud.InfoHudModule;
import dev.xeys.visuals.ui.Icons;
import dev.xeys.visuals.util.Fmt;

/** How far your last landed hit reached, from your eyes to the nearest point of the target. */
public final class ReachDisplayModule extends InfoHudModule {
	public ReachDisplayModule() {
		super("reach", "Reach Display", Icons.MOVE, "The distance of your last hit", "Reach", 10f, HudPosition.Anchor.TOP_LEFT, 6f, 150f);
	}

	@Override
	protected void update(StringBuilder out, boolean preview) {
		double reach = HitTracker.lastReach();
		if (reach < 0.0) {
			out.append(preview ? "2.84 m" : "-");
			return;
		}
		Fmt.fixed(out, reach, 2).append(" m");
	}
}
