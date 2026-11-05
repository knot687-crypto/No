package dev.xeys.visuals.mixin;

import java.util.List;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ChatComponent.class)
public interface ChatComponentAccessor {
	@Accessor("trimmedMessages")
	List<GuiMessage.Line> xeys$trimmedMessages();

	@Accessor("chatScrollbarPos")
	int xeys$scrollPos();

	@Invoker("getWidth")
	int xeys$width();

	@Invoker("getScale")
	double xeys$scale();
}
