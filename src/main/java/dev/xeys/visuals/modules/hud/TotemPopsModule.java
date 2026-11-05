package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.anim.Clock;
import dev.xeys.visuals.core.event.GameEvents;
import dev.xeys.visuals.hud.HudModule;
import dev.xeys.visuals.hud.HudPosition;
import dev.xeys.visuals.hud.HudStyle;
import dev.xeys.visuals.render.Draw;
import dev.xeys.visuals.render.text.Text;
import dev.xeys.visuals.ui.Icons;
import dev.xeys.visuals.util.Colors;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.player.Player;

/** Who has used a totem of undying this session and how many times, newest first. */
public final class TotemPopsModule extends HudModule {
	private static final int MAX_ROWS = 6;
	private static final String TITLE = "TOTEM POPS";

	private static final class Row {
		String name = "";
		int pops;
		double at;
		final StringBuilder count = new StringBuilder(4);
	}

	private final List<Row> rows = new ArrayList<>();
	private final Row[] preview = {new Row(), new Row()};
	private ClientLevel level;

	public TotemPopsModule() {
		super("totem_pops", "Totem Pops", Icons.SHIELD, "Totems used by players this session", HudPosition.Anchor.MIDDLE_LEFT, 6f, 0f);
		GameEvents.onTotemPop(this::pop);
		this.preview[0].name = "Steve";
		this.preview[0].pops = 3;
		this.preview[0].count.append(3);
		this.preview[1].name = "You";
		this.preview[1].pops = 1;
		this.preview[1].count.append(1);
	}

	private void pop(Player player) {
		if (!this.isEnabled()) {
			return;
		}
		this.syncLevel();
		String name = player == Minecraft.getInstance().player ? "You" : player.getName().getString();
		Row row = null;
		for (Row r : this.rows) {
			if (r.name.equals(name)) {
				row = r;
				break;
			}
		}
		if (row == null) {
			row = new Row();
			row.name = name;
		} else {
			this.rows.remove(row);
		}
		row.pops++;
		row.at = Clock.time();
		row.count.setLength(0);
		row.count.append(row.pops);
		this.rows.add(0, row);
		if (this.rows.size() > MAX_ROWS) {
			this.rows.remove(this.rows.size() - 1);
		}
	}

	/** A new world or server starts a new session. */
	private void syncLevel() {
		ClientLevel current = Minecraft.getInstance().level;
		if (current != this.level) {
			this.level = current;
			this.rows.clear();
		}
	}

	@Override
	public boolean hasContent(boolean preview) {
		this.syncLevel();
		return preview || !this.rows.isEmpty();
	}

	@Override
	protected void layout(boolean preview) {
		int n = this.rows.isEmpty() ? this.preview.length : this.rows.size();
		float pad = HudStyle.pad();
		float w = HudStyle.font().width(TITLE, 5.5f);
		for (int i = 0; i < n; i++) {
			Row row = this.rows.isEmpty() ? this.preview[i] : this.rows.get(i);
			w = Math.max(w, HudStyle.font().width(row.name, HudStyle.textSize()) + 10f + HudStyle.fontStrong().width(row.count, HudStyle.textSize()));
		}
		this.width = w + pad * 2f;
		this.height = pad * 2f + 9f + n * (HudStyle.textSize() + 4f);
	}

	@Override
	protected void draw(GuiGraphics g, float partialTick, boolean preview) {
		HudStyle.panel(g, 0f, 0f, this.width, this.height);
		float pad = HudStyle.pad();
		Text.draw(g, HudStyle.font(), TITLE, pad, pad + 5f, 5.5f, Colors.withAlpha(HudStyle.textSecondary(), 0.85f));
		boolean demo = this.rows.isEmpty();
		int n = demo ? this.preview.length : this.rows.size();
		float rowH = HudStyle.textSize() + 4f;
		for (int i = 0; i < n; i++) {
			Row row = demo ? this.preview[i] : this.rows.get(i);
			float cy = pad + 9f + i * rowH + rowH * 0.5f;
			// A fresh pop glows for a moment.
			float fresh = demo ? 0f : (float) Math.max(0.0, 1.0 - (Clock.time() - row.at) / 1.5);
			if (fresh > 0f) {
				Draw.rect(g, pad - 2f, cy - rowH * 0.5f, this.width - pad * 2f + 4f, rowH, 3f, Colors.withAlpha(0xFCD34D, 0.18f * fresh));
			}
			Text.drawMiddle(g, HudStyle.font(), row.name, pad, cy, HudStyle.textSize(), HudStyle.text(), Text.Align.LEFT);
			Text.drawMiddle(g, HudStyle.fontStrong(), row.count, this.width - pad, cy, HudStyle.textSize(), 0xFFFCD34D, Text.Align.RIGHT);
		}
	}
}
