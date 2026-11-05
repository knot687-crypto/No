package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.anim.Clock;
import dev.xeys.visuals.core.module.Category;
import dev.xeys.visuals.core.module.Module;
import dev.xeys.visuals.core.setting.BoolSetting;
import dev.xeys.visuals.core.setting.ColorSetting;
import dev.xeys.visuals.core.setting.EnumSetting;
import dev.xeys.visuals.core.setting.NumberSetting;
import dev.xeys.visuals.render.Draw;
import dev.xeys.visuals.ui.Icons;
import dev.xeys.visuals.util.Colors;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameType;

/**
 * A crosshair drawn with crisp shapes instead of vanilla's texture: crosses, dots, rings, brackets and
 * more, with an outline, a color for when you aim at a creature, and an optional gap that opens while
 * you move. Vanilla's own crosshair returns for spectators and the debug crosshair.
 */
public final class CrosshairModule extends Module {
	public enum Style {
		CROSS,
		DOT,
		CIRCLE,
		CIRCLE_DOT,
		T_SHAPE,
		X_SHAPE,
		CHEVRON,
		BRACKETS
	}

	private final EnumSetting<Style> style = this.add(new EnumSetting<>("style", "Style", Style.CROSS).group("Shape"));
	private final NumberSetting size = this.add(new NumberSetting("size", "Length", 5f, 1f, 16f, 0.5f).unit(" px").decimals(1).group("Shape"));
	private final NumberSetting gap = this.add(new NumberSetting("gap", "Gap", 2f, 0f, 10f, 0.5f).unit(" px").decimals(1).group("Shape"));
	private final NumberSetting thickness = this.add(new NumberSetting("thickness", "Thickness", 1f, 0.5f, 4f, 0.5f).unit(" px").decimals(1)
		.group("Shape"));
	private final BoolSetting dot = this.add(new BoolSetting("dot", "Center Dot", false).group("Shape"));
	private final ColorSetting color = this.add(new ColorSetting("color", "Color", 0xFFFFFFFF).group("Color"));
	private final BoolSetting outline = this.add(new BoolSetting("outline", "Outline", true).describe("A thin dark edge, visible on bright skies")
		.group("Color"));
	private final BoolSetting targetTint = this.add(new BoolSetting("target_tint", "Target Color", true)
		.describe("Change color while aiming at a creature").group("Color"));
	private final ColorSetting targetColor = this.add(new ColorSetting("target_color", "On Target", 0xFFF87171).visibleWhen(this.targetTint::on)
		.group("Color"));
	private final BoolSetting dynamic = this.add(new BoolSetting("dynamic", "Dynamic Gap", true)
		.describe("The gap opens while you move, jump and recover from attacks").group("Motion"));
	private float spread;
	private float tint;

