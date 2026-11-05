package dev.xeys.visuals.mixin;

import java.util.List;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(PlayerTabOverlay.class)
public interface PlayerTabOverlayAccessor {
	@Accessor("header")
	@Nullable Component xeys$header();

	@Accessor("footer")
	@Nullable Component xeys$footer();

	/** The listed players, sorted as vanilla shows them. */
	@Invoker("getPlayerInfos")
	List<PlayerInfo> xeys$playerInfos();
}
