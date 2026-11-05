package dev.xeys.visuals.hud.vanilla;

import dev.xeys.visuals.anim.Clock;
import dev.xeys.visuals.mixin.ChatComponentAccessor;
import dev.xeys.visuals.render.Draw;
import dev.xeys.visuals.theme.Theme;
import dev.xeys.visuals.util.Colors;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.ChatVisiblity;
import org.jspecify.annotations.Nullable;

/**
 * The restyled chat: a glass panel or a bubble per message behind vanilla's text, new messages that
 * push the chat up smoothly, and optional timestamps. The text itself stays vanilla's, so formatting,
 * click events and every character set work as before.
 */
public final class ChatFx {
	public enum Background {
		PANEL,
		BUBBLES,
		VANILLA
	}

	public static boolean enabled;
	public static Background background = Background.PANEL;
	public static boolean smoothScroll = true;
	public static boolean timestamps;
	public static float radius = 6f;

	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
	private static GuiMessage.@Nullable Line newest;
	/** How far below their places the lines are, in chat pixels; eases to zero. */
	private static float offset;
	/** The panel's top edge, eased so it does not jump as old lines fade. */
	private static float panelTop = Float.NaN;
	private static boolean clipped;

	private ChatFx() {
	}

	public static boolean replacesBackground() {
		return enabled && background != Background.VANILLA;
	}

	/** With the chat's pose pushed, right before vanilla lays out and draws its lines. */
	public static void beforeRender(ChatComponent chat, GuiGraphics g, Font font, int tick, boolean focused) {
		clipped = false;
		Minecraft mc = Minecraft.getInstance();
		if (!enabled || mc.options.chatVisibility().get() == ChatVisiblity.HIDDEN) {
			return;
		}
		ChatComponentAccessor access = (ChatComponentAccessor) chat;
		List<GuiMessage.Line> lines = access.xeys$trimmedMessages();
		if (lines.isEmpty()) {
			newest = null;
			panelTop = Float.NaN;
			return;
		}
		int scroll = access.xeys$scrollPos();
		float scale = (float) access.xeys$scale();
		int width = Mth.ceil(access.xeys$width() / scale);
		int bottom = Mth.floor((g.guiHeight() - 40) / scale);
		int lineHeight = (int) (9 * (mc.options.chatLineSpacing().get() + 1.0));
		GuiMessage.Line top = lines.get(0);
		if (smoothScroll && scroll == 0 && newest != null && top != newest) {
			int added = lines.indexOf(newest);
			if (added > 0) {
				offset = Math.min(offset + added * lineHeight, lineHeight * 6f);
			}
		}
		newest = top;
		offset = smoothScroll ? offset * (1f - Clock.smoothing(16f)) : 0f;
		if (offset < 0.05f) {
			offset = 0f;
		}
		float shift = offset * scale;
		int visible = Math.min(lines.size() - scroll, chat.getLinesPerPage());
		float opacity = mc.options.textBackgroundOpacity().get().floatValue();
		float left = 0f;
		float right = (width + 12) * scale;
		switch (background) {
			case PANEL -> drawPanel(g, lines, scroll, visible, tick, focused, bottom, lineHeight, scale, shift, left, right, opacity);
			case BUBBLES -> drawBubbles(g, font, lines, scroll, visible, tick, focused, bottom, lineHeight, scale, shift, opacity);
			case VANILLA -> {
			}
		}
		if (shift > 0f) {
			// While sliding, the newest line stays inside the chat instead of dipping below it.
			g.enableScissor(0, 0, g.guiWidth(), Mth.ceil(bottom * scale));
			clipped = true;
			g.pose().translate(0f, shift);
		}
	}

	/** After vanilla has drawn the lines. */
	public static void afterRender(GuiGraphics g) {
		if (clipped) {
			g.disableScissor();
			clipped = false;
		}
	}

	private static void drawPanel(GuiGraphics g, List<GuiMessage.Line> lines, int scroll, int visible, int tick, boolean focused, int bottom,
								  int lineHeight, float scale, float shift, float left, float right, float opacity) {
		float alpha = 0f;
		int topLine = -1;
		for (int k = 0; k < visible; k++) {
			float a = focused ? 1f : timeAlpha(tick, lines.get(k + scroll));
			if (a > 0.004f) {
				alpha = Math.max(alpha, a);
				topLine = k;
			}
		}
		if (topLine < 0) {
			panelTop = Float.NaN;
			return;
		}
		float bottomY = bottom * scale + shift + 2f;
		float target = (bottom - (topLine + 1) * lineHeight) * scale + shift - 2f;
		panelTop = Float.isNaN(panelTop) ? target : panelTop + (target - panelTop) * Clock.smoothing(18f);
		float a = alpha * (0.45f + 0.55f * opacity);
		Draw.glass(g, left + 1f, panelTop, right - left - 2f, bottomY - panelTop, Colors.withAlpha(0x060607, 0.5f + 0.35f * opacity))
			.radius(radius).alpha(a).border(0.75f, Theme.GLASS_BORDER).borderFade(0.3f).submit();
	}

	private static void drawBubbles(GuiGraphics g, Font font, List<GuiMessage.Line> lines, int scroll, int visible, int tick, boolean focused,
									int bottom, int lineHeight, float scale, float shift, float opacity) {
		int k = 0;
		while (k < visible) {
			// A message's lines run upward from the one that ends it.
			int first = k;
			int textWidth = font.width(lines.get(k + scroll).content());
			while (k + 1 < visible && !lines.get(k + 1 + scroll).endOfEntry()) {
				k++;
				textWidth = Math.max(textWidth, font.width(lines.get(k + scroll).content()));
			}
			float a = focused ? 1f : timeAlpha(tick, lines.get(first + scroll));
			if (a > 0.004f) {
				float y1 = (bottom - first * lineHeight) * scale + shift - 1f;
				float y0 = (bottom - (k + 1) * lineHeight) * scale + shift + 1f;
				float x0 = 1f * scale;
				float x1 = (4f + textWidth + 4f) * scale;
				Draw.rect(g, x0, y0, x1 - x0, y1 - y0).radius(Math.min(radius, (y1 - y0) * 0.5f))
					.color(Colors.withAlpha(0x09090B, (0.55f + 0.4f * opacity) * a)).border(0.75f, Colors.withAlpha(0xFFFFFF, 0.08f * a)).submit();
			}
			k++;
		}
	}

	/** Vanilla's fade for unfocused chat: full for ten seconds, then gone over the last second. */
	private static float timeAlpha(int tick, GuiMessage.Line line) {
		double d = (1.0 - (tick - line.addedTime()) / 200.0) * 10.0;
		d = Mth.clamp(d, 0.0, 1.0);
		return (float) (d * d);
	}

	/** Prefixes a new message with the time it arrived. */
	public static Component stamp(Component message) {
		if (!enabled || !timestamps) {
			return message;
		}
		return Component.empty().append(Component.literal(LocalTime.now().format(TIME) + " ").withStyle(ChatFormatting.DARK_GRAY)).append(message);
	}
}
