package dev.xeys.visuals.modules;

import dev.xeys.visuals.core.module.ModuleManager;
import dev.xeys.visuals.modules.animations.BreathingModule;
import dev.xeys.visuals.modules.animations.CameraShakeModule;
import dev.xeys.visuals.modules.animations.DeathAnimationModule;
import dev.xeys.visuals.modules.animations.ElytraRollModule;
import dev.xeys.visuals.modules.animations.EmotesModule;
import dev.xeys.visuals.modules.animations.HandSwayModule;
import dev.xeys.visuals.modules.animations.HeartbeatModule;
import dev.xeys.visuals.modules.animations.HitRecoilModule;
import dev.xeys.visuals.modules.animations.HitSquashModule;
import dev.xeys.visuals.modules.animations.HurtCameraModule;
import dev.xeys.visuals.modules.animations.ItemSwitchModule;
import dev.xeys.visuals.modules.animations.JumpKickModule;
import dev.xeys.visuals.modules.animations.LandingDipModule;
import dev.xeys.visuals.modules.animations.OldAnimationsModule;
import dev.xeys.visuals.modules.animations.PerspectiveGlideModule;
import dev.xeys.visuals.modules.animations.SmoothLookModule;
import dev.xeys.visuals.modules.animations.SmoothSneakModule;
import dev.xeys.visuals.modules.animations.StrafeTiltModule;
import dev.xeys.visuals.modules.animations.SwingSpeedModule;
import dev.xeys.visuals.modules.animations.SwingStyleModule;
import dev.xeys.visuals.modules.animations.SwingTrailModule;
import dev.xeys.visuals.modules.animations.ViewBobbingModule;
import dev.xeys.visuals.modules.animations.ViewModelModule;
import dev.xeys.visuals.modules.animations.WaterSwayModule;
import dev.xeys.visuals.modules.animations.ZoomModule;
import dev.xeys.visuals.modules.cosmetics.AuraModule;
import dev.xeys.visuals.modules.cosmetics.CapeModule;
import dev.xeys.visuals.modules.cosmetics.ChinaHatModule;
import dev.xeys.visuals.modules.cosmetics.CompanionModule;
import dev.xeys.visuals.modules.cosmetics.CosmeticsModule;
import dev.xeys.visuals.modules.cosmetics.CrownModule;
import dev.xeys.visuals.modules.cosmetics.EarsModule;
import dev.xeys.visuals.modules.cosmetics.FootstepsModule;
import dev.xeys.visuals.modules.cosmetics.GlowingEyesModule;
import dev.xeys.visuals.modules.cosmetics.HaloModule;
import dev.xeys.visuals.modules.cosmetics.HideArmorModule;
import dev.xeys.visuals.modules.cosmetics.HornsModule;
import dev.xeys.visuals.modules.cosmetics.JumpCirclesModule;
import dev.xeys.visuals.modules.cosmetics.KillEffectsModule;
import dev.xeys.visuals.modules.cosmetics.NametagsModule;
import dev.xeys.visuals.modules.cosmetics.OrbitRingsModule;
import dev.xeys.visuals.modules.cosmetics.PlayerScaleModule;
import dev.xeys.visuals.modules.cosmetics.RainCloudModule;
import dev.xeys.visuals.modules.cosmetics.ScarfModule;
import dev.xeys.visuals.modules.cosmetics.TailModule;
import dev.xeys.visuals.modules.cosmetics.TargetIndicatorModule;
import dev.xeys.visuals.modules.cosmetics.TopHatModule;
import dev.xeys.visuals.modules.cosmetics.TrailsModule;
import dev.xeys.visuals.modules.cosmetics.WingsModule;
import dev.xeys.visuals.modules.hud.ActionBarModule;
import dev.xeys.visuals.modules.hud.ArmorHudModule;
import dev.xeys.visuals.modules.hud.BiomeModule;
import dev.xeys.visuals.modules.hud.BossBarModule;
import dev.xeys.visuals.modules.hud.ChatModule;
import dev.xeys.visuals.modules.hud.ClockModule;
import dev.xeys.visuals.modules.hud.ComboCounterModule;
import dev.xeys.visuals.modules.hud.CompassModule;
import dev.xeys.visuals.modules.hud.CoordinatesModule;
import dev.xeys.visuals.modules.hud.CpsModule;
import dev.xeys.visuals.modules.hud.CrosshairModule;
import dev.xeys.visuals.modules.hud.CustomTextModule;
import dev.xeys.visuals.modules.hud.DamageNumbersModule;
import dev.xeys.visuals.modules.hud.DayCounterModule;
import dev.xeys.visuals.modules.hud.DirectionModule;
import dev.xeys.visuals.modules.hud.ExperienceBarModule;
import dev.xeys.visuals.modules.hud.FpsModule;
import dev.xeys.visuals.modules.hud.FrameGraphModule;
import dev.xeys.visuals.modules.hud.HeadingBarModule;
import dev.xeys.visuals.modules.hud.HeldItemModule;
import dev.xeys.visuals.modules.hud.HitAccuracyModule;
import dev.xeys.visuals.modules.hud.HotbarModule;
import dev.xeys.visuals.modules.hud.InventoryHudModule;
import dev.xeys.visuals.modules.hud.ItemCounterModule;
import dev.xeys.visuals.modules.hud.ItemNameModule;
import dev.xeys.visuals.modules.hud.KeystrokesModule;
import dev.xeys.visuals.modules.hud.LightLevelModule;
import dev.xeys.visuals.modules.hud.LookingAtModule;
import dev.xeys.visuals.modules.hud.MemoryModule;
import dev.xeys.visuals.modules.hud.ModuleListModule;
import dev.xeys.visuals.modules.hud.MoonPhaseModule;
import dev.xeys.visuals.modules.hud.NowPlayingModule;
import dev.xeys.visuals.modules.hud.PackDisplayModule;
import dev.xeys.visuals.modules.hud.PickupFeedModule;
import dev.xeys.visuals.modules.hud.PingModule;
import dev.xeys.visuals.modules.hud.PotionHudModule;
import dev.xeys.visuals.modules.hud.ReachDisplayModule;
import dev.xeys.visuals.modules.hud.ScoreboardModule;
import dev.xeys.visuals.modules.hud.ServerInfoModule;
import dev.xeys.visuals.modules.hud.ServerTpsModule;
import dev.xeys.visuals.modules.hud.SessionStatsModule;
import dev.xeys.visuals.modules.hud.SessionTimeModule;
import dev.xeys.visuals.modules.hud.SpeedModule;
import dev.xeys.visuals.modules.hud.StatusBarsModule;
import dev.xeys.visuals.modules.hud.StopwatchModule;
import dev.xeys.visuals.modules.hud.TabListModule;
import dev.xeys.visuals.modules.hud.TargetHudModule;
import dev.xeys.visuals.modules.hud.TitleModule;
import dev.xeys.visuals.modules.hud.TotemPopsModule;
import dev.xeys.visuals.modules.hud.WatermarkModule;
import dev.xeys.visuals.modules.hud.WeatherModule;
import dev.xeys.visuals.modules.screen.AmbientGlowModule;
import dev.xeys.visuals.modules.screen.ChromaticAberrationModule;
import dev.xeys.visuals.modules.screen.ColorFilterModule;
import dev.xeys.visuals.modules.screen.DamageDirectionModule;
import dev.xeys.visuals.modules.screen.DamageFlashModule;
import dev.xeys.visuals.modules.screen.DeathScreenModule;
import dev.xeys.visuals.modules.screen.DurabilityAlertModule;
import dev.xeys.visuals.modules.screen.FilmGrainModule;
import dev.xeys.visuals.modules.screen.HitMarkerModule;
import dev.xeys.visuals.modules.screen.InventoryBackgroundModule;
import dev.xeys.visuals.modules.screen.LetterboxModule;
import dev.xeys.visuals.modules.screen.LoadingScreenModule;
import dev.xeys.visuals.modules.screen.LowHealthModule;
import dev.xeys.visuals.modules.screen.MonochromeModule;
import dev.xeys.visuals.modules.screen.PauseMenuModule;
import dev.xeys.visuals.modules.screen.PixelateModule;
import dev.xeys.visuals.modules.screen.ScanlinesModule;
import dev.xeys.visuals.modules.screen.ScreenTransitionsModule;
import dev.xeys.visuals.modules.screen.ScreenshotFlashModule;
import dev.xeys.visuals.modules.screen.SharpenModule;
import dev.xeys.visuals.modules.screen.SpeedLinesModule;
import dev.xeys.visuals.modules.screen.TooltipStyleModule;
import dev.xeys.visuals.modules.screen.UnderwaterRippleModule;
import dev.xeys.visuals.modules.screen.VignetteModule;
import dev.xeys.visuals.modules.screen.WidgetStyleModule;
import dev.xeys.visuals.modules.world.AtmosphericFogModule;
import dev.xeys.visuals.modules.world.AuroraModule;
import dev.xeys.visuals.modules.world.BlockOutlineModule;
import dev.xeys.visuals.modules.world.BlockOverlayModule;
import dev.xeys.visuals.modules.world.BloomModule;
import dev.xeys.visuals.modules.world.BreakProgressModule;
import dev.xeys.visuals.modules.world.CelestialModule;
import dev.xeys.visuals.modules.world.CloudStyleModule;
import dev.xeys.visuals.modules.world.ColorGradingModule;
import dev.xeys.visuals.modules.world.DepthOfFieldModule;
import dev.xeys.visuals.modules.world.DroppedItemStyleModule;
import dev.xeys.visuals.modules.world.DustMotesModule;
import dev.xeys.visuals.modules.world.EnchantGlintModule;
import dev.xeys.visuals.modules.world.FallingLeavesModule;
import dev.xeys.visuals.modules.world.FirefliesModule;
import dev.xeys.visuals.modules.world.HitColorModule;
import dev.xeys.visuals.modules.world.HitParticlesModule;
import dev.xeys.visuals.modules.world.ItemPhysicsModule;
import dev.xeys.visuals.modules.world.LootBeamsModule;
import dev.xeys.visuals.modules.world.MotionBlurModule;
import dev.xeys.visuals.modules.world.ShootingStarsModule;
import dev.xeys.visuals.modules.world.SkyTintModule;
import dev.xeys.visuals.modules.world.StarfieldModule;
import dev.xeys.visuals.modules.world.TimeChangerModule;
import dev.xeys.visuals.modules.world.WeatherChangerModule;

