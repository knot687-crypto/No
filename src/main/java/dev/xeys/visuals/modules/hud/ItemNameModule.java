package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.core.module.Category;
import dev.xeys.visuals.core.module.Module;
import dev.xeys.visuals.core.setting.BoolSetting;
import dev.xeys.visuals.mixin.GuiAccessor;
import dev.xeys.visuals.render.Draw;
import dev.xeys.visuals.theme.Theme;
import dev.xeys.visuals.ui.Icons;
import dev.xeys.visuals.util.Colors;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

/** The name of a newly selected item on a glass pill with its icon, rising in and fading out. */
public final class ItemNameModule extends Module {
	private final BoolSetting icon = this.add(new BoolSetting("icon", "Item Icon", true).group("Item Name"));
	private ItemStack named = ItemStack.EMPTY;
	private Component name = Component.empty();
	private int nameWidth;

	public ItemNameModule() {
		super("item_name", "Item Name", Category.HUD, Icons.PACKAGE, "Selected item names on a glass pill");
		HudElementRegistry.replaceElement(VanillaHudElements.HELD_ITEM_TOOLTIP, vanilla -> (g, delta) -> {
			if (this.isEnabled()) {
				this.render(g);
			} else {
				vanilla.render(g, delta);
			}
		});
	}

	private void render(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance();
		GuiAccessor gui = (GuiAccessor) mc.gui;
		int timer = gui.xeys$toolHighlightTimer();
		ItemStack stack = gui.xeys$lastToolHighlight();
		if (timer <= 0 || stack.isEmpty() || mc.gameMode == null) {
			return;
		}
		Font font = mc.font;
		if (stack != this.named) {
			// Built once per selection, as vanilla styles it: rarity color, italic when renamed.
			MutableComponent text = Component.empty().append(stack.getHoverName()).withStyle(stack.getRarity().color());
			if (stack.has(DataComponents.CUSTOM_NAME)) {
				text.withStyle(ChatFormatting.ITALIC);
			}
			this.name = text;
			this.nameWidth = font.width(text);
			this.named = stack;
		}
		float alpha = Math.min(1f, timer / 10f);
		int shown = (int) (40.0 * mc.options.notificationDisplayTime().get());
		float rise = Math.min(1f, (shown - timer) / 4f);
		float dy = (1f - rise) * (1f - rise) * 4f;
		boolean withIcon = this.icon.on();
		float iconW = withIcon ? 12f : 0f;
		float w = this.nameWidth + iconW + 12f;
		float cx = g.guiWidth() * 0.5f;
		float y = g.guiHeight() - 59f + dy + (mc.gameMode.canHurtPlayer() ? 0f : 14f);
		float x = cx - w * 0.5f;
		Draw.glass(g, x, y - 3f, w, 15f, Colors.withAlpha(0x060607, 0.78f)).radius(7.5f).alpha(alpha).border(0.75f, Theme.GLASS_BORDER).submit();
		if (withIcon) {
			g.pose().pushMatrix();
			g.pose().translate(x + 5f, y - 0.5f);
			g.pose().scale(0.625f, 0.625f);
			g.renderItem(stack, 0, 0);
			g.pose().popMatrix();
		}
		g.drawString(font, this.name, Math.round(x + 6f + iconW), Math.round(y + 0.5f), Colors.withAlpha(0xFFFFFF, alpha), true);
	}
}
