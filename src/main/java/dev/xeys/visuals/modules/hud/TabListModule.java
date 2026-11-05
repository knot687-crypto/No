package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.anim.Clock;
import dev.xeys.visuals.core.module.Category;
import dev.xeys.visuals.core.module.Module;
import dev.xeys.visuals.core.setting.BoolSetting;
import dev.xeys.visuals.core.setting.EnumSetting;
import dev.xeys.visuals.hud.HudStyle;
import dev.xeys.visuals.mixin.PlayerTabOverlayAccessor;
import dev.xeys.visuals.render.Draw;
import dev.xeys.visuals.render.text.Text;
import dev.xeys.visuals.theme.Theme;
import dev.xeys.visuals.ui.Icons;
import dev.xeys.visuals.util.Colors;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import org.jspecify.annotations.Nullable;

/**
 * The player list on one glass panel: heads, names, scores and ping as bars or milliseconds, with
 * the server's header and footer. It eases in when you hold the key and out when you let go.
 */
public final class TabListModule extends Module {
	public enum Ping {
		BARS,
		NUMBER,
		BOTH
	}

	private static final int MAX_ROWS = 20;
	private static final float ROW = 10f;

	private final EnumSetting<Ping> ping = this.add(new EnumSetting<>("ping", "Ping", Ping.BOTH).group("Tab List"));
	private final BoolSetting heads = this.add(new BoolSetting("heads", "Heads", true).group("Tab List"));
	private final StringBuilder text = new StringBuilder(12);
	private @Nullable Component headerSource;
	private @Nullable Component footerSource;
	private int splitWidth;
	private List<FormattedCharSequence> headerLines = List.of();
	private List<FormattedCharSequence> footerLines = List.of();
	private float open;

	public TabListModule() {
		super("tab_list", "Tab List", Category.HUD, Icons.USERS, "The player list on glass with heads and ping");
		HudElementRegistry.replaceElement(VanillaHudElements.PLAYER_LIST, vanilla -> (g, delta) -> {
			if (this.isEnabled()) {
				this.render(g);
			} else {
				vanilla.render(g, delta);
			}
		});
	}

	private void render(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) {
			return;
		}
		Scoreboard board = mc.level.getScoreboard();
		Objective objective = board.getDisplayObjective(DisplaySlot.LIST);
		PlayerTabOverlay tab = mc.gui.getTabList();
		boolean show = mc.options.keyPlayerList.isDown()
			&& !(mc.isLocalServer() && mc.player.connection.getListedOnlinePlayers().size() <= 1 && objective == null);
		tab.setVisible(show);
		this.open += ((show ? 1f : 0f) - this.open) * Clock.smoothing(show ? 16f : 22f);
		if (this.open < 0.02f) {
			return;
		}
		PlayerTabOverlayAccessor access = (PlayerTabOverlayAccessor) tab;
		List<PlayerInfo> players = access.xeys$playerInfos();
		Font font = mc.font;
		int screenW = g.guiWidth();
		this.splitHeaderAndFooter(font, access.xeys$header(), access.xeys$footer(), screenW - 50);

		boolean hearts = objective != null && objective.getRenderType() == ObjectiveCriteria.RenderType.HEARTS;
		int nameW = 0;
		int scoreW = 0;
		for (PlayerInfo info : players) {
			nameW = Math.max(nameW, font.width(tab.getNameForDisplay(info)));
			if (objective != null) {
				scoreW = Math.max(scoreW, hearts ? 22 : font.width(this.score(board, objective, info)));
			}
		}
		float pingW = switch (this.ping.get()) {
			case BARS -> 9f;
			case NUMBER -> 24f;
			case BOTH -> 34f;
		};
		float headW = this.heads.on() ? 10f : 0f;
		float colW = 4f + headW + nameW + (scoreW > 0 ? 8f + scoreW : 0f) + 8f + pingW + 4f;
		int n = players.size();
		int columns = 1;
		int rows = n;
		while (rows > MAX_ROWS) {
			columns++;
			rows = (n + columns - 1) / columns;
		}
		float pad = 6f;
		float listW = columns * colW + (columns - 1) * 4f;
		float contentW = listW;
		for (FormattedCharSequence line : this.headerLines) {
			contentW = Math.max(contentW, font.width(line));
		}
		for (FormattedCharSequence line : this.footerLines) {
			contentW = Math.max(contentW, font.width(line));
		}
		float headerH = this.headerLines.isEmpty() ? 0f : this.headerLines.size() * 9f + 5f;
		float footerH = this.footerLines.isEmpty() ? 0f : this.footerLines.size() * 9f + 5f;
		float panelW = contentW + pad * 2f;
		float panelH = pad * 2f + headerH + rows * ROW + footerH;
		float a = this.open * this.open * (3f - 2f * this.open);
		float left = (screenW - panelW) * 0.5f;
		float top = 10f - (1f - a) * 6f;

