package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.core.event.GameEvents;
import dev.xeys.visuals.hud.HudPosition;
import dev.xeys.visuals.hud.HudStyle;
import dev.xeys.visuals.hud.InfoHudModule;
import dev.xeys.visuals.ui.Icons;
import dev.xeys.visuals.util.Fmt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.server.IntegratedServer;

/**
 * How fast the server is ticking. In single player it reads the built-in server; elsewhere it measures
 * how far the server's clock advances between its time updates.
 */
public final class ServerTpsModule extends InfoHudModule {
	private long lastGameTime = -1L;
	private long lastNanos;
	private double measured = 20.0;
	private double shown = 20.0;
	private ClientLevel level;

	public ServerTpsModule() {
		super("server_tps", "Server TPS", Icons.ACTIVITY, "How fast the server is running", "TPS", 4f, HudPosition.Anchor.TOP_LEFT, 6f, 210f);
		GameEvents.onServerTime(gameTime -> {
			long now = System.nanoTime();
			if (this.lastGameTime >= 0L) {
				double seconds = (now - this.lastNanos) / 1.0e9;
				long ticks = gameTime - this.lastGameTime;
				// Ignore bursts and gaps (packets queued behind a lag spike or a world change).
				if (seconds > 0.5 && ticks > 0L && ticks < 400L) {
					this.measured = this.measured * 0.6 + Math.min(20.0, ticks / seconds) * 0.4;
				}
			}
			this.lastGameTime = gameTime;
			this.lastNanos = now;
		});
	}

	@Override
	protected void update(StringBuilder out, boolean preview) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != this.level) {
			this.level = mc.level;
			this.lastGameTime = -1L;
			this.measured = 20.0;
		}
		IntegratedServer server = mc.getSingleplayerServer();
		if (server != null) {
			float mspt = server.getCurrentSmoothedTickTime();
			this.shown = mspt <= 50f ? 20.0 : 1000.0 / mspt;
			Fmt.fixed(out, this.shown, 1).append(" · ");
			Fmt.fixed(out, mspt, 1).append(" ms");
		} else {
			this.shown = this.measured;
			Fmt.fixed(out, this.shown, 1);
		}
	}

	@Override
	protected int valueColor() {
		if (this.shown >= 19.5) {
			return HudStyle.text();
		}
		return this.shown >= 15.0 ? 0xFFFBBF24 : 0xFFF87171;
	}
}
