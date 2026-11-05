package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.anim.Clock;
import dev.xeys.visuals.hud.HudModule;
import dev.xeys.visuals.hud.HudPosition;
import dev.xeys.visuals.hud.HudStyle;
import dev.xeys.visuals.render.Draw;
import dev.xeys.visuals.render.text.Text;
import dev.xeys.visuals.ui.Icons;
import dev.xeys.visuals.util.Colors;
import dev.xeys.visuals.util.Fmt;
import net.minecraft.client.gui.GuiGraphics;

/** Recent frame times as a small graph: each bar is a frame, taller is slower; colors mark 60 and 30 FPS. */
public final class FrameGraphModule extends HudModule {
	private static final int SAMPLES = 120;
	private static final float GRAPH_H = 26f;

	private final float[] frames = new float[SAMPLES];
	private final StringBuilder line = new StringBuilder(32);
	private int head;
	private long lastFrame = -1L;

	public FrameGraphModule() {
		super("frame_graph", "Frame Graph", Icons.ACTIVITY, "Recent frame times as a live graph", HudPosition.Anchor.BOTTOM_RIGHT, -6f, -64f);
	}

	@Override
	protected void layout(boolean preview) {
		if (Clock.frame() != this.lastFrame) {
			this.lastFrame = Clock.frame();
			this.head = (this.head + 1) % SAMPLES;
			this.frames[this.head] = Clock.delta() * 1000f;
		}
		float avg = 0f;
		float worst = 0f;
		for (float f : this.frames) {
			avg += f;
			worst = Math.max(worst, f);
		}
		avg /= SAMPLES;
		this.line.setLength(0);
		this.line.append(avg > 0f ? Math.round(1000f / avg) : 0).append(" FPS · ");
		Fmt.fixed(this.line, avg, 1).append(" ms · max ");
		Fmt.fixed(this.line, worst, 1);
		float pad = HudStyle.pad();
		this.width = Math.max(SAMPLES, HudStyle.font().width(this.line, 6f)) + pad * 2f;
		this.height = pad * 2f + 8f + GRAPH_H;
	}

	@Override
	protected void draw(GuiGraphics g, float partialTick, boolean preview) {
		HudStyle.panel(g, 0f, 0f, this.width, this.height);
		float pad = HudStyle.pad();
		Text.draw(g, HudStyle.font(), this.line, pad, pad + 5f, 6f, HudStyle.textSecondary());
		float bottom = this.height - pad;
		// Guide lines at 60 and 30 FPS.
		float scale = GRAPH_H / 50f;
		int guide = Colors.withAlpha(0xFFFFFF, 0.08f);
		Draw.rect(g, pad, bottom - 16.7f * scale, SAMPLES, 0.5f, 0f, guide);
		Draw.rect(g, pad, bottom - 33.3f * scale, SAMPLES, 0.5f, 0f, guide);
		for (int i = 0; i < SAMPLES; i++) {
			float ms = this.frames[(this.head + 1 + i) % SAMPLES];
			if (ms <= 0f) {
				continue;
			}
			float h = Math.min(GRAPH_H, ms * scale);
			int color = ms <= 17.5f ? 0xCC4ADE80 : (ms <= 34f ? 0xCCFBBF24 : 0xCCF87171);
			Draw.rect(g, pad + i, bottom - h, 1f, h, 0f, color);
		}
	}
}
