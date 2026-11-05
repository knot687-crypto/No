package dev.xeys.visuals.test;

import com.google.gson.JsonParser;
import dev.xeys.visuals.core.module.ModuleManager;
import dev.xeys.visuals.core.setting.Setting;
import dev.xeys.visuals.hud.HudEditorScreen;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import org.lwjgl.glfw.GLFW;

/**
 * HUD batch 2: restyled vanilla elements next to vanilla's, the crosshair styles, chat, scoreboard,
 * tab list, boss bars, titles and the new widgets, at several GUI scales (sections: restyles, crosshair,
 * chat, board, titles, widgets, scales).
 */
public final class XeysHud2GameTest implements FabricClientGameTest {
	private static final String[] RESTYLES = {"hotbar", "status_bars", "experience_bar", "item_name", "crosshair"};
	private static final String[] WIDGETS = {"combo_counter", "reach", "hit_accuracy", "damage_numbers", "pickup_feed", "item_counter",
		"looking_at", "now_playing", "stopwatch", "server_tps", "frame_graph", "custom_text", "totem_pops", "session_stats"};

	private ClientGameTestContext context;
	private TestServerContext server;
	private int bx;
	private int by;
	private int bz;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		if (!TestFilter.enabled("hud2")) {
			return;
		}
		this.context = ctx;
		ctx.getInput().resizeWindow(1280, 720);
		this.guiScale(2);
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			this.server = world.getServer();
			world.getClientWorld().waitForChunksRender();
			BlockPos base = ctx.computeOnClient(c -> c.player.blockPosition());
			this.bx = base.getX();
			this.by = base.getY();
			this.bz = base.getZ();
			this.command("time set 6000");
			this.command("weather clear");
			this.command("execute as @p at @s run place feature minecraft:oak ~-6 ~ ~-9");
			this.command("execute as @p at @s run place feature minecraft:birch ~5 ~ ~-11");
			this.loadout();
			ctx.waitTicks(30);
			world.getClientWorld().waitForChunksRender();

