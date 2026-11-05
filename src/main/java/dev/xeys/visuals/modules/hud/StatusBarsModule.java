package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.anim.Clock;
import dev.xeys.visuals.core.module.Category;
import dev.xeys.visuals.core.module.Module;
import dev.xeys.visuals.core.setting.BoolSetting;
import dev.xeys.visuals.core.setting.EnumSetting;
import dev.xeys.visuals.hud.HudStyle;
import dev.xeys.visuals.render.Draw;
import dev.xeys.visuals.render.text.Text;
import dev.xeys.visuals.ui.Icons;
import dev.xeys.visuals.util.Colors;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Health, armor, hunger, air and mount health as slim bars in vanilla's places above the hotbar, with a
 * trail that shows recent damage and the numbers beside them.
 */
public final class StatusBarsModule extends Module {
	public enum Numbers {
		NONE,
		VALUE,
		VALUE_AND_MAX
	}

	private static final float WIDTH = 81f;
	private static final float HEIGHT = 5f;

	private final EnumSetting<Numbers> numbers = this.add(new EnumSetting<>("numbers", "Numbers", Numbers.VALUE).group("Bars"));
	private final BoolSetting damageTrail = this.add(new BoolSetting("trail", "Damage Trail", true)
		.describe("Lost health lingers briefly before draining away").group("Bars"));
	private final StringBuilder text = new StringBuilder(16);
	private float trail = -1f;
	private float trailHold;
	private float lastHealth = -1f;
	private float healFlash;

	public StatusBarsModule() {
		super("status_bars", "Status Bars", Category.HUD, Icons.HEART_PULSE, "Slim health, armor, hunger and air bars");
		this.replace(VanillaHudElements.HEALTH_BAR, this::health);
		this.replace(VanillaHudElements.ARMOR_BAR, this::armor);
		this.replace(VanillaHudElements.FOOD_BAR, this::food);
		this.replace(VanillaHudElements.AIR_BAR, this::air);
		this.replace(VanillaHudElements.MOUNT_HEALTH, this::mount);
	}

	private interface Part {
		void draw(GuiGraphics g, Player player);
	}

	private void replace(Identifier id, Part part) {
		HudElementRegistry.replaceElement(id, vanilla -> (HudElement) (g, delta) -> {
			Minecraft mc = Minecraft.getInstance();
			if (this.isEnabled() && mc.getCameraEntity() instanceof Player player) {
				part.draw(g, player);
			} else {
				vanilla.render(g, delta);
			}
		});
	}

	private void health(GuiGraphics g, Player player) {
		float max = Math.max(1f, player.getMaxHealth());
		float health = Math.min(player.getHealth(), max);
		float absorption = player.getAbsorptionAmount();
		float total = max + absorption;
		// The trail holds the old health for a moment after a hit, then drains to the new value.
		float dt = Clock.delta();
		if (this.trail < 0f || !this.damageTrail.on()) {
			this.trail = health;
		}
		if (this.lastHealth >= 0f && health < this.lastHealth) {
			this.trailHold = 0.45f;
		} else if (this.lastHealth >= 0f && health > this.lastHealth + 0.01f) {
			this.healFlash = 1f;
		}
		this.lastHealth = health;
		if (health >= this.trail) {
			this.trail = health;
		} else if (this.trailHold > 0f) {
			this.trailHold -= dt;
		} else {
			this.trail = Math.max(health, this.trail - Math.max(1.5f, (this.trail - health) * 3f) * dt);
		}
		this.healFlash = Math.max(0f, this.healFlash - dt * 2.5f);

		int c0;
		int c1;
		if (player.hasEffect(MobEffects.WITHER)) {
			c0 = 0xFF3F3F46;
			c1 = 0xFF71717A;
		} else if (player.hasEffect(MobEffects.POISON)) {
			c0 = 0xFF4D7C0F;
			c1 = 0xFF84CC16;
		} else if (player.isFullyFrozen()) {
			c0 = 0xFF38BDF8;
			c1 = 0xFFBAE6FD;
		} else {
			c0 = 0xFFB91C1C;
			c1 = 0xFFF87171;
		}
		float x = g.guiWidth() / 2f - 91f;
		float y = g.guiHeight() - 39f + 2f;
		this.track(g, x, y);
		float trailW = WIDTH * this.trail / total;
		float healthW = WIDTH * health / total;
		if (trailW > healthW + 0.25f) {
			this.fill(g, x, y, trailW, 0xFFFDE68A, 0xFFFECACA, 0.9f);
		}
		this.fill(g, x, y, healthW, c0, c1, 1f);
		if (absorption > 0f) {
			float aw = WIDTH * absorption / total;
			Draw.rect(g, x + healthW, y, aw, HEIGHT).radius(HEIGHT * 0.5f).gradientH(0xFFD97706, 0xFFFCD34D).submit();
		}
		if (this.healFlash > 0f) {
			Draw.glow(g, x, y, Math.max(healthW, 2f), HEIGHT, HEIGHT * 0.5f, 4f, 0f, Colors.withAlpha(0x86EFAC, 0.5f * this.healFlash));
		}
		if (health <= max * 0.25f) {
			// Low health: the bar breathes brighter.
			float pulse = 0.5f + 0.5f * (float) Math.sin(Clock.time() * 6.0);
			Draw.glow(g, x, y, Math.max(healthW, 2f), HEIGHT, HEIGHT * 0.5f, 5f, 0f, Colors.withAlpha(0xF87171, 0.35f * pulse));
		}
		this.number(g, x - 3f, y, (int) Math.ceil(health + absorption), (int) Math.ceil(max), Text.Align.RIGHT,
			absorption > 0f ? 0xFFFCD34D : 0xFFFECACA);
	}

