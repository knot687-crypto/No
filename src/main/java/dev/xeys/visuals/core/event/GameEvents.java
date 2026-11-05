package dev.xeys.visuals.core.event;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Game happenings the client hears about from the server, for the HUD widgets that react to them.
 * Listeners register once and check their own module's state; every call is on the game thread.
 */
public final class GameEvents {
	public interface Pickup {
		/** You picked up {@code count} of {@code stack} (the stack is the ground item as it was). */
		void onPickup(ItemStack stack, int count);
	}

	public interface TotemPop {
		void onTotemPop(Player player);
	}

	public interface ServerTime {
		/** The server's game time arrived (about once a second). */
		void onServerTime(long gameTime);
	}

	public interface BlockBroken {
		void onBlockBroken();
	}

	private static final List<Pickup> PICKUPS = new ArrayList<>();
	private static final List<BlockBroken> BLOCKS = new ArrayList<>();
	private static final List<TotemPop> TOTEMS = new ArrayList<>();
	private static final List<ServerTime> TIMES = new ArrayList<>();

	private GameEvents() {
	}

	public static void onPickup(Pickup listener) {
		PICKUPS.add(listener);
	}

	public static void onTotemPop(TotemPop listener) {
		TOTEMS.add(listener);
	}

	public static void onServerTime(ServerTime listener) {
		TIMES.add(listener);
	}

	public static void onBlockBroken(BlockBroken listener) {
		BLOCKS.add(listener);
	}

	public static void pickup(ItemStack stack, int count) {
		for (int i = 0; i < PICKUPS.size(); i++) {
			PICKUPS.get(i).onPickup(stack, count);
		}
	}

	public static void totemPop(Player player) {
		for (int i = 0; i < TOTEMS.size(); i++) {
			TOTEMS.get(i).onTotemPop(player);
		}
	}

	public static void blockBroken() {
		for (int i = 0; i < BLOCKS.size(); i++) {
			BLOCKS.get(i).onBlockBroken();
		}
	}

	public static void serverTime(long gameTime) {
		for (int i = 0; i < TIMES.size(); i++) {
			TIMES.get(i).onServerTime(gameTime);
		}
	}
}