/** Registers the feature modules, batch by batch. Registration order is the order the ClickGUI lists them. */
final class ModuleCatalog {
	private ModuleCatalog() {
	}

	static void registerAll() {
		hudBatch1();
		screenBatch1();
		worldBatch1();
		cosmeticsBatch1();
		animationsBatch1();
		hudBatch2();
	}

	/** World batch 1: block highlighting, time, weather, sky and fog, grading, combat feedback and items. */
	private static void worldBatch1() {
		ModuleManager.register(new BlockOutlineModule());
		ModuleManager.register(new BlockOverlayModule());
		ModuleManager.register(new TimeChangerModule());
		ModuleManager.register(new WeatherChangerModule());
		ModuleManager.register(new SkyTintModule());
		ModuleManager.register(new AtmosphericFogModule());
		ModuleManager.register(new CloudStyleModule());
		ModuleManager.register(new ColorGradingModule());
		ModuleManager.register(new HitColorModule());
		ModuleManager.register(new HitParticlesModule());
		ModuleManager.register(new ItemPhysicsModule());
		ModuleManager.register(new DroppedItemStyleModule());
		ModuleManager.register(new BloomModule());
		ModuleManager.register(new MotionBlurModule());
		ModuleManager.register(new DepthOfFieldModule());
		ModuleManager.register(new AuroraModule());
		ModuleManager.register(new ShootingStarsModule());
		ModuleManager.register(new StarfieldModule());
		ModuleManager.register(new CelestialModule());
		ModuleManager.register(new FirefliesModule());
		ModuleManager.register(new DustMotesModule());
		ModuleManager.register(new FallingLeavesModule());
		ModuleManager.register(new LootBeamsModule());
		ModuleManager.register(new BreakProgressModule());
		ModuleManager.register(new EnchantGlintModule());
	}

