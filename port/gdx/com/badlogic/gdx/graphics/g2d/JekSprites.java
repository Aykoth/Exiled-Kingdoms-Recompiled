package com.badlogic.gdx.graphics.g2d;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import java.lang.reflect.Field;
import java.util.WeakHashMap;
import java.util.Map;

/** Called at the start of four SpriteBatch methods (see JekCheats.installGuards). A change of texture then no longer ends the
 * batch: the textures are noted beside the vertices and everything goes to batch.inc in one call. A batch with a shader of its
 * own, or a second batch used inside the first, works as in libGDX. True means the original method is skipped. */
public final class JekSprites {
	/** Set once the native library is loaded. */
	public static boolean on;
	private static final int RUNS = 256;
	private static final int[] texture = new int[RUNS], end = new int[RUNS];
	private static final Map<SpriteBatch, Object[]> known = new WeakHashMap<>(); // weak: every area makes new batches
	private static SpriteBatch active;
	private static float[] matrix;
	private static int runs;
	private static Field combined, shader, custom;

	public static boolean setup (SpriteBatch b) {
		if (active != null && active != b && runs > 0) active.flush();
		active = null;
		runs = 0;
		if (!on) return false;
		try {
			if (combined == null) {
				custom = field("customShader");
				shader = field("shader");
				combined = field("combinedMatrix");
			}
			Object[] own = known.get(b);
			if (own == null) {
				Field owns = field("ownsShader");
				known.put(b, own = new Object[] {combined.get(b), owns.getBoolean(b)});
			}
			if ((Boolean)own[1] && custom.get(b) == null) {
				matrix = ((Matrix4)own[0]).b();
				active = b;
			}
		} catch (ReflectiveOperationException e) {
			on = false;
		}
		return false;
	}

	private static Field field (String name) throws ReflectiveOperationException {
		Field f = SpriteBatch.class.getDeclaredField(name);
		f.setAccessible(true);
		return f;
	}

	private static void close (SpriteBatch b) {
		if (b.idx == (runs == 0 ? 0 : end[runs - 1])) return;
		texture[runs] = b.lastTexture.getTextureObjectHandle();
		end[runs++] = b.idx;
	}

	public static boolean change (SpriteBatch b, Texture t) {
		if (b != active) return false;
		close(b);
		if (runs == RUNS || b.idx == b.vertices.length) b.flush();
		b.lastTexture = t;
		b.invTexWidth = 1f / t.getWidth();
		b.invTexHeight = 1f / t.getHeight();
		return true;
	}

	/** Before ready made vertices are copied in: libGDX counts on an empty batch after a change of texture. */
	public static boolean room (SpriteBatch b, int count) {
		if (b == active && b.idx + count > b.vertices.length) b.flush();
		return false;
	}

	public static boolean send (SpriteBatch b) {
		if (b != active) return false;
		if (b.idx == 0) return true;
		close(b);
		b.renderCalls++;
		b.totalRenderCalls++;
		draw(b.vertices, b.idx, texture, end, runs, matrix, b.isBlendingEnabled(), b.getBlendSrcFunc(), b.getBlendDstFunc(),
			b.getBlendSrcFuncAlpha(), b.getBlendDstFuncAlpha());
		b.idx = 0;
		runs = 0;
		return true;
	}

	static native void draw (float[] vertices, int count, int[] texture, int[] end, int runs, float[] matrix, boolean blend, int src,
		int dst, int srcAlpha, int dstAlpha);

	private JekSprites () {
	}
}
