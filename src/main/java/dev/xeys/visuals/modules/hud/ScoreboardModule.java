package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.core.setting.BoolSetting;
import dev.xeys.visuals.hud.HudModule;
import dev.xeys.visuals.hud.HudPosition;
import dev.xeys.visuals.hud.HudStyle;
import dev.xeys.visuals.render.Draw;
import dev.xeys.visuals.ui.Icons;
import dev.xeys.visuals.util.Colors;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.jspecify.annotations.Nullable;

/**
 * The sidebar scoreboard on a glass panel you can move and scale in the HUD editor. Rows, order and
 * formatting follow vanilla; the numbers can be hidden.
 */
public final class ScoreboardModule extends HudModule {
	private static final int MAX_ROWS = 15;
	private static final Comparator<PlayerScoreEntry> ORDER = Comparator.comparing(PlayerScoreEntry::value).reversed()
		.thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER);
	private static final Component PREVIEW_TITLE = Component.literal("XEYS").withStyle(ChatFormatting.BOLD);
	private static final Component[] PREVIEW_NAMES = {Component.literal("Kills"), Component.literal("Deaths"), Component.literal("Coins"),
		Component.literal("Rank: ").append(Component.literal("Gold").withStyle(ChatFormatting.GOLD))};
	private static final Component[] PREVIEW_SCORES = {Component.literal("12").withStyle(ChatFormatting.RED),
		Component.literal("3").withStyle(ChatFormatting.RED), Component.literal("840").withStyle(ChatFormatting.RED), Component.empty()};

	private final BoolSetting hideNumbers = this.add(new BoolSetting("hide_numbers", "Hide Numbers", false).group("Scoreboard"));
	private final BoolSetting titleLine = this.add(new BoolSetting("title_line", "Title Divider", true).group("Scoreboard"));
	private final Component[] names = new Component[MAX_ROWS];
	private final Component[] scores = new Component[MAX_ROWS];
	private final int[] scoreWidths = new int[MAX_ROWS];
	private final List<PlayerScoreEntry> sorted = new ArrayList<>();
	private Component title = Component.empty();
	private int rows;
	private long refreshedAt;

	public ScoreboardModule() {
		super("scoreboard", "Scoreboard", Icons.LIST, "The sidebar on glass, movable, numbers optional", HudPosition.Anchor.MIDDLE_RIGHT, -4f, 0f);
		HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, vanilla -> (g, delta) -> {
			if (!this.isEnabled()) {
				vanilla.render(g, delta);
			}
		});
	}

	@Override
	public boolean hasContent(boolean preview) {
		return preview || findObjective() != null;
	}

	/** The team-colored sidebar first, as vanilla picks it, then the plain one. */
	private static @Nullable Objective findObjective() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) {
			return null;
		}
		Scoreboard board = mc.level.getScoreboard();
		PlayerTeam team = board.getPlayersTeam(mc.player.getScoreboardName());
		if (team != null) {
			DisplaySlot slot = DisplaySlot.teamColorToSlot(team.getColor());
			Objective teamObjective = slot == null ? null : board.getDisplayObjective(slot);
			if (teamObjective != null) {
				return teamObjective;
			}
		}
		return board.getDisplayObjective(DisplaySlot.SIDEBAR);
	}

	@Override
	protected void layout(boolean preview) {
		Font font = Minecraft.getInstance().font;
		Objective objective = preview ? null : findObjective();
		if (objective == null) {
			this.refreshedAt = 0L;
			this.title = PREVIEW_TITLE;
			this.rows = PREVIEW_NAMES.length;
			for (int i = 0; i < this.rows; i++) {
				this.names[i] = PREVIEW_NAMES[i];
				this.scores[i] = PREVIEW_SCORES[i];
				this.scoreWidths[i] = font.width(PREVIEW_SCORES[i]);
			}
		} else {
			long now = System.nanoTime();
			if (now - this.refreshedAt > 100_000_000L) {
				this.refreshedAt = now;
				this.refresh(objective, font);
			}
		}
		boolean numbers = !this.hideNumbers.on();
		int colon = font.width(": ");
		int width = font.width(this.title);
		for (int i = 0; i < this.rows; i++) {
			int row = font.width(this.names[i]) + (numbers && this.scoreWidths[i] > 0 ? colon + this.scoreWidths[i] : 0);
			width = Math.max(width, row);
		}
		float pad = HudStyle.pad() + 1f;
		this.width = width + pad * 2f;
		this.height = pad * 2f + 9f + 4f + this.rows * 9f;
	}

	private void refresh(Objective objective, Font font) {
		Scoreboard board = objective.getScoreboard();
		NumberFormat format = objective.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
		this.sorted.clear();
		for (PlayerScoreEntry entry : board.listPlayerScores(objective)) {
			if (!entry.isHidden()) {
				this.sorted.add(entry);
			}
		}
		this.sorted.sort(ORDER);
		this.rows = Math.min(MAX_ROWS, this.sorted.size());
		for (int i = 0; i < this.rows; i++) {
			PlayerScoreEntry entry = this.sorted.get(i);
			this.names[i] = PlayerTeam.formatNameForTeam(board.getPlayersTeam(entry.owner()), entry.ownerName());
			this.scores[i] = entry.formatValue(format);
			this.scoreWidths[i] = font.width(this.scores[i]);
		}
		this.title = objective.getDisplayName();
	}

	@Override
	protected void draw(GuiGraphics g, float partialTick, boolean preview) {
		Font font = Minecraft.getInstance().font;
		HudStyle.panel(g, 0f, 0f, this.width, this.height);
		float pad = HudStyle.pad() + 1f;
		int titleWidth = font.width(this.title);
		g.drawString(font, this.title, Math.round((this.width - titleWidth) * 0.5f), Math.round(pad), 0xFFFFFFFF, false);
		float lineY = pad + 9f + 1.5f;
		if (this.titleLine.on()) {
			Draw.rect(g, pad, lineY, this.width - pad * 2f, 0.5f, 0f, Colors.withAlpha(HudStyle.accent(), 0.55f));
		}
		boolean numbers = !this.hideNumbers.on();
		int x = Math.round(pad);
		int right = Math.round(this.width - pad);
		for (int i = 0; i < this.rows; i++) {
			int y = Math.round(lineY + 2.5f + i * 9f);
			g.drawString(font, this.names[i], x, y, 0xFFFFFFFF, false);
			if (numbers && this.scoreWidths[i] > 0) {
				g.drawString(font, this.scores[i], right - this.scoreWidths[i], y, 0xFFFFFFFF, false);
			}
		}
	}
}