	/** Screen batch 1: post effects in the combined screen pass, then 2D overlays and screen restyles. */
	private static void screenBatch1() {
		ModuleManager.register(new VignetteModule());
		ModuleManager.register(new FilmGrainModule());
		ModuleManager.register(new ChromaticAberrationModule());
		ModuleManager.register(new SharpenModule());
		ModuleManager.register(new ColorFilterModule());
		ModuleManager.register(new MonochromeModule());
		ModuleManager.register(new AmbientGlowModule());
		ModuleManager.register(new LowHealthModule());
		ModuleManager.register(new DamageFlashModule());
		ModuleManager.register(new UnderwaterRippleModule());
		ModuleManager.register(new LetterboxModule());
		ModuleManager.register(new ScanlinesModule());
		ModuleManager.register(new PixelateModule());
		ModuleManager.register(new DamageDirectionModule());
		ModuleManager.register(new HitMarkerModule());
		ModuleManager.register(new SpeedLinesModule());
		ModuleManager.register(new DurabilityAlertModule());
		ModuleManager.register(new ScreenshotFlashModule());
		ModuleManager.register(new InventoryBackgroundModule());
		ModuleManager.register(new TooltipStyleModule());
		ModuleManager.register(new WidgetStyleModule());
		ModuleManager.register(new PauseMenuModule());
		ModuleManager.register(new DeathScreenModule());
		ModuleManager.register(new LoadingScreenModule());
		ModuleManager.register(new ScreenTransitionsModule());
	}