		Draw.glass(g, left, top, panelW, panelH, Colors.withAlpha(0x060607, 0.82f)).radius(HudStyle.radius()).alpha(a)
			.border(0.75f, Theme.GLASS_BORDER).borderFade(0.25f).submit();
		int white = Colors.withAlpha(0xFFFFFF, a);
		float y = top + pad;
		for (FormattedCharSequence line : this.headerLines) {
			g.drawString(font, line, Math.round(screenW * 0.5f - font.width(line) * 0.5f), Math.round(y), white, true);
			y += 9f;
		}
		if (headerH > 0f) {
			y += 1f;
			Draw.rect(g, left + pad, y, panelW - pad * 2f, 0.5f, 0f, Colors.withAlpha(0xFFFFFF, 0.1f * a));
			y += 4f;
		}
		float listLeft = (screenW - listW) * 0.5f;
		for (int i = 0; i < n; i++) {
			PlayerInfo info = players.get(i);
			int col = i / rows;
			int row = i % rows;
			float x = listLeft + col * (colW + 4f);
			float ry = y + row * ROW;
			if (row % 2 == 0) {
				Draw.rect(g, x, ry, colW, ROW, 2f, Colors.withAlpha(0xFFFFFF, 0.035f * a));
			}
			boolean spectator = info.getGameMode() == GameType.SPECTATOR;
			int color = Colors.withAlpha(0xFFFFFF, a * (spectator ? 0.55f : 1f));
			float cx = x + 4f;
			if (this.heads.on()) {
				Player entity = mc.level.getPlayerByUUID(info.getProfile().id());
				boolean flipped = entity != null && AvatarRenderer.isPlayerUpsideDown(entity);
				PlayerFaceRenderer.draw(g, info.getSkin().body().texturePath(), Math.round(cx), Math.round(ry + 1f), 8, info.showHat(), flipped, color);
				cx += headW;
			}
			g.drawString(font, tab.getNameForDisplay(info), Math.round(cx), Math.round(ry + 1f), color, true);
			float right = x + colW - 4f;
			this.drawPing(g, info.getLatency(), right, ry, a);
			if (objective != null && !spectator) {
				float scoreRight = right - pingW - 8f;
				if (hearts) {
					ReadOnlyScoreInfo health = board.getPlayerScoreInfo(ScoreHolder.fromGameProfile(info.getProfile()), objective);
					this.text.setLength(0);
					this.text.append(health == null ? 0 : health.value());
					float w = Text.drawMiddle(g, HudStyle.fontStrong(), this.text, scoreRight, ry + ROW * 0.5f, 6.5f, Colors.withAlpha(0xFCA5A5, a),
						Text.Align.RIGHT);
					Text.icon(g, Icons.HEART, scoreRight - w - 5f, ry + ROW * 0.5f, 6f, Colors.withAlpha(0xF87171, a));
				} else {
					Component score = this.score(board, objective, info);
					g.drawString(font, score, Math.round(scoreRight - font.width(score)), Math.round(ry + 1f), color, true);
				}
			}
		}
		y += rows * ROW;
		if (footerH > 0f) {
			y += 2f;
			Draw.rect(g, left + pad, y, panelW - pad * 2f, 0.5f, 0f, Colors.withAlpha(0xFFFFFF, 0.1f * a));
			y += 3f;
			for (FormattedCharSequence line : this.footerLines) {
				g.drawString(font, line, Math.round(screenW * 0.5f - font.width(line) * 0.5f), Math.round(y), white, true);
				y += 9f;
			}
		}
	}

	private Component score(Scoreboard board, Objective objective, PlayerInfo info) {
		ReadOnlyScoreInfo score = board.getPlayerScoreInfo(ScoreHolder.fromGameProfile(info.getProfile()), objective);
		return ReadOnlyScoreInfo.safeFormatValue(score, objective.numberFormatOrDefault(StyledFormat.PLAYER_LIST_DEFAULT));
	}

	/** Signal bars and/or milliseconds, right-aligned at {@code right}. */
	private void drawPing(GuiGraphics g, int latency, float right, float rowY, float a) {
		int color;
		int bars;
		if (latency < 0) {
			color = 0x9CA3AF;
			bars = 0;
		} else if (latency < 150) {
			color = 0x4ADE80;
			bars = 4;
		} else if (latency < 300) {
			color = 0xA3E635;
			bars = 3;
		} else if (latency < 600) {
			color = 0xFBBF24;
			bars = 2;
		} else {
			color = 0xF87171;
			bars = 1;
		}
		Ping mode = this.ping.get();
		float x = right;
		if (mode != Ping.NUMBER) {
			for (int b = 3; b >= 0; b--) {
				float h = 2f + b * 1.5f;
				int c = b < bars ? Colors.withAlpha(color, a) : Colors.withAlpha(0xFFFFFF, 0.15f * a);
				Draw.rect(g, x - 1.5f, rowY + ROW - 2f - h, 1.5f, h, 0.5f, c);
				x -= 2.25f;
			}
			x -= 2f;
		}
		if (mode != Ping.BARS) {
			this.text.setLength(0);
			if (latency < 0) {
				this.text.append('?');
			} else {
				this.text.append(latency).append("ms");
			}
			Text.drawMiddle(g, HudStyle.font(), this.text, x, rowY + ROW * 0.5f, 6f, Colors.withAlpha(color, a), Text.Align.RIGHT);
		}
	}

	/** Header and footer split to the screen width, re-split only when they or the width change. */
	private void splitHeaderAndFooter(Font font, @Nullable Component header, @Nullable Component footer, int width) {
		if (header != this.headerSource || width != this.splitWidth) {
			this.headerLines = header == null ? List.of() : font.split(header, width);
			this.headerSource = header;
		}
		if (footer != this.footerSource || width != this.splitWidth) {
			this.footerLines = footer == null ? List.of() : font.split(footer, width);
			this.footerSource = footer;
		}
		this.splitWidth = width;
	}
}
