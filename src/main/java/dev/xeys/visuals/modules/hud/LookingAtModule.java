package dev.xeys.visuals.modules.hud;

import dev.xeys.visuals.hud.HudModule;
import dev.xeys.visuals.hud.HudPosition;
import dev.xeys.visuals.hud.HudStyle;
import dev.xeys.visuals.render.text.Text;
import dev.xeys.visuals.ui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

/** The name of the block or creature under your crosshair, within reach, with its icon. */
public final class LookingAtModule extends HudModule {
	private @Nullable Object target;
	private String name = "";
	private ItemStack icon = ItemStack.EMPTY;

	public LookingAtModule() {
		super("looking_at", "Looking At", Icons.SCAN_EYE, "The block or creature under your crosshair", HudPosition.Anchor.TOP_CENTER, 0f, 24f);
	}

	@Override
	public boolean hasContent(boolean preview) {
		HitResult hit = Minecraft.getInstance().hitResult;
		return preview || hit != null && hit.getType() != HitResult.Type.MISS;
	}

	@Override
	protected void layout(boolean preview) {
		Minecraft mc = Minecraft.getInstance();
		HitResult hit = mc.hitResult;
		if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK && mc.level != null) {
			BlockState state = mc.level.getBlockState(block.getBlockPos());
			if (state != this.target) {
				// Names are looked up only when the target changes.
				this.target = state;
				this.name = state.getBlock().getName().getString();
				this.icon = new ItemStack(state.getBlock().asItem());
			}
		} else if (hit instanceof EntityHitResult entityHit) {
			Entity entity = entityHit.getEntity();
			if (entity != this.target) {
				this.target = entity;
				this.name = entity.getDisplayName().getString();
				this.icon = ItemStack.EMPTY;
			}
		} else if (preview && this.target == null) {
			this.name = "Grass Block";
			this.icon = new ItemStack(Items.GRASS_BLOCK);
		}
		float pad = HudStyle.pad();
		float iconW = this.icon.isEmpty() ? 0f : 18f;
		this.width = iconW + HudStyle.fontStrong().width(this.name, HudStyle.textSize()) + pad * 2f + (iconW > 0f ? 2f : 0f);
		this.height = Math.max(18f, HudStyle.textSize() + pad * 2f) + 2f;
	}

	@Override
	protected void draw(GuiGraphics g, float partialTick, boolean preview) {
		HudStyle.panel(g, 0f, 0f, this.width, this.height);
		float x = HudStyle.pad();
		if (!this.icon.isEmpty()) {
			g.renderItem(this.icon, Math.round(x), Math.round((this.height - 16f) * 0.5f));
			x += 20f;
		}
		Text.drawMiddle(g, HudStyle.fontStrong(), this.name, x, this.height * 0.5f, HudStyle.textSize(), HudStyle.text(), Text.Align.LEFT);
	}
}