	public CrosshairModule() {
		super("crosshair", "Crosshair", Category.HUD, Icons.CROSSHAIR, "Custom crosshair shapes, colors and dynamic gap");
		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (g, delta) -> {
			if (this.isEnabled() && this.drawsCrosshair()) {
				this.render(g, delta);
			} else {
				vanilla.render(g, delta);
			}
		});
	}

	/** Spectators and the 3D debug crosshair keep vanilla's rules. */
	private boolean drawsCrosshair() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null && mc.gameMode != null && mc.gameMode.getPlayerMode() != GameType.SPECTATOR
			&& !mc.debugEntries.isCurrentlyEnabled(DebugScreenEntries.THREE_DIMENSIONAL_CROSSHAIR);
	}

	private void render(GuiGraphics g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (!mc.options.getCameraType().isFirstPerson() || player == null) {
			return;
		}
		float k = Clock.smoothing(14f);
		float target = 0f;
		if (this.dynamic.on()) {
			target += Math.min(3f, (float) player.getDeltaMovement().horizontalDistance() * 14f);
			if (!player.onGround() && !player.getAbilities().flying) {
				target += 2.5f;
			}
			target += (1f - player.getAttackStrengthScale(0f)) * 3f;
		}
		this.spread += (target - this.spread) * k;
		boolean onTarget = mc.crosshairPickEntity instanceof LivingEntity living && living.isAlive();
		this.tint += ((this.targetTint.on() && onTarget ? 1f : 0f) - this.tint) * k;

		// Snap the center to the physical pixel grid so one-pixel lines stay crisp.
		float scale = (float) mc.getWindow().getGuiScale();
		float px = 1f / scale;
		int tPx = Math.max(1, Math.round(this.thickness.value() * scale));
		float t = tPx * px;
		float half = (tPx % 2 == 1) ? 0.5f : 0f;
		float cx = (Math.floorDiv(mc.getWindow().getWidth(), 2) + half) * px;
		float cy = (Math.floorDiv(mc.getWindow().getHeight(), 2) + half) * px;
		float gap = Math.round((this.gap.value() + this.spread) * scale) * px;
		float len = Math.round(this.size.value() * scale) * px;
		int main = Colors.lerp(this.color.color(), this.targetColor.color(), this.tint);
		if (this.outline.on()) {
			this.shape(g, cx, cy, gap, len, t, px, Colors.withAlpha(0x000000, 0.55f * Colors.alpha(main) / 255f), true);
		}
		this.shape(g, cx, cy, gap, len, t, px, main, false);
		if (mc.options.attackIndicator().get() == AttackIndicatorStatus.CROSSHAIR) {
			this.attackIndicator(g, player, cx, cy, gap, len, px, main);
		}
	}

	/** One pass of the shape; the outline pass is the same shape grown by a pixel on every side. */
	private void shape(GuiGraphics g, float cx, float cy, float gap, float len, float t, float px, int color, boolean outline) {
		float o = outline ? px : 0f;
		float h = t * 0.5f;
		switch (this.style.get()) {
			case CROSS -> {
				this.bar(g, cx - gap - len - o, cy - h - o, len + o * 2f, t + o * 2f, color);
				this.bar(g, cx + gap - o, cy - h - o, len + o * 2f, t + o * 2f, color);
				this.bar(g, cx - h - o, cy - gap - len - o, t + o * 2f, len + o * 2f, color);
				this.bar(g, cx - h - o, cy + gap - o, t + o * 2f, len + o * 2f, color);
			}
			case T_SHAPE -> {
				this.bar(g, cx - gap - len - o, cy - h - o, len + o * 2f, t + o * 2f, color);
				this.bar(g, cx + gap - o, cy - h - o, len + o * 2f, t + o * 2f, color);
				this.bar(g, cx - h - o, cy + gap - o, t + o * 2f, len + o * 2f, color);
			}
			case DOT -> Draw.circle(g, cx, cy, Math.max(t, 1.2f) + o, color);
			case CIRCLE -> Draw.ring(g, cx, cy, gap + len * 0.5f + h, t + o * 2f, color);
			case CIRCLE_DOT -> {
				Draw.ring(g, cx, cy, gap + len * 0.5f + h, t + o * 2f, color);
				Draw.circle(g, cx, cy, Math.max(t, 1f) + o, color);
			}
			case X_SHAPE -> {
				float d = (gap + len) * 0.7071f;
				float s = gap * 0.7071f;
				float w = t + o * 2f;
				Draw.line(g, cx - d, cy - d, cx - s, cy - s, w, color);
				Draw.line(g, cx + s, cy - s, cx + d, cy - d, w, color);
				Draw.line(g, cx - d, cy + d, cx - s, cy + s, w, color);
				Draw.line(g, cx + s, cy + s, cx + d, cy + d, w, color);
			}
			case CHEVRON -> {
				float d = len * 0.7071f;
				float w = t + o * 2f;
				Draw.line(g, cx - d, cy + gap + d, cx, cy + gap, w, color);
				Draw.line(g, cx, cy + gap, cx + d, cy + gap + d, w, color);
			}
			case BRACKETS -> {
				float r = gap + len;
				float arm = Math.max(len * 0.6f, 2f * px);
				float w = t + o * 2f;
				// An L at each corner, its arms reaching toward the center.
				for (int sx = -1; sx <= 1; sx += 2) {
					for (int sy = -1; sy <= 1; sy += 2) {
						float x = cx + sx * r;
						float y = cy + sy * r;
						this.bar(g, Math.min(x, x - sx * arm) - h - o, y - h - o, arm + t + o * 2f, w, color);
						this.bar(g, x - h - o, Math.min(y, y - sy * arm) - h - o, w, arm + t + o * 2f, color);
					}
				}
			}
		}
		if (this.dot.on() && this.style.get() != Style.DOT && this.style.get() != Style.CIRCLE_DOT) {
			Draw.circle(g, cx, cy, Math.max(t * 0.75f, px) + o, color);
		}
	}

	private void bar(GuiGraphics g, float x, float y, float w, float h, int color) {
		Draw.rect(g, x, y, w, h, 0f, color);
	}

	/** Vanilla's attack indicator as a slim bar under the crosshair, or a dot once a target can be hit. */
	private void attackIndicator(GuiGraphics g, LocalPlayer player, float cx, float cy, float gap, float len, float px, int color) {
		Minecraft mc = Minecraft.getInstance();
		float f = player.getAttackStrengthScale(0f);
		float y = cy + gap + len + 4f;
		if (f >= 1f) {
			if (mc.crosshairPickEntity instanceof LivingEntity living && living.isAlive() && player.getCurrentItemAttackStrengthDelay() > 5f) {
				Draw.circle(g, cx, y + 1f, 1.5f, color);
			}
			return;
		}
		float w = 14f;
		Draw.rect(g, cx - w * 0.5f, y, w, 2f, 1f, Colors.withAlpha(0x000000, 0.45f));
		Draw.rect(g, cx - w * 0.5f, y, Math.max(2f, w * f), 2f, 1f, color);
	}
}