			if (TestFilter.section("restyles")) {
				this.restyles();
			}
			if (TestFilter.section("crosshair")) {
				this.crosshair();
			}
			if (TestFilter.section("chat")) {
				this.chat();
			}
			if (TestFilter.section("board")) {
				this.board();
			}
			if (TestFilter.section("titles")) {
				this.titles();
			}
			if (TestFilter.section("widgets")) {
				this.widgets();
			}
			if (TestFilter.section("scales")) {
				this.scales();
			}
		}
		ctx.setScreen(TitleScreen::new);
		ctx.waitTicks(2);
	}

	/** Survival with armor, a full hotbar, an off-hand item and some experience. */
	private void loadout() {
		this.command("gamemode survival @a");
		this.command("difficulty easy");
		this.command("item replace entity @p armor.head with minecraft:iron_helmet");
		this.command("item replace entity @p armor.chest with minecraft:diamond_chestplate");
		this.command("item replace entity @p armor.legs with minecraft:iron_leggings");
		this.command("item replace entity @p hotbar.0 with minecraft:diamond_sword");
		this.command("item replace entity @p hotbar.1 with minecraft:bow");
		this.command("item replace entity @p hotbar.2 with minecraft:golden_apple 6");
		this.command("item replace entity @p hotbar.3 with minecraft:oak_log 48");
		this.command("item replace entity @p hotbar.4 with minecraft:ender_pearl 16");
		this.command("item replace entity @p hotbar.5 with minecraft:iron_pickaxe[damage=120]");
		this.command("item replace entity @p hotbar.6 with minecraft:cooked_beef 24");
		this.command("item replace entity @p hotbar.7 with minecraft:water_bucket");
		this.command("item replace entity @p hotbar.8 with minecraft:torch 32");
		this.command("item replace entity @p weapon.offhand with minecraft:shield");
		this.command("give @p minecraft:arrow 40");
		this.command("give @p minecraft:totem_of_undying 2");
		this.command("xp set @p 12 levels");
		this.command("xp set @p 60 points");
	}

	/** Vanilla first, then the restyled hotbar, bars, experience and item name; damage shows the trail. */
	private void restyles() {
		this.stand(180f, 0f);
		this.camera(CameraType.FIRST_PERSON);
		this.command("damage @p 7 minecraft:generic");
		this.context.waitTicks(30);
		this.shot("h2_vanilla");
		for (String id : RESTYLES) {
			this.enable(id, true);
		}
		this.context.waitTicks(6);
		this.shot("h2_restyled");
		this.command("damage @p 4 minecraft:generic");
		this.context.waitTicks(3);
		this.shot("h2_damage_trail");
		this.command("effect give @p minecraft:absorption 60 0");
		this.context.waitTicks(30);
		this.shot("h2_absorption");
		this.context.getInput().pressKey(o -> o.keyHotbarSlots[3]);
		this.context.waitTicks(3);
		this.shot("h2_item_name");
		this.context.getInput().pressKey(o -> o.keyHotbarSlots[0]);
		// Underwater for the air bar, in a sealed glass column so no water escapes.
		this.command("fill %d %d %d %d %d %d minecraft:glass hollow", this.bx - 1, this.by - 1, this.bz - 1, this.bx + 1, this.by + 3, this.bz + 1);
		this.command("fill %d %d %d %d %d %d minecraft:water", this.bx, this.by, this.bz, this.bx, this.by + 2, this.bz);
		this.stand(180f, 0f);
		this.context.waitTicks(80);
		this.shot("h2_air");
		this.command("fill %d %d %d %d %d %d minecraft:air", this.bx - 1, this.by - 1, this.bz - 1, this.bx + 1, this.by + 3, this.bz + 1);
		this.command("fill %d %d %d %d %d %d minecraft:grass_block", this.bx - 1, this.by - 1, this.bz - 1, this.bx + 1, this.by - 1, this.bz + 1);
		this.command("effect give @p minecraft:instant_health 1 3");
		this.context.waitTicks(20);
	}

	/** Every crosshair style, then the target color on a creature. */
	private void crosshair() {
		this.stand(180f, 0f);
		this.enable("crosshair", true);
		for (String style : new String[] {"cross", "dot", "circle", "circle_dot", "t_shape", "x_shape", "chevron", "brackets"}) {
			this.set("crosshair", "style", "\"" + style + "\"");
			this.context.waitTicks(2);
			this.shot("h2_cross_" + style);
		}
		this.set("crosshair", "style", "\"cross\"");
		this.command("summon minecraft:husk %.1f %d %.1f {NoAI:1b,Silent:1b,PersistenceRequired:1b,IsBaby:0b}", this.bx + 0.5, this.by, this.bz - 2.1);
		this.stand(180f, 12f);
		this.context.waitTicks(10);
		this.shot("h2_cross_target");
		this.command("kill @e[type=minecraft:husk]");
		this.context.waitTicks(5);
	}

	/** Messages in the glass panel, as bubbles, with timestamps, and with the chat open. */
	private void chat() {
		this.stand(180f, 0f);
		this.enable("chat", true);
		this.set("chat", "timestamps", "true");
		this.context.runOnClient(c -> c.gui.getChat().clearMessages(false));
		this.command("tellraw @a {\"text\":\"Welcome to the XEYS VISUALS test server.\",\"color\":\"aqua\"}");
		this.command("tellraw @a [{\"text\":\"Steve: \",\"color\":\"gray\"},{\"text\":\"anyone up for a duel?\",\"color\":\"white\"}]");
		this.command("tellraw @a {\"text\":\"A long message that wraps onto a second line to show how bubbles and the panel follow the text width across lines.\"}");
		this.command("tellraw @a [{\"text\":\"Alex: \",\"color\":\"gray\"},{\"text\":\"gg\",\"color\":\"green\"}]");
		this.context.waitTicks(6);
		this.shot("h2_chat_panel");
		this.set("chat", "background", "\"bubbles\"");
		this.context.waitTicks(2);
		this.shot("h2_chat_bubbles");
		this.context.setScreen(() -> new ChatScreen("", false));
		this.context.waitTicks(4);
		this.shot("h2_chat_open");
		this.context.setScreen(() -> null);
		this.set("chat", "background", "\"panel\"");
		this.enable("chat", false);
		this.context.waitTicks(2);
		this.shot("h2_chat_vanilla");
		this.enable("chat", true);
	}

	/** Scoreboard sidebar, the tab list and boss bars, vanilla next to restyled. */
	private void board() {
		this.stand(180f, 0f);
		this.command("scoreboard objectives add xeys dummy {\"text\":\"XEYS Arena\",\"color\":\"aqua\",\"bold\":true}");
		this.command("scoreboard objectives setdisplay sidebar xeys");
		this.command("scoreboard objectives setdisplay list xeys");
		this.command("scoreboard players set Alice xeys 12");
		this.command("scoreboard players set Bob xeys 7");
		this.command("scoreboard players set Carol xeys 3");
		this.command("bossbar add xeys:one {\"text\":\"The Warden Awakens\"}");
		this.command("bossbar set xeys:one players @a");
		this.command("bossbar set xeys:one color purple");
		this.command("bossbar set xeys:one style notched_10");
		this.command("bossbar set xeys:one value 62");
		this.command("bossbar add xeys:two {\"text\":\"Wave 3 of 5\"}");
		this.command("bossbar set xeys:two players @a");
		this.command("bossbar set xeys:two color green");
		this.command("bossbar set xeys:two value 35");
		this.context.waitTicks(10);
		this.context.getInput().holdKey(o -> o.keyPlayerList);
		this.context.waitTicks(6);
		this.shot("h2_board_vanilla");
		this.context.getInput().releaseKey(o -> o.keyPlayerList);
		this.enable("scoreboard", true);
		this.enable("boss_bars", true);
		this.enable("tab_list", true);
		this.context.waitTicks(4);
		this.context.getInput().holdKey(o -> o.keyPlayerList);
		this.context.waitTicks(8);
		this.shot("h2_board_restyled");
		this.context.getInput().releaseKey(o -> o.keyPlayerList);
		this.set("scoreboard", "hide_numbers", "true");
		this.context.waitTicks(10);
		this.shot("h2_board_no_numbers");
		this.set("scoreboard", "hide_numbers", "false");
		this.command("scoreboard objectives remove xeys");
		this.command("bossbar remove xeys:one");
		this.command("bossbar remove xeys:two");
		this.context.waitTicks(4);
	}

	/** Title and subtitle as they arrive and settle, then an action bar message. */
	private void titles() {
		this.stand(180f, 0f);
		this.enable("titles", true);
		this.enable("action_bar", true);
		this.command("title @a times 10 60 20");
		this.command("title @a subtitle {\"text\":\"The adventure begins\",\"color\":\"gray\"}");
		this.command("title @a title {\"text\":\"XEYS VISUALS\",\"bold\":true}");
		this.context.waitTicks(3);
		this.shot("h2_title_in");
		this.context.waitTicks(20);
		this.shot("h2_title");
		this.command("title @a actionbar {\"text\":\"Arena opens in 10 seconds\",\"color\":\"gold\"}");
		this.context.waitTicks(10);
		this.shot("h2_actionbar");
		this.enable("titles", false);
		this.enable("action_bar", false);
		this.command("title @a title {\"text\":\"XEYS VISUALS\",\"bold\":true}");
		this.command("title @a actionbar {\"text\":\"Arena opens in 10 seconds\",\"color\":\"gold\"}");
		this.context.waitTicks(20);
		this.shot("h2_title_vanilla");
		this.command("title @a clear");
	}

	/** Every widget with live data: hits on a husk, a pickup, a totem pop, a broken block and a running stopwatch. */
	private void widgets() {
		for (String id : WIDGETS) {
			this.enable(id, true);
		}
		this.set("stopwatch", "start_stop", String.valueOf(GLFW.GLFW_KEY_F9));
		this.context.getInput().pressKey(GLFW.GLFW_KEY_F9);
		this.command("summon minecraft:husk %.1f %d %.1f {NoAI:1b,Silent:1b,PersistenceRequired:1b,IsBaby:0b,attributes:[{id:\"minecraft:max_health\",base:60}]}",
			this.bx + 0.5, this.by, this.bz - 2.1);
		this.stand(180f, 12f);
		this.context.waitTicks(10);
		this.context.getInput().pressMouse(0);
		this.context.waitTicks(14);
		this.context.getInput().pressMouse(0);
		this.context.waitTicks(14);
		this.context.getInput().pressMouse(0);
		this.context.waitTicks(2);
		this.shot("h2_widgets_hits");
		// A miss, for accuracy.
		this.stand(0f, -30f);
		this.context.getInput().pressMouse(0);
		this.context.waitTicks(4);
		// A pickup.
		this.command("summon minecraft:item %.1f %d %.1f {Item:{id:\"minecraft:diamond\",count:3},PickupDelay:0}", this.bx + 0.5, this.by, this.bz + 0.5);
		this.context.waitTicks(10);
		// A totem pop: the totem in the off hand saves you.
		this.command("item replace entity @p weapon.offhand with minecraft:totem_of_undying");
		this.command("damage @p 100 minecraft:generic");
		this.context.waitTicks(10);
		// A broken block, looking down at the ground (a sword cannot break blocks in creative).
		this.command("gamemode creative @a");
		this.context.getInput().pressKey(o -> o.keyHotbarSlots[5]);
		this.stand(180f, 70f);
		this.context.getInput().pressMouse(0);
		this.context.waitTicks(4);
		this.context.getInput().pressKey(o -> o.keyHotbarSlots[0]);
		this.command("gamemode survival @a");
		this.command("effect give @p minecraft:instant_health 1 3");
		this.stand(180f, 12f);
		this.context.waitTicks(20);
		this.shot("h2_widgets");
		this.context.setScreen(() -> new HudEditorScreen(null));
		this.context.waitTicks(10);
		this.shot("h2_editor");
		this.context.setScreen(() -> null);
		this.command("kill @e[type=minecraft:husk]");
		this.command("kill @e[type=minecraft:item]");
		for (String id : WIDGETS) {
			this.enable(id, false);
		}
	}

	/** The restyled HUD at other GUI scales and resolutions. */
	private void scales() {
		this.stand(180f, 0f);
		for (String id : RESTYLES) {
			this.enable(id, true);
		}
		this.command("title @a actionbar {\"text\":\"GUI scale check\",\"color\":\"gold\"}");
		this.context.getInput().resizeWindow(1920, 1080);
		this.guiScale(3);
		this.context.waitTicks(6);
		this.shot("h2_1080p_gui3");
		this.guiScale(4);
		this.context.waitTicks(6);
		this.shot("h2_1080p_gui4");
		this.context.getInput().resizeWindow(1280, 720);
		this.guiScale(1);
		this.context.waitTicks(6);
		this.shot("h2_720p_gui1");
		this.guiScale(2);
		for (String id : RESTYLES) {
			this.enable(id, false);
		}
	}

	private void guiScale(int scale) {
		this.context.runOnClient(c -> {
			c.options.guiScale().set(scale);
			c.resizeDisplay();
		});
		this.context.waitTicks(2);
	}

	private void stand(float yaw, float pitch) {
		this.command("tp @p %.1f %d %.1f %.1f %.1f", this.bx + 0.5, this.by, this.bz + 0.5, yaw, pitch);
		this.context.waitTicks(3);
		this.context.runOnClient(c -> {
			c.player.setYRot(yaw);
			c.player.setXRot(pitch);
			c.player.yRotO = yaw;
			c.player.xRotO = pitch;
			c.player.yBodyRot = yaw;
			c.player.yBodyRotO = yaw;
			c.player.yHeadRot = yaw;
			c.player.yHeadRotO = yaw;
		});
		this.context.waitTicks(2);
	}

	private void camera(CameraType type) {
		this.context.runOnClient(c -> c.options.setCameraType(type));
	}

	private void command(String format, Object... args) {
		this.server.runCommand(args.length == 0 ? format : String.format(Locale.ROOT, format, args));
	}

	private void set(String id, String key, String json) {
		this.context.runOnClient(c -> {
			for (Setting<?> s : ModuleManager.get(id).settings()) {
				if (s.key().equals(key)) {
					s.fromJson(JsonParser.parseString(json));
					return;
				}
			}
			throw new IllegalArgumentException("No setting " + id + "." + key);
		});
	}

	private void enable(String id, boolean on) {
		this.context.runOnClient(c -> ModuleManager.get(id).setEnabled(on));
	}

	private void shot(String name) {
		this.context.runOnClient(c -> {
			c.getToastManager().clear();
			// The chat section shows its own messages; elsewhere advancements would cover the HUD.
			if (!name.startsWith("h2_chat")) {
				c.gui.getChat().clearMessages(false);
			}
		});
		this.context.waitTicks(1);
		this.context.takeScreenshot(name);
	}
}
