package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.anim.Clock;
import dev.xeys.visuals.core.event.GameEvents;
import dev.xeys.visuals.core.setting.NumberSetting;
import dev.xeys.visuals.hud.HudModule;
import dev.xeys.visuals.hud.HudPosition;
import dev.xeys.visuals.hud.HudStyle;
import dev.xeys.visuals.render.Draw;
import dev.xeys.visuals.render.text.Text;
import dev.xeys.visuals.theme.Theme;
import dev.xeys.visuals.ui.Icons;
import dev.xeys.visuals.util.Colors;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What you pick up, as a short feed of icons and counts; repeated pickups of an item add up in one row. */
public final class PickupFeedModule extends HudModule {
	private static final int MAX_ROWS = 6;
	private static final float ROW = 14f;
	private static final float GAP = 3f;

	private static final class Row {
		ItemStack icon = ItemStack.EMPTY;
		String name = "";
		int count;
		double at;
		float bump;
		final StringBuilder label = new StringBuilder(24);
	}

	private final NumberSetting duration = this.add(new NumberSetting("duration", "Shown For", 4f, 1f, 10f, 0.5f).unit(" s").decimals(1)
		.group("Feed"));
	private final List<Row> rows = new ArrayList<>();
	private final Row[] preview = {new Row(), new Row(), new Row()};

	public PickupFeedModule() {
		super("pickup_feed", "Pickup Feed", Icons.BACKPACK, "A feed of the items you pick up", HudPosition.Anchor.BOTTOM_RIGHT, -6f, -40f);
		GameEvents.onPickup((stack, count) -> {
			if (this.isEnabled()) {
				this.add(stack, count);
			}
		});
		this.fill(this.preview[0], new ItemStack(Items.OAK_LOG), 12);
		this.fill(this.preview[1], new ItemStack(Items.DIAMOND), 3);
		this.fill(this.preview[2], new ItemStack(Items.ARROW), 16);
	}

	private void fill(Row row, ItemStack stack, int count) {
		row.icon = stack.copyWithCount(1);
		row.name = stack.getHoverName().getString();
		row.count = count;
		row.at = Double.MAX_VALUE;
		this.label(row);
	}

	private void label(Row row) {
		row.label.setLength(0);
		row.label.append('+').append(row.count).append("  ").append(row.name);
	}

	private void add(ItemStack stack, int count) {
		if (stack.isEmpty() || count <= 0) {
			return;
		}
		double now = Clock.time();
		for (Row row : this.rows) {
			if (ItemStack.isSameItemSameComponents(row.icon, stack) && now - row.at < this.duration.value()) {
				row.count += count;
				row.at = now;
				row.bump = 1f;
				this.label(row);
				return;
			}
		}
		Row row = new Row();
		row.icon = stack.copyWithCount(1);
		row.name = stack.getHoverName().getString();
		row.count = count;
		row.at = now;
		row.bump = 1f;
		this.label(row);
		this.rows.add(row);
		if (this.rows.size() > MAX_ROWS) {
			this.rows.remove(0);
		}
	}

	@Override
	public boolean hasContent(boolean preview) {
		return preview || !this.rows.isEmpty();
	}

	@Override
	protected void layout(boolean preview) {
		double now = Clock.time();
		for (int i = this.rows.size() - 1; i >= 0; i--) {
			if (now - this.rows.get(i).at > this.duration.value() + 0.4) {
				this.rows.remove(i);
			}
		}
		int n = this.rows.isEmpty() && preview ? this.preview.length : this.rows.size();
		float w = 40f;
		for (int i = 0; i < n; i++) {
			Row row = this.rows.isEmpty() ? this.preview[i] : this.rows.get(i);
			w = Math.max(w, 18f + HudStyle.fontStrong().width(row.label, 7f) + 8f);
		}
		this.width = w;
		this.height = Math.max(ROW, n * ROW + (n - 1) * GAP);
	}

	@Override
	protected void draw(GuiGraphics g, float partialTick, boolean preview) {
		boolean demo = this.rows.isEmpty();
		int n = demo ? this.preview.length : this.rows.size();
		double now = Clock.time();
		for (int i = 0; i < n; i++) {
			Row row = demo ? this.preview[i] : this.rows.get(i);
			float age = (float) (now - row.at);
			float appear = demo ? 1f : Math.min(1f, age / 0.25f);
			float leave = demo ? 1f : Math.max(0f, Math.min(1f, (this.duration.value() + 0.4f - age) / 0.4f));
			float a = Math.min(appear, leave);
			if (a <= 0.01f) {
				continue;
			}
			row.bump = Math.max(0f, row.bump - Clock.delta() * 4f);
			float slide = (1f - appear) * (1f - appear) * 16f;
			float rw = 18f + HudStyle.fontStrong().width(row.label, 7f) + 8f;
			float x = this.width - rw + slide;
			float y = i * (ROW + GAP);
			Draw.glass(g, x, y, rw, ROW, Colors.withAlpha(0x060607, 0.78f)).radius(ROW * 0.5f).alpha(a).border(0.75f, Theme.GLASS_BORDER).submit();
			g.pose().pushMatrix();
			float s = 0.625f * (1f + row.bump * 0.25f);
			g.pose().translate(x + 9f, y + ROW * 0.5f);
			g.pose().scale(s, s);
			g.renderItem(row.icon, -8, -8);
			g.pose().popMatrix();
			Text.drawMiddle(g, HudStyle.fontStrong(), row.label, x + 18f, y + ROW * 0.5f, 7f, Colors.mulAlpha(HudStyle.text(), a), Text.Align.LEFT);
		}
	}
}