	/**
	 * HUD batch 1. Within each screen corner, untouched elements stack in this order (see HudLayout), so
	 * the order here is also the default layout: left edge, right edge, bottom right, then the center.
	 */
	private static void hudBatch1() {
		// Left edge, top down.
		ModuleManager.register(new WatermarkModule());
		ModuleManager.register(new FpsModule());
		ModuleManager.register(new CpsModule());
		ModuleManager.register(new PingModule());
		ModuleManager.register(new CoordinatesModule());
		ModuleManager.register(new SpeedModule());
		ModuleManager.register(new DirectionModule());
		ModuleManager.register(new BiomeModule());
		ModuleManager.register(new LightLevelModule());
		ModuleManager.register(new KeystrokesModule());
		// Right edge, top down.
		ModuleManager.register(new PotionHudModule());
		ModuleManager.register(new ClockModule());
		ModuleManager.register(new MemoryModule());
		ModuleManager.register(new SessionTimeModule());
		ModuleManager.register(new ServerInfoModule());
		ModuleManager.register(new DayCounterModule());
		ModuleManager.register(new WeatherModule());
		ModuleManager.register(new MoonPhaseModule());
		ModuleManager.register(new CompassModule());
		ModuleManager.register(new ModuleListModule());
		// Bottom right, bottom up.
		ModuleManager.register(new ArmorHudModule());
		ModuleManager.register(new InventoryHudModule());
		ModuleManager.register(new PackDisplayModule());
		// Center column.
		ModuleManager.register(new HeadingBarModule());
		ModuleManager.register(new TargetHudModule());
		ModuleManager.register(new HeldItemModule());
	}

