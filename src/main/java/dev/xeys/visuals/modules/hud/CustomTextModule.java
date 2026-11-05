package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.core.setting.TextSetting;
import dev.xeys.visuals.hud.HudPosition;
import dev.xeys.visuals.hud.InfoHudModule;
import dev.xeys.visuals.ui.Icons;
import dev.xeys.visuals.util.Fmt;
import java.time.LocalTime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

/** Your own text on the HUD, with live placeholders: {fps}, {ping}, {time} and {name}. */
public final class CustomTextModule extends InfoHudModule {
	private final TextSetting text = this.add(new TextSetting("text", "Text", "XEYS VISUALS · {fps} fps", 80)
		.describe("Placeholders: {fps} {ping} {time} {name}").group("Text"));

	public CustomTextModule() {
		super("custom_text", "Custom Text", Icons.TEXT, "Your own text with live placeholders", "", 4f, HudPosition.Anchor.TOP_LEFT, 6f, 230f);
	}

	@Override
	protected void update(StringBuilder out, boolean preview) {
		String src = this.text.get();
		int i = 0;
		while (i < src.length()) {
			char c = src.charAt(i);
			if (c == '{') {
				int end = src.indexOf('}', i);
				if (end > i && this.placeholder(src, i + 1, end, out)) {
					i = end + 1;
					continue;
				}
			}
			out.append(c);
			i++;
		}
	}

	private boolean placeholder(String src, int from, int to, StringBuilder out) {
		Minecraft mc = Minecraft.getInstance();
		if (src.regionMatches(true, from, "fps", 0, 3) && to - from == 3) {
			out.append(mc.getFps());
		} else if (src.regionMatches(true, from, "ping", 0, 4) && to - from == 4) {
			PlayerInfo info = mc.player == null || mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
			out.append(info == null ? 0 : info.getLatency());
		} else if (src.regionMatches(true, from, "time", 0, 4) && to - from == 4) {
			LocalTime now = LocalTime.now();
			Fmt.pad2(out, now.getHour()).append(':');
			Fmt.pad2(out, now.getMinute());
		} else if (src.regionMatches(true, from, "name", 0, 4) && to - from == 4) {
			out.append(mc.getUser().getName());
		} else {
			return false;
		}
		return true;
	}
}
