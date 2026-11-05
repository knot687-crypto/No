package dev.xeys.visuals.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.contextualbar.ContextualBarRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.lang3.tuple.Pair;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Read access to the HUD state that the restyled vanilla elements draw from. */
@Mixin(Gui.class)
public interface GuiAccessor {
	@Accessor("title")
	@Nullable Component xeys$title();

	@Accessor("subtitle")
	@Nullable Component xeys$subtitle();

	@Accessor("titleTime")
	int xeys$titleTime();

	@Accessor("titleFadeInTime")
	int xeys$titleFadeInTime();

	@Accessor("titleStayTime")
	int xeys$titleStayTime();

	@Accessor("titleFadeOutTime")
	int xeys$titleFadeOutTime();

	@Accessor("overlayMessageString")
	@Nullable Component xeys$overlayMessage();

	@Accessor("overlayMessageTime")
	int xeys$overlayMessageTime();

	@Accessor("animateOverlayMessageColor")
	boolean xeys$animateOverlayMessageColor();

	@Accessor("toolHighlightTimer")
	int xeys$toolHighlightTimer();

	@Accessor("lastToolHighlight")
	ItemStack xeys$lastToolHighlight();

	@Accessor("contextualInfoBar")
	Pair<?, ContextualBarRenderer> xeys$contextualInfoBar();

	/** Vanilla's hotbar slot: the item with its pickup bounce, count and durability. */
	@Invoker("renderSlot")
	void xeys$renderSlot(GuiGraphics graphics, int x, int y, DeltaTracker delta, Player player, ItemStack stack, int seed);
}
