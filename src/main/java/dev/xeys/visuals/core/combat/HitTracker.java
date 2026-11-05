package dev.xeys.visuals.core.combat;

import dev.xeys.visuals.anim.Clock;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Turns "you swung at something" into "your hit landed": after an attack, it waits for the game to
 * confirm the target was hurt (or killed) and then tells listeners. Shared by hit markers and particles.
 */
public final class HitTracker {
	public enum Kind {
		HIT,
		CRITICAL,
		KILL
	}

	public interface Listener {
		void onHit(LivingEntity target, Kind kind);
	}

	private static final CopyOnWriteArrayList<Listener> LISTENERS = new CopyOnWriteArrayList<>();
	private static @Nullable LivingEntity pending;
	private static double pendingAt;
	private static int pendingHurt;
	private static boolean pendingCrit;
	private static @Nullable LivingEntity confirmed;
	private static double confirmedAt;
	private static boolean upgraded;
	private static double pendingReach;
	private static double lastReach = -1.0;
	private static double lastReachAt;
	private static int attempts;
	private static int landed;

	private HitTracker() {
	}

	public static void listen(Listener listener) {
		LISTENERS.addIfAbsent(listener);
	}

	public static void onAttack(Player player, Entity target) {
		if (!(target instanceof LivingEntity living)) {
			return;
		}
		// Reach: from your eyes to the nearest point of the target's box.
		Vec3 eye = player.getEyePosition();
		AABB box = target.getBoundingBox();
		double dx = Math.max(box.minX - eye.x, Math.max(0.0, eye.x - box.maxX));
		double dy = Math.max(box.minY - eye.y, Math.max(0.0, eye.y - box.maxY));
		double dz = Math.max(box.minZ - eye.z, Math.max(0.0, eye.z - box.maxZ));
		pendingReach = Math.sqrt(dx * dx + dy * dy + dz * dz);
		pending = living;
		pendingAt = Clock.time();
		pendingHurt = living.hurtTime;
		pendingCrit = player.fallDistance > 0.0 && !player.onGround() && !player.onClimbable() && !player.isInWater()
			&& !player.hasEffect(MobEffects.BLINDNESS) && !player.isPassenger() && !player.isSprinting();
	}

	/** Called once per frame. */
	public static void frame() {
		LivingEntity p = pending;
		if (p != null) {
			if (Clock.time() - pendingAt > 0.6) {
				pending = null;
			} else if (p.hurtTime > pendingHurt || p.isDeadOrDying()) {
				Kind kind = p.isDeadOrDying() ? Kind.KILL : (pendingCrit ? Kind.CRITICAL : Kind.HIT);
				pending = null;
				lastReach = pendingReach;
				lastReachAt = Clock.time();
				landed++;
				confirmed = p;
				confirmedAt = Clock.time();
				upgraded = kind == Kind.KILL;
				fire(p, kind);
			}
		}
		// A hit that turns out to be the kill a moment later (the death can arrive a little after the
		// hurt flash on a busy server) is reported again as a kill.
		LivingEntity c = confirmed;
		if (c != null && !upgraded && c.isDeadOrDying() && Clock.time() - confirmedAt < 1.5) {
			upgraded = true;
			fire(c, Kind.KILL);
		}
	}

	/** The entity your last landed hit struck, while it lives and for {@code seconds} after the hit. */
	public static @Nullable LivingEntity lastTarget(double seconds) {
		LivingEntity c = confirmed;
		if (c == null || c.isRemoved() || Clock.time() - confirmedAt > seconds) {
			return null;
		}
		return c;
	}

	/** A swing at an entity or at the air (not at a block), for accuracy. */
	public static void onSwingAttempt() {
		attempts++;
	}

	/** Reach of your last landed hit in blocks, or -1 if none yet. */
	public static double lastReach() {
		return lastReach;
	}

	public static double sinceLastReach() {
		return lastReach < 0.0 ? Double.MAX_VALUE : Clock.time() - lastReachAt;
	}

	/** Attack swings (at entities or the air) and the hits that landed, this session. */
	public static int attempts() {
		return attempts;
	}

	public static int landed() {
		return landed;
	}

	public static void resetAccuracy() {
		attempts = 0;
		landed = 0;
	}

	/** Seconds since your last hit landed. */
	public static double sinceLastHit() {
		return confirmed == null ? Double.MAX_VALUE : Clock.time() - confirmedAt;
	}

	private static void fire(LivingEntity target, Kind kind) {
		for (Listener l : LISTENERS) {
			l.onHit(target, kind);
		}
	}
}
