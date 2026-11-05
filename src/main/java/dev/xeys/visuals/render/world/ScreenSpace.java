package dev.xeys.visuals.render.world;

import dev.xeys.visuals.render.post.WorldPost;
import net.minecraft.client.Minecraft;
import org.joml.Vector4f;

/** Places 2D overlays over world positions, with the view and projection the level was drawn with this frame. */
public final class ScreenSpace {
	private static final Vector4f CLIP = new Vector4f();

	private ScreenSpace() {
	}

	/**
	 * Projects a world position into GUI pixels: out[0] and out[1] are x and y, out[2] the distance along the
	 * view. False when the point is behind the camera.
	 */
	public static boolean project(double x, double y, double z, float[] out) {
		CLIP.set((float) (x - WorldPost.cameraX()), (float) (y - WorldPost.cameraY()), (float) (z - WorldPost.cameraZ()), 1f);
		WorldPost.viewProjection().transform(CLIP);
		if (CLIP.w <= 0.05f) {
			return false;
		}
		var window = Minecraft.getInstance().getWindow();
		out[0] = (CLIP.x / CLIP.w * 0.5f + 0.5f) * window.getGuiScaledWidth();
		out[1] = (0.5f - CLIP.y / CLIP.w * 0.5f) * window.getGuiScaledHeight();
		out[2] = CLIP.w;
		return true;
	}
}
