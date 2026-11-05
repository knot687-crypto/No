package dev.xeys.visuals.mixin;

import dev.xeys.visuals.anim.CameraMotion;
import dev.xeys.visuals.core.event.GameEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The handlers bail out on the network thread before their body, so these run once, on the game thread. */
@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
	@Inject(method = "handleExplosion", at = @At("TAIL"))
	private void xeys$explosionShake(ClientboundExplodePacket packet, CallbackInfo ci) {
		CameraMotion.explosion(packet.center(), packet.radius());
	}

	/** Before the ground item shrinks, so the feed sees what was picked up. */
	@Inject(method = "handleTakeItemEntity", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/multiplayer/ClientLevel;getEntity(I)Lnet/minecraft/world/entity/Entity;", ordinal = 0))
	private void xeys$pickup(ClientboundTakeItemEntityPacket packet, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && mc.level != null && packet.getPlayerId() == mc.player.getId()
			&& mc.level.getEntity(packet.getItemId()) instanceof ItemEntity item) {
			GameEvents.pickup(item.getItem(), packet.getAmount());
		}
	}

	@Inject(method = "handleSetTime", at = @At("TAIL"))
	private void xeys$serverTime(ClientboundSetTimePacket packet, CallbackInfo ci) {
		GameEvents.serverTime(packet.gameTime());
	}

	@Inject(method = "handleEntityEvent", at = @At("TAIL"))
	private void xeys$totem(ClientboundEntityEventPacket packet, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (packet.getEventId() == EntityEvent.PROTECTED_FROM_DEATH && mc.level != null && packet.getEntity(mc.level) instanceof Player player) {
			GameEvents.totemPop(player);
		}
	}
}
