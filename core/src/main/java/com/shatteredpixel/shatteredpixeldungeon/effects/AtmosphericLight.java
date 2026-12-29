package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Assets.Environment;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.glwrap.Blending;
import com.watabou.glwrap.Quad;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.NoosaScript;
import com.watabou.noosa.Visual;

import java.nio.Buffer;
import java.nio.FloatBuffer;

public final class AtmosphericLight extends Visual {

	private static final int TILE = DungeonTilemap.SIZE;
	private static final int RADIUS = 3;
	private static final int SIDE = RADIUS * 2 + 1;
	private static final int SIZE = SIDE * TILE;
	private static final int BATCH = 256;
	private static final String WARM = AtmosphericLight.class.getName() + ".torch";
	private static final String COOL = AtmosphericLight.class.getName() + ".water";

	private final Level level;
	private final boolean warmPool;
	private final int[] torches;
	private final int[] pools;
	private final int[] scores;
	private int torchCount, poolCount;
	private volatile boolean dirty = true;
	private float time;
	private int setting;
	private FloatBuffer vertices;
	private final float[] quad = new float[16];

	public AtmosphericLight(Level level, String water) {
		super(0, 0, level.width() * TILE, level.height() * TILE);
		this.level = level;
		warmPool = Environment.WATER_CITY.equals(water) || Environment.WATER_HALLS.equals(water)
				|| Environment.WATER_B.equals(water) || Environment.WATER_D.equals(water) || Environment.WATER_E.equals(water);
		torches = new int[level.length()];
		pools = new int[level.length()];
		scores = new int[level.length()];
	}

	public void invalidatePools() {
		dirty = true;
	}

	@Override
	public void update() {
		time += Game.elapsed;
		setting = SPDSettings.ambientLight();
		torchCount = 0;
	}

	// 地面先更新，随后由实际可见的火把报告位置。其他区域的装饰墙不发光。
	public void torch(int cell) {
		if (setting > 0 && torchCount < torches.length) torches[torchCount++] = cell;
	}

	// 用水面宽度和固定的位置次序选出局部中心，避免随英雄移动而改变光源或消耗游戏随机数。
	private void findPools() {
		dirty = false;
		poolCount = 0;
		int w = level.width(), h = level.height();
		for (int y = 1; y < h - 1; y++) {
			for (int x = 1; x < w - 1; x++) {
				int cell = x + w * y;
				scores[cell] = 0;
				if (!level.water[cell] || !open(cell)) continue;
				int area = surface(cell, w);
				if (area >= 6) scores[cell] = area * 64 + ((x * 19 + y * 37 + x * y * 7) & 63);
			}
		}
		for (int c = w + 1; c < level.length() - w - 1; c++) {
			if (scores[c] > 0 && peak(c, w, h)) pools[poolCount++] = c;
		}
	}

	private int surface(int cell, int w) {
		// A hidden patch must not light up a lone visible tile or break a tie.
		int area = 0;
		for (int i = cell - w; i <= cell + w; i += w) {
			for (int k = i - 1; k <= i + 1; k++) {
				if (!level.heroFOV[k] || level.pit[k]) return 0;
				if (level.water[k]) area++;
			}
		}
		return area;
	}

	private boolean peak(int cell, int w, int h) {
		int cx = cell % w, cy = cell / w;
		for (int y = Math.max(1, cy - 4); y <= Math.min(h - 2, cy + 4); y++) {
			for (int x = Math.max(1, cx - 4); x <= Math.min(w - 2, cx + 4); x++) {
				int other = x + w * y;
				if ((scores[other] > scores[cell] || scores[other] == scores[cell] && other < cell)
						&& trace(cell, x - cx, y - cy, true)) return false;
			}
		}
		return true;
	}

	private boolean open(int cell) {
		return level.heroFOV[cell] && !level.solid[cell] && !level.losBlocking[cell] && !level.pit[cell];
	}

	// 从格心沿光路逐格检查。擦过格角时两侧都得透光，墙后一格不应出现亮斑。
	private boolean torchReaches(int source, int dx, int dy) {
		// Cast out from the open floor in front of the sconce. Neighbouring wall
		// tiles above that floor shouldn't cut the cone down to a single square.
		if (dy == 0) return dx == 0;
		int floor = source + level.width();
		return dy > 0 && floor < level.length() && open(floor) && reaches(floor, dx, dy - 1);
	}

	private boolean reaches(int source, int dx, int dy) {
		return trace(source, dx, dy, false);
	}

	private boolean clear(int cell, boolean waterOnly) {
		return open(cell) && (!waterOnly || level.water[cell]);
	}

	private boolean trace(int source, int dx, int dy, boolean waterOnly) {
		int sx = Integer.signum(dx), sy = Integer.signum(dy) * level.width();
		int nx = Math.abs(dx), ny = Math.abs(dy);
		for (int i = 0, j = 0; i < nx || j < ny;) {
			int cross = (1 + 2 * i) * ny - (1 + 2 * j) * nx;
			if (cross == 0 && (!clear(source + sx, waterOnly) || !clear(source + sy, waterOnly))) return false;
			if (cross <= 0) { source += sx; i++; }
			if (cross >= 0) { source += sy; j++; }
			if (!clear(source, waterOnly)) return false;
		}
		return true;
	}

	@Override
	public void draw() {
		if (setting == 0 || level != Dungeon.level || level.length() != pools.length) return;
		if (dirty) findPools();
		super.draw();
		float intensity = setting == 1 ? 0.64f : 1f;
		if (poolCount > 0) drawLights(pools, poolCount, true, intensity);
		if (torchCount > 0) drawLights(torches, torchCount, false, intensity);
	}