	private static void cosmeticsBatch1() {
		ModuleManager.register(new CosmeticsModule());
		ModuleManager.register(new CapeModule());
		ModuleManager.register(new WingsModule());
		ModuleManager.register(new HaloModule());
		ModuleManager.register(new CrownModule());
		ModuleManager.register(new TopHatModule());
		ModuleManager.register(new ChinaHatModule());
		ModuleManager.register(new EarsModule());
		ModuleManager.register(new HornsModule());
		ModuleManager.register(new TailModule());
		ModuleManager.register(new ScarfModule());
		ModuleManager.register(new GlowingEyesModule());
		ModuleManager.register(new AuraModule());
		ModuleManager.register(new OrbitRingsModule());
		ModuleManager.register(new CompanionModule());
		ModuleManager.register(new RainCloudModule());
		ModuleManager.register(new TrailsModule());
		ModuleManager.register(new JumpCirclesModule());
		ModuleManager.register(new FootstepsModule());
		ModuleManager.register(new TargetIndicatorModule());
		ModuleManager.register(new KillEffectsModule());
		ModuleManager.register(new NametagsModule());
		ModuleManager.register(new HideArmorModule());
		ModuleManager.register(new PlayerScaleModule());
	}

	/** Animations batch 1: hand and swing animation, camera motion, zoom, emotes and creature reactions. */
	private static void animationsBatch1() {
		ModuleManager.register(new OldAnimationsModule());
		ModuleManager.register(new SwingSpeedModule());
		ModuleManager.register(new SwingStyleModule());
		ModuleManager.register(new ViewModelModule());
		ModuleManager.register(new ItemSwitchModule());
		ModuleManager.register(new HandSwayModule());
		ModuleManager.register(new BreathingModule());
		ModuleManager.register(new ZoomModule());
		ModuleManager.register(new StrafeTiltModule());
		ModuleManager.register(new LandingDipModule());
		ModuleManager.register(new JumpKickModule());
		ModuleManager.register(new ElytraRollModule());
		ModuleManager.register(new HurtCameraModule());
		ModuleManager.register(new CameraShakeModule());
		ModuleManager.register(new ViewBobbingModule());
		ModuleManager.register(new SmoothSneakModule());
		ModuleManager.register(new SmoothLookModule());
		ModuleManager.register(new PerspectiveGlideModule());
		ModuleManager.register(new HitRecoilModule());
		ModuleManager.register(new WaterSwayModule());
		ModuleManager.register(new HeartbeatModule());
		ModuleManager.register(new EmotesModule());
		ModuleManager.register(new HitSquashModule());
		ModuleManager.register(new DeathAnimationModule());
		ModuleManager.register(new SwingTrailModule());
	}

	/** HUD batch 2: restyled vanilla elements (crosshair, hotbar, bars, chat, scoreboard, tab list, boss bars, titles) and widgets. */
	private static void hudBatch2() {
		ModuleManager.register(new CrosshairModule());
		ModuleManager.register(new HotbarModule());
		ModuleManager.register(new StatusBarsModule());
		ModuleManager.register(new ExperienceBarModule());
		ModuleManager.register(new ChatModule());
		ModuleManager.register(new ScoreboardModule());
		ModuleManager.register(new TabListModule());
		ModuleManager.register(new BossBarModule());
		ModuleManager.register(new TitleModule());
		ModuleManager.register(new ActionBarModule());
		ModuleManager.register(new ItemNameModule());
		ModuleManager.register(new ComboCounterModule());
		ModuleManager.register(new ReachDisplayModule());
		ModuleManager.register(new HitAccuracyModule());
		ModuleManager.register(new DamageNumbersModule());
		ModuleManager.register(new PickupFeedModule());
		ModuleManager.register(new ItemCounterModule());
		ModuleManager.register(new LookingAtModule());
		ModuleManager.register(new NowPlayingModule());
		ModuleManager.register(new StopwatchModule());
		ModuleManager.register(new ServerTpsModule());
		ModuleManager.register(new FrameGraphModule());
		ModuleManager.register(new CustomTextModule());
		ModuleManager.register(new TotemPopsModule());
		ModuleManager.register(new SessionStatsModule());
	}
}