	private void armor(GuiGraphics g, Player player) {
		int armor = player.getArmorValue();
		if (armor <= 0) {
			return;
		}
		float x = g.guiWidth() / 2f - 91f;
		float y = g.guiHeight() - 49f + 2f;
		this.track(g, x, y);
		this.fill(g, x, y, WIDTH * Math.min(1f, armor / 20f), 0xFF64748B, 0xFFCBD5E1, 1f);
		this.number(g, x - 3f, y, armor, 20, Text.Align.RIGHT, 0xFFE2E8F0);
	}

	private void food(GuiGraphics g, Player player) {
		int food = player.getFoodData().getFoodLevel();
		float x = g.guiWidth() / 2f + 10f;
		float y = g.guiHeight() - 39f + 2f;
		this.track(g, x, y);
		boolean hungry = player.hasEffect(MobEffects.HUNGER);
		float w = WIDTH * food / 20f;
		this.fill(g, x + WIDTH - w, y, w, hungry ? 0xFFA3E635 : 0xFFFBBF24, hungry ? 0xFF4D7C0F : 0xFFD97706, 1f);
		if (player.getFoodData().getSaturationLevel() <= 0f && food < 20) {
			// Like vanilla's shaking icons: no saturation left, the bar flickers faintly.
			float pulse = 0.5f + 0.5f * (float) Math.sin(Clock.time() * 9.0);
			Draw.glow(g, x + WIDTH - w, y, Math.max(w, 2f), HEIGHT, HEIGHT * 0.5f, 3f, 0f, Colors.withAlpha(0xFBBF24, 0.25f * pulse));
		}
		this.number(g, x + WIDTH + 3f, y, food, 20, Text.Align.LEFT, 0xFFFDE68A);
	}

	private void air(GuiGraphics g, Player player) {
		int max = player.getMaxAirSupply();
		int air = Math.clamp(player.getAirSupply(), 0, max);
		if (!player.isEyeInFluid(FluidTags.WATER) && air >= max) {
			return;
		}
		float x = g.guiWidth() / 2f + 10f;
		float y = g.guiHeight() - 49f + 2f;
		this.track(g, x, y);
		float w = WIDTH * air / Math.max(1f, max);
		this.fill(g, x + WIDTH - w, y, w, 0xFF7DD3FC, 0xFF0EA5E9, 1f);
		this.number(g, x + WIDTH + 3f, y, (int) Math.ceil(air / 30f), Math.max(1, max / 30), Text.Align.LEFT, 0xFFBAE6FD);
	}

	private void mount(GuiGraphics g, Player player) {
		if (!(player.getVehicle() instanceof LivingEntity mount) || !mount.showVehicleHealth()) {
			return;
		}
		float max = Math.max(1f, mount.getMaxHealth());
		float health = Math.min(mount.getHealth(), max);
		float x = g.guiWidth() / 2f + 10f;
		float y = g.guiHeight() - 39f + 2f;
		this.track(g, x, y);
		float w = WIDTH * health / max;
		this.fill(g, x + WIDTH - w, y, w, 0xFFFB7185, 0xFFE11D48, 1f);
		this.number(g, x + WIDTH + 3f, y, (int) Math.ceil(health), (int) Math.ceil(max), Text.Align.LEFT, 0xFFFECDD3);
	}

	private void track(GuiGraphics g, float x, float y) {
		Draw.rect(g, x - 1f, y - 1f, WIDTH + 2f, HEIGHT + 2f).radius((HEIGHT + 2f) * 0.5f).color(Colors.withAlpha(0x050505, 0.62f))
			.border(0.5f, Colors.withAlpha(0xFFFFFF, 0.1f)).submit();
	}

	private void fill(GuiGraphics g, float x, float y, float w, int from, int to, float alpha) {
		if (w <= 0.05f) {
			return;
		}
		Draw.rect(g, x, y, Math.max(w, HEIGHT), HEIGHT).radius(HEIGHT * 0.5f).gradientH(from, to).alpha(alpha).submit();
	}

	private void number(GuiGraphics g, float x, float barY, int value, int max, Text.Align align, int color) {
		if (this.numbers.get() == Numbers.NONE) {
			return;
		}
		this.text.setLength(0);
		this.text.append(value);
		if (this.numbers.get() == Numbers.VALUE_AND_MAX) {
			this.text.append('/').append(max);
		}
		HudStyle.label(g, HudStyle.fontStrong(), this.text, x, barY + HEIGHT * 0.5f, 6f, color, align);
	}

	@Override
	protected void onEnable() {
		this.trail = -1f;
		this.lastHealth = -1f;
	}
}
