package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.anim.Clock;
import dev.xeys.visuals.hud.HudModule;
import dev.xeys.visuals.hud.HudPosition;
import dev.xeys.visuals.hud.HudStyle;
import dev.xeys.visuals.mixin.MusicManagerAccessor;
import dev.xeys.visuals.render.Draw;
import dev.xeys.visuals.render.text.Text;
import dev.xeys.visuals.ui.Icons;
import dev.xeys.visuals.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SoundInstance;
import org.jspecify.annotations.Nullable;

/** The music track playing now, with a small live equalizer; hidden between tracks. */
public final class NowPlayingModule extends HudModule {
	private static final String LABEL = "NOW PLAYING";

	private @Nullable SoundInstance track;
	private String title = "";

	public NowPlayingModule() {
		super("now_playing", "Now Playing", Icons.MUSIC, "The music track playing now", HudPosition.Anchor.BOTTOM_RIGHT, -6f, -64f);
	}

	private static @Nullable SoundInstance playing() {
		Minecraft mc = Minecraft.getInstance();
		SoundInstance music = ((MusicManagerAccessor) mc.getMusicManager()).xeys$currentMusic();
		return music != null && mc.getSoundManager().isActive(music) ? music : null;
	}

	@Override
	public boolean hasContent(boolean preview) {
		return preview || playing() != null;
	}

	@Override
	protected void layout(boolean preview) {
		SoundInstance music = playing();
		if (music != this.track) {
			this.track = music;
			this.title = music == null || music.getSound() == null ? "" : prettify(music.getSound().getLocation().getPath());
		}
		if (this.title.isEmpty() && preview) {
			this.title = "Sweden";
		}
		float pad = HudStyle.pad();
		float textW = Math.max(HudStyle.font().width(LABEL, 5.5f), HudStyle.fontStrong().width(this.title, HudStyle.textSize()));
		this.width = pad * 2f + 16f + textW;
		this.height = pad * 2f + 6f + HudStyle.textSize() + 2f;
	}

	/** "music/game/swamp/aerie" becomes "Aerie". */
	private static String prettify(String path) {
		String name = path.substring(path.lastIndexOf('/') + 1).replace('_', ' ');
		StringBuilder out = new StringBuilder(name.length());
		boolean upper = true;
		for (int i = 0; i < name.length(); i++) {
			char c = name.charAt(i);
			out.append(upper ? Character.toUpperCase(c) : c);
			upper = c == ' ';
		}
		return out.toString();
	}

	@Override
	protected void draw(GuiGraphics g, float partialTick, boolean preview) {
		HudStyle.panel(g, 0f, 0f, this.width, this.height);
		float pad = HudStyle.pad();
		// Three bars bouncing at their own rates.
		int accent = HudStyle.accent();
		float baseY = this.height - pad - 1f;
		for (int b = 0; b < 3; b++) {
			float level = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(Clock.time() * (5.3 + b * 1.7) + b * 1.9));
			float h = 3f + 8f * level;
			Draw.rect(g, pad + b * 4f, baseY - h, 2.5f, h, 1.25f, Colors.withAlpha(accent, 0.75f + 0.25f * level));
		}
		float x = pad + 16f;
		Text.draw(g, HudStyle.font(), LABEL, x, pad + 5f, 5.5f, Colors.withAlpha(HudStyle.textSecondary(), 0.85f));
		Text.drawMiddle(g, HudStyle.fontStrong(), this.title, x, pad + 6f + 2f + HudStyle.textSize() * 0.5f + 1f, HudStyle.textSize(), HudStyle.text(),
			Text.Align.LEFT);
	}
}