	private void drawLights(int[] sources, int count, boolean water, float intensity) {
		Camera view = camera();
		int w = level.width(), h = level.height(), n = 0;
		for (int at = 0; at < count; at++) {
			int source = sources[at];
			if (!level.heroFOV[source] || water && (!level.water[source] || !open(source))) continue;
			int x = source % w, y = source / w;
			if ((x + RADIUS + 1) * TILE < view.scroll.x || (x - RADIUS) * TILE > view.scroll.x + view.width
					|| (y + RADIUS + 1) * TILE < view.scroll.y || (y - RADIUS) * TILE > view.scroll.y + view.height) continue;
			if (vertices == null) vertices = Quad.createSet(BATCH);
			if (n == 0) ((Buffer) vertices).position(0);
			for (int dy = water ? -RADIUS : 0; dy <= RADIUS; dy++) {
				if (y + dy < 0 || y + dy >= h) continue;
				for (int dx = -RADIUS; dx <= RADIUS; dx++) {
					if (x + dx < 0 || x + dx >= w) continue;
					if (!(water ? reaches(source, dx, dy) : torchReaches(source, dx, dy))) continue;
					int left = (x + dx) * TILE, top = (y + dy) * TILE;
					int u = dx + RADIUS, v = dy + RADIUS;
					Quad.fill(quad, left, left + TILE, top, top + TILE, u / (float) SIDE, (u + 1) / (float) SIDE,
							v / (float) SIDE, (v + 1) / (float) SIDE);
					vertices.put(quad);
					if (++n == BATCH) {
						flush(n, water, intensity);
						((Buffer) vertices).position(0);
						n = 0;
					}
				}
			}
		}
		if (n > 0) flush(n, water, intensity);
	}

	private void flush(int n, boolean water, float intensity) {
		float pulse = water ? (float) (0.96 + 0.04 * Math.sin(time * 1.45))
				: (float) (0.94 + 0.04 * Math.sin(time * 7) + 0.02 * Math.sin(time * 13.7));
		NoosaScript script = NoosaScript.get();
		texture(water).bind();
		script.camera(camera());
		script.uModel.valueM4(matrix);
		if (water && warmPool) {
			script.lighting(1.3f * rm, 0.61f * gm, 0.32f * bm, 0.68f * am * pulse * intensity, ra, ga, ba, aa);
		} else {
			script.lighting(rm, gm, bm, am * pulse * intensity, ra, ga, ba, aa);
		}
		Blending.setLightMode();
		try {
			script.drawQuadSet(vertices, n);
		} finally {
			Blending.setNormalMode();
		}
	}

	private static double fade(double x) {
		if (x <= 0) return 0;
		if (x >= 1) return 1;
		return x * x * (3 - 2 * x);
	}

	private static double sq(double x) {
		return x * x;
	}

	private static double rays(double x, double y) {
		double along = (y - 0.66 * x) / 1.20;
		double envelope = fade((along + 3.1) / 1.65) * fade((1.3 - along) / 1.35);
		double u = (x + 0.66 * y) / (1.28 + 0.088 * along);
		double beams = 0.22 * Math.exp(-1.72 * sq(u))
				+ 0.53 * Math.exp(-91 * sq(u + 0.45)) + 0.19 * Math.exp(-263 * sq(u + 0.28))
				+ 0.68 * Math.exp(-63 * sq(u + 0.04)) + 0.26 * Math.exp(-171 * sq(u - 0.17))
				+ 0.43 * Math.exp(-58 * sq(u - 0.48)) + 0.16 * Math.exp(-179 * sq(u - 0.72));
		double reflection = 0.37 * Math.exp(-0.59 * sq(x) - 1.22 * sq(y - 0.14));
		return (reflection + envelope * beams * 0.70) * fade(3.42 - Math.hypot(x, y));
	}

	private static double flame(double x, double y) {
		// The flame is on the wall, just above the first row of floor tiles.
		double depth = y - 0.09;
		if (depth <= 0) return 0;
		double edge = (0.14 + 0.97 * depth - Math.abs(x)) / (0.15 + 0.54 * depth);
		double d = Math.hypot(x, depth);
		return fade(edge) * fade(depth * 2.6) * fade((3.37 - d) / 1.42)
				* (0.53 * Math.exp(-0.18 * d * d) + 0.20 * Math.exp(-0.99 * d * d));
	}

	private static SmartTexture texture(boolean water) {
		String key = water ? COOL : WARM;
		if (TextureCache.contains(key)) return TextureCache.get(key);
		Pixmap bitmap = new Pixmap(SIZE, SIZE, Pixmap.Format.RGBA8888);
		bitmap.setBlending(Pixmap.Blending.None);
		for (int py = 0; py < SIZE; py++) {
			for (int px = 0; px < SIZE; px++) {
				double x = (px + 0.5) / TILE - SIDE * 0.5, y = (py + 0.5) / TILE - SIDE * 0.5;
				double power = water ? rays(x, y) : flame(x, y);
				double mix = fade((y + 1.45) / 1.84);
				int rgb = water ? (int) (157 - 76 * mix) << 24 | (int) (210 - 18 * mix) << 16
						| (int) (248 - 51 * mix) << 8 : 0xFFA05000;
				int alpha = (int) Math.round(Math.min(1, power) * 172);
				if (alpha > 0) bitmap.drawPixel(px, py, rgb | alpha);
			}
		}
		SmartTexture light = new SmartTexture(bitmap, SmartTexture.LINEAR, SmartTexture.CLAMP, false);
		TextureCache.put(key, light);
		return light;
	}
}
