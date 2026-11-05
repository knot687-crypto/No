package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.core.setting.BoolSetting;
import dev.xeys.visuals.core.setting.EnumSetting;
import dev.xeys.visuals.core.setting.TextSetting;
import dev.xeys.visuals.hud.HudModule;
import dev.xeys.visuals.hud.HudPosition;
import dev.xeys.visuals.hud.HudStyle;
import dev.xeys.visuals.render.text.Text;
import dev.xeys.visuals.ui.Icons;
import dev.xeys.visuals.util.Colors;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** How many of chosen items you carry, such as arrows, totems or pearls, each with its icon. */
public final class ItemCounterModule extends HudModule {
	public enum Direction {
		HORIZONTAL,
		VERTICAL
	}

	private static final int MAX = 8;
	private static final float CELL = 18f;

	private final TextSetting items = this.add(new TextSetting("items", "Items", "arrow, totem_of_undying, golden_apple, ender_pearl", 200)
		.describe("Item names separated by commas").onChange(v -> this.parse()).group("Items"));
	private final EnumSetting<Direction> direction = this.add(new EnumSetting<>("direction", "Direction", Direction.HORIZONTAL).group("Display"));
	private final BoolSetting hideEmpty = this.add(new BoolSetting("hide_empty", "Hide Empty", false).group("Display"));
	private final ItemStack[] icons = new ItemStack[MAX];
	private final int[] counts = new int[MAX];
	private final StringBuilder[] labels = new StringBuilder[MAX];
	private final int[] shown = new int[MAX];
	private int kinds;
	private int visible;
	private long countedAt;
	private boolean countedPreview;

	public ItemCounterModule() {
		super("item_counter", "Item Counter", Icons.PACKAGE, "Counts of chosen items in your inventory", HudPosition.Anchor.BOTTOM_RIGHT, -6f, -40f);
		for (int i = 0; i < MAX; i++) {
			this.labels[i] = new StringBuilder(6);
		}
		this.parse();
	}

	private void parse() {
		this.kinds = 0;
		for (String part : this.items.get().split(",")) {
			String id = part.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
			if (id.isEmpty() || this.kinds >= MAX) {
				continue;
			}
			Identifier key = Identifier.tryParse(id.contains(":") ? id : "minecraft:" + id);
			Item item = key == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(key);
			if (item != Items.AIR) {
				this.icons[this.kinds++] = new ItemStack(item);
			}
		}
		this.countedAt = 0L;
	}

	/** Recounts five times a second; runs whether or not the element is showing. */
	private void refresh(boolean preview) {
		long now = System.nanoTime();
		if (now - this.countedAt > 200_000_000L || preview != this.countedPreview) {
			this.countedAt = now;
			this.countedPreview = preview;
			this.count(preview);
		}
	}

	@Override
	protected void layout(boolean preview) {
		this.refresh(preview);
		float pad = HudStyle.pad();
		int n = Math.max(1, this.visible);
		if (this.direction.is(Direction.HORIZONTAL)) {
			float w = 0f;
			for (int k = 0; k < this.visible; k++) {
				w += CELL + HudStyle.fontStrong().width(this.labels[this.shown[k]], 7f) + 6f;
			}
			this.width = Math.max(CELL, w) + pad * 2f - 6f;
			this.height = CELL + pad * 2f;
		} else {
			float w = 0f;
			for (int k = 0; k < this.visible; k++) {
				w = Math.max(w, CELL + HudStyle.fontStrong().width(this.labels[this.shown[k]], 7f));
			}
			this.width = Math.max(CELL, w) + pad * 2f;
			this.height = n * CELL + pad * 2f;
		}
	}

	private void count(boolean preview) {
		Player player = Minecraft.getInstance().player;
		this.visible = 0;
		for (int i = 0; i < this.kinds; i++) {
			int c = 0;
			if (player != null) {
				Inventory inv = player.getInventory();
				for (int s = 0; s < inv.getContainerSize(); s++) {
					ItemStack stack = inv.getItem(s);
					if (stack.is(this.icons[i].getItem())) {
						c += stack.getCount();
					}
				}
			} else if (preview) {
				c = 16 + i * 7;
			}
			this.counts[i] = c;
			this.labels[i].setLength(0);
			this.labels[i].append(c);
			if (c > 0 || !this.hideEmpty.on()) {
				this.shown[this.visible++] = i;
			}
		}
	}

	@Override
	public boolean hasContent(boolean preview) {
		this.refresh(preview);
		return preview || this.visible > 0;
	}

	@Override
	protected void draw(GuiGraphics g, float partialTick, boolean preview) {
		HudStyle.panel(g, 0f, 0f, this.width, this.height);
		float pad = HudStyle.pad();
		float x = pad;
		float y = pad;
		for (int k = 0; k < this.visible; k++) {
			int i = this.shown[k];
			g.renderItem(this.icons[i], Math.round(x + 1f), Math.round(y + 1f));
			int color = this.counts[i] == 0 ? Colors.withAlpha(HudStyle.textSecondary(), 0.6f) : HudStyle.text();
			float tw = Text.drawMiddle(g, HudStyle.fontStrong(), this.labels[i], x + CELL + 1f, y + CELL * 0.5f, 7f, color, Text.Align.LEFT);
			if (this.direction.is(Direction.HORIZONTAL)) {
				x += CELL + tw + 6f;
			} else {
				y += CELL;
			}
		}
	}
}
