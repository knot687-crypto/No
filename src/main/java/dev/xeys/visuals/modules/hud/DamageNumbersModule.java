package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.anim.Clock;
import dev.xeys.visuals.core.combat.HitTracker;
import dev.xeys.visuals.core.event.Events;
import dev.xeys.visuals.core.module.Category;
import dev.xeys.visuals.core.module.Module;
import dev.xeys.visuals.core.setting.BoolSetting;
import dev.xeys.visuals.core.setting.NumberSetting;
import dev.xeys.visuals.hud.HudStyle;
import dev.xeys.visuals.render.text.Text;
import dev.xeys.visuals.render.world.ScreenSpace;
import dev.xeys.visuals.ui.Icons;
import dev.xeys.visuals.util.Colors;
import dev.xeys.visuals.util.Fmt;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Damage (and healing) pops up as numbers over creatures as their health changes: they rise, drift and
 * fade. Criticals you land show in gold. The numbers come from the health the game already shows.
 */
public final class DamageNumbersModule extends Module implements Events.ClientTick, Events.Overlay {
	private static final int MAX = 64;
	private static final double RANGE = 32.0;
	private static final float LIFE = 1.1f;

	private final BoolSetting heals = this.add(new BoolSetting("heals", "Healing", true).describe("Green numbers when health returns")
		.group("Numbers"));
	private final NumberSetting size = this.add(new NumberSetting("size", "Size", 100f, 50f, 200f, 5f).unit("%").group("Numbers"));
	private final double[] x = new double[MAX];
	private final double[] y = new double[MAX];
	private final double[] z = new double[MAX];
	private final float[] value = new float[MAX];
	private final float[] drift = new float[MAX];
	private final double[] born = new double[MAX];
	private final int[] color = new int[MAX];
	private final float[] screen = new float[3];
	private final StringBuilder text = new StringBuilder(8);
	private Int2FloatOpenHashMap health = new Int2FloatOpenHashMap();
	private Int2FloatOpenHashMap next = new Int2FloatOpenHashMap();
	private int critTarget = -1;
	private double critAt = -10.0;
	private int cursor;
	private ClientLevel level;

	public DamageNumbersModule() {
		super("damage_numbers", "Damage Numbers", Category.HUD, Icons.HASH, "Numbers rise over creatures as they take damage");
		this.health.defaultReturnValue(-1f);
		this.next.defaultReturnValue(-1f);
		HitTracker.listen((target, kind) -> {
			if (kind == HitTracker.Kind.CRITICAL) {
				this.critTarget = target.getId();
				this.critAt = Clock.time();
			}
		});
	}

	@Override
	public void onClientTick() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (mc.level == null || player == null) {
			return;
		}
		if (mc.level != this.level) {
			// A new world: entity ids start over.
			this.level = mc.level;
			this.health.clear();
		}
		this.next.clear();
		for (Entity entity : mc.level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity living) || entity == player || entity.distanceToSqr(player) > RANGE * RANGE) {
				continue;
			}
			float now = living.getHealth();
			float before = this.health.get(entity.getId());
			this.next.put(entity.getId(), now);
			if (before < 0f) {
				continue;
			}
			float change = now - before;
			if (change <= -0.05f) {
				boolean crit = entity.getId() == this.critTarget && Clock.time() - this.critAt < 0.5;
				this.spawn(living, -change, crit ? 0xFFFCD34D : 0xFFFFFFFF);
			} else if (change >= 0.05f && this.heals.on() && living.isAlive()) {
				this.spawn(living, change, 0xFF86EFAC);
			}
		}
		Int2FloatOpenHashMap swap = this.health;
		this.health = this.next;
		this.next = swap;
	}

	private void spawn(LivingEntity entity, float amount, int argb) {
		int i = this.cursor;
		this.cursor = (this.cursor + 1) % MAX;
		this.x[i] = entity.getX();
		this.y[i] = entity.getY() + entity.getBbHeight() + 0.15;
		this.z[i] = entity.getZ();
		this.value[i] = amount;
		this.drift[i] = (float) (Math.sin(Clock.time() * 37.0 + i) * 0.35);
		this.born[i] = Clock.time();
		this.color[i] = argb;
	}

	@Override
	public void renderOverlay(GuiGraphics g, float partialTick) {
		double now = Clock.time();
		float base = 9f * this.size.value() / 100f;
		for (int i = 0; i < MAX; i++) {
			float age = (float) (now - this.born[i]);
			if (this.born[i] == 0.0 || age > LIFE) {
				continue;
			}
			float t = age / LIFE;
			// Rise quickly, then slow; drift a little sideways.
			double rise = 0.9 * (1.0 - (1.0 - t) * (1.0 - t));
			if (!ScreenSpace.project(this.x[i] + this.drift[i] * t, this.y[i] + rise, this.z[i], this.screen)) {
				continue;
			}
			float distance = Math.max(1f, this.screen[2]);
			float size = Math.max(5f, Math.min(base * 1.6f, base * 6f / distance));
			// Each number pops in a little large and settles.
			float pop = t < 0.12f ? 1.25f - 0.25f * (t / 0.12f) : 1f;
			float alpha = t < 0.7f ? 1f : 1f - (t - 0.7f) / 0.3f;
			this.text.setLength(0);
			boolean heal = this.color[i] == 0xFF86EFAC;
			if (heal) {
				this.text.append('+');
			}
			float v = this.value[i];
			if (Math.abs(v - Math.round(v)) < 0.05f) {
				this.text.append(Math.round(v));
			} else {
				Fmt.fixed(this.text, v, 1);
			}
			float s = size * pop;
			float w = HudStyle.fontStrong().width(this.text, s);
			Text.outlined(g, HudStyle.fontStrong(), this.text, this.screen[0] - w * 0.5f, this.screen[1], s, Colors.mulAlpha(this.color[i], alpha), 1.2f,
				Colors.withAlpha(0x000000, 0.7f * alpha), 0f);
		}
	}

	@Override
	public boolean aboveHud() {
		return false;
	}

	@Override
	protected void onDisable() {
		this.health.clear();
		Arrays.fill(this.born, 0.0);
	}
}
