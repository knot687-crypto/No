package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.core.combat.HitTracker;
import dev.xeys.visuals.core.event.Events;
import dev.xeys.visuals.core.event.GameEvents;
import dev.xeys.visuals.core.setting.ActionSetting;
import dev.xeys.visuals.hud.HudModule;
import dev.xeys.visuals.hud.HudPosition;
import dev.xeys.visuals.hud.HudStyle;
import dev.xeys.visuals.render.text.Text;
import dev.xeys.visuals.ui.Icons;
import dev.xeys.visuals.util.Fmt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;

/** This session at a glance: kills, deaths, blocks broken and the distance you have traveled. */
public final class SessionStatsModule extends HudModule implements Events.ClientTick {
	private static final String[] LABELS = {"Kills", "Deaths", "Blocks", "Distance"};

	private final StringBuilder[] values = {new StringBuilder(8), new StringBuilder(8), new StringBuilder(8), new StringBuilder(12)};
	private int kills;
	private int deaths;
	private int blocks;
	private double distance;
	private boolean wasDead;
	private double lastX = Double.NaN;
	private double lastZ;

	public SessionStatsModule() {
		super("session_stats", "Session Stats", Icons.TROPHY, "Kills, deaths, blocks and distance this session", HudPosition.Anchor.MIDDLE_LEFT, 6f,
			60f);
		HitTracker.listen((target, kind) -> {
			if (this.isEnabled() && kind == HitTracker.Kind.KILL) {
				this.kills++;
			}
		});
		GameEvents.onBlockBroken(() -> {
			if (this.isEnabled()) {
				this.blocks++;
			}
		});
		this.add(new ActionSetting("reset", "Reset", "Reset", this::reset).describe("Start a new session count").group("Stats"));
	}

	private void reset() {
		this.kills = 0;
		this.deaths = 0;
		this.blocks = 0;
		this.distance = 0.0;
	}

	@Override
	public void onClientTick() {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			this.lastX = Double.NaN;
			return;
		}
		boolean dead = player.isDeadOrDying();
		if (dead && !this.wasDead) {
			this.deaths++;
		}
		this.wasDead = dead;
		double x = player.getX();
		double z = player.getZ();
		if (!Double.isNaN(this.lastX)) {
			double step = Math.sqrt((x - this.lastX) * (x - this.lastX) + (z - this.lastZ) * (z - this.lastZ));
			// Teleports and respawns are not travel.
			if (step < 10.0 && !player.isPassenger()) {
				this.distance += step;
			}
		}
		this.lastX = x;
		this.lastZ = z;
	}

	@Override
	protected void layout(boolean preview) {
		for (StringBuilder v : this.values) {
			v.setLength(0);
		}
		this.values[0].append(this.kills);
		this.values[1].append(this.deaths);
		this.values[2].append(this.blocks);
		if (this.distance >= 1000.0) {
			Fmt.fixed(this.values[3], this.distance / 1000.0, 2).append(" km");
		} else {
			this.values[3].append((int) this.distance).append(" m");
		}
		float pad = HudStyle.pad();
		float labelW = 0f;
		float valueW = 0f;
		for (int i = 0; i < LABELS.length; i++) {
			labelW = Math.max(labelW, HudStyle.font().width(LABELS[i], HudStyle.textSize()));
			valueW = Math.max(valueW, HudStyle.fontStrong().width(this.values[i], HudStyle.textSize()));
		}
		this.width = pad * 2f + labelW + 12f + valueW;
		this.height = pad * 2f + LABELS.length * (HudStyle.textSize() + 4f) - 4f;
	}

	@Override
	protected void draw(GuiGraphics g, float partialTick, boolean preview) {
		HudStyle.panel(g, 0f, 0f, this.width, this.height);
		float pad = HudStyle.pad();
		float rowH = HudStyle.textSize() + 4f;
		for (int i = 0; i < LABELS.length; i++) {
			float cy = pad + i * rowH + HudStyle.textSize() * 0.5f;
			HudStyle.label(g, HudStyle.font(), LABELS[i], pad, cy, HudStyle.textSize(), HudStyle.textSecondary(), Text.Align.LEFT);
			HudStyle.label(g, HudStyle.fontStrong(), this.values[i], this.width - pad, cy, HudStyle.textSize(), HudStyle.text(), Text.Align.RIGHT);
		}
	}
}
