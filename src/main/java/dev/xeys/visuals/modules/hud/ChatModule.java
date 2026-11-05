package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.core.module.Category;
import dev.xeys.visuals.core.module.Module;
import dev.xeys.visuals.core.setting.BoolSetting;
import dev.xeys.visuals.core.setting.EnumSetting;
import dev.xeys.visuals.hud.HudStyle;
import dev.xeys.visuals.hud.vanilla.ChatFx;
import dev.xeys.visuals.ui.Icons;

/** Chat on a glass panel or in message bubbles, scrolling smoothly as messages arrive, with optional timestamps. */
public final class ChatModule extends Module {
	private final EnumSetting<ChatFx.Background> background = this.add(new EnumSetting<>("background", "Background", ChatFx.Background.PANEL)
		.describe("Vanilla keeps the original line backgrounds").onChange(v -> this.apply()).group("Chat"));
	private final BoolSetting smooth = this.add(new BoolSetting("smooth", "Smooth Scroll", true)
		.describe("New messages push the chat up gradually").onChange(v -> this.apply()).group("Chat"));
	private final BoolSetting timestamps = this.add(new BoolSetting("timestamps", "Timestamps", false)
		.describe("The time each new message arrived").onChange(v -> this.apply()).group("Chat"));

	public ChatModule() {
		super("chat", "Chat", Category.HUD, Icons.MESSAGE_SQUARE, "Glass chat, smooth scrolling and timestamps");
	}

	private void apply() {
		ChatFx.enabled = this.isEnabled();
		ChatFx.background = this.background.get();
		ChatFx.smoothScroll = this.smooth.on();
		ChatFx.timestamps = this.timestamps.on();
		ChatFx.radius = Math.min(HudStyle.radius(), 8f);
	}

	@Override
	protected void onEnable() {
		this.apply();
	}

	@Override
	protected void onDisable() {
		ChatFx.enabled = false;
	}
}
