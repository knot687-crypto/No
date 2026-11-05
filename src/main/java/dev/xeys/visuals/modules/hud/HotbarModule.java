package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.anim.Spring;
import dev.xeys.visuals.core.module.Category;
import dev.xeys.visuals.core.module.Module;
import dev.xeys.visuals.core.setting.BoolSetting;
import dev.xeys.visuals.core.setting.EnumSetting;
import dev.xeys.visuals.hud.HudStyle;
import dev.xeys.visuals.mixin.GuiAccessor;
import dev.xeys.visuals.render.Draw;
import dev.xeys.visuals.render.text.Text;
import dev.xeys.visuals.ui.Icons;
import dev.xeys.visuals.util.Colors;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The hotbar as a glass bar with a selection that glides between slots. Slots sit exactly where
 * vanilla's do, so items, counts, durability bars and the pickup bounce are vanilla's own.
 */
public final class HotbarModule extends Module {
	public enum Selection {
		GLOW,
		OUTLINE,
		UNDERLINE
	}

	private static final String[] NUMBERS = {"1", "2", "3", "4", "5", "6", "7", "8", "9"};

	private final EnumSetting<Selection> selection = this.add(new EnumSetting<>("selection", "Selection", Selection.GLOW).group("Look"));
	private final BoolSetting dividers = this.add(new BoolSetting("dividers", "Dividers", true).describe("Hairlines between slots").group("Look"));
	private final BoolSetting numbers = this.add(new BoolSetting("numbers", "Slot Numbers", false).group("Look"));
	private final Spring slide = new Spring(0f, 520f, 0.85f);
	private boolean placed;

	public HotbarModule() {
		super("hotbar", "Hotbar", Category.HUD, Icons.LAYOUT_GRID, "A glass hotbar with a gliding selection");
		HudElementRegistry.replaceElement(VanillaHudElements.HOTBAR, vanilla -> (g, delta) -> {
			if (this.isEnabled()) {
				this.render(g, delta);
			} else {
				vanilla.render(g, delta);
			}
		});
	}

	private void render(GuiGraphics g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (!(mc.getCameraEntity() instanceof Player player)) {
			return;
		}
		GuiAccessor gui = (GuiAccessor) mc.gui;
		int cx = g.guiWidth() / 2;
		int bottom = g.guiHeight();
		float left = cx - 91;
		float top = bottom - 22;
		float radius = Math.min(HudStyle.radius(), 7f);
		HudStyle.panel(g, left, top, 182f, 22f, radius);

		int selected = player.getInventory().getSelectedSlot();
		float target = left + 1f + selected * 20f;
		if (!this.placed) {
			this.slide.snap(target);
			this.placed = true;
		} else {
			this.slide.target(target);
		}
		float sx = this.slide.get();
		int accent = HudStyle.accent();
		switch (this.selection.get()) {
			case GLOW -> {
				Draw.glow(g, sx + 1f, top + 2f, 18f, 18f, radius - 1f, 6f, 0f, Colors.withAlpha(accent, 0.28f));
				Draw.rect(g, sx + 1f, top + 2f, 18f, 18f).radius(radius - 2f).color(Colors.withAlpha(0xFFFFFF, 0.1f))
					.border(1f, Colors.withAlpha(accent, 0.9f)).submit();
			}
			case OUTLINE -> Draw.outline(g, sx + 1f, top + 2f, 18f, 18f, radius - 2f, 1f, Colors.withAlpha(accent, 0.95f));
			case UNDERLINE -> Draw.rect(g, sx + 4f, top + 19f, 12f, 1.5f, 0.75f, accent);
		}
		if (this.dividers.on()) {
			int line = Colors.withAlpha(0xFFFFFF, 0.07f);
			for (int m = 1; m < 9; m++) {
				Draw.rect(g, left + 1f + m * 20f - 0.25f, top + 6f, 0.5f, 10f, 0f, line);
			}
		}
		int seed = 1;
		for (int m = 0; m < 9; m++) {
			gui.xeys$renderSlot(g, cx - 90 + m * 20 + 2, bottom - 19, delta, player, player.getInventory().getItem(m), seed++);
		}
		if (this.numbers.on()) {
			int faint = Colors.withAlpha(0xFFFFFF, 0.45f);
			for (int m = 0; m < 9; m++) {
				Text.draw(g, HudStyle.font(), NUMBERS[m], left + 3f + m * 20f, top + 7f, 5.5f, faint);
			}
		}

		HumanoidArm offSide = player.getMainArm().getOpposite();
		ItemStack off = player.getOffhandItem();
		if (!off.isEmpty()) {
			float ox = offSide == HumanoidArm.LEFT ? left - 26f : cx + 91 + 4f;
			HudStyle.panel(g, ox, top, 22f, 22f, radius);
			gui.xeys$renderSlot(g, offSide == HumanoidArm.LEFT ? cx - 91 - 23 : cx + 91 + 7, bottom - 19, delta, player, off, seed);
		}
		if (mc.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR && mc.player != null) {
			float f = mc.player.getAttackStrengthScale(0f);
			if (f < 1f) {
				// Opposite the off hand, as in vanilla.
				float ix = offSide == HumanoidArm.RIGHT ? left - 13f : cx + 91 + 13f;
				float iy = bottom - 11f;
				Draw.ring(g, ix, iy, 6f, 2f, Colors.withAlpha(0x000000, 0.5f));
				Draw.arc(g, ix, iy, 6f, 2f, -90f, 360f * f).color(accent).submit();
			}
		}
	}

	@Override
	protected void onEnable() {
		this.placed = false;
	}
}
