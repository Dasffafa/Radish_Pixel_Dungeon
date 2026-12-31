package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Assets.Environment;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.glwrap.Blending;
import com.watabou.glwrap.Quad;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.NoosaScript;
import com.watabou.noosa.Visual;
import com.watabou.utils.RectF;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;

import java.nio.Buffer;
import java.nio.FloatBuffer;

public final class AtmosphericLight extends Visual {

	private static final int TILE = DungeonTilemap.SIZE;
	private static final int RADIUS = 3;
	private static final int SIDE = RADIUS * 2 + 1;
	private static final int SIZE = SIDE * TILE;
	private static final int BATCH = 256;
	private static final int GLOW_SIZE = 3 * TILE;
	private static final int MAX_GLOWS = 128;
	private static final String GLOW = AtmosphericLight.class.getName() + ".spell";
	private static final String WARM = AtmosphericLight.class.getName() + ".torch";
	private static final String COOL = AtmosphericLight.class.getName() + ".water";

	private final Level level;
	private final boolean warmPool;
	private final int[] torches;
	private final int[] pools;
	private final int[] scores;
	private final boolean[] observedWater;
	private int torchCount, poolCount;
	private final float[] glowX = new float[MAX_GLOWS], glowY = new float[MAX_GLOWS];
	private final int[] glowColor = new int[MAX_GLOWS];
	private final float[] glowPower = new float[MAX_GLOWS];
	private int glowCount;
	private final CharSprite[] reflections = new CharSprite[16];
	private int reflectionCount;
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
		observedWater = new boolean[level.length()];
	}

	public void invalidatePools() {
		dirty = true;
	}

	@Override
	public void update() {
		time += Game.elapsed;
		setting = SPDSettings.ambientLight();
		torchCount = glowCount = 0;
		while (reflectionCount > 0) reflections[--reflectionCount] = null;
	}

	// 地面先更新，随后由实际可见的火把报告位置。其他区域的装饰墙不发光。
	public void torch(int cell) {
		if (setting > 0 && torchCount < torches.length) torches[torchCount++] = cell;
	}

	public boolean acceptsSpells() {
		return setting > 0 && level == Dungeon.level && level.length() == pools.length && glowCount < MAX_GLOWS;
	}

	// 机关预警本身不受光影开关影响，只有周围的反光使用场景的照明预算和遮挡。
	public static void onTile(Visual source, int cell, int color, float strength) {
		AtmosphericLight light = GameScene.spellLight(source);
		if (light == null) return;
		int w = light.level.width();
		light.spell((cell % w + 0.5f) * TILE, (cell / w + 0.5f) * TILE, color, strength);
	}

	// 只记录这一帧的落光，粒子复用、法术中断或场景切换都无需额外回调。
	void spell(float x, float y, int color, float strength) {
		if (glowCount == MAX_GLOWS || strength <= 0 || !(x >= 0 && y >= 0 && x < width && y < height)) return;
		if (!open((int) (x / TILE) + (int) (y / TILE) * level.width())) return;
		// 扇形法术的弹道会从同一点散开，交汇处只保留更亮的一个光斑。
		for (int i = 0; i < glowCount; i++) {
			float dx = x - glowX[i], dy = y - glowY[i];
			if (dx * dx + dy * dy < TILE * TILE * 0.25f) {
				if (strength > glowPower[i]) {
					glowX[i] = x;
					glowY[i] = y;
					glowColor[i] = color;
					glowPower[i] = strength;
				}
				return;
			}
		}
		glowX[glowCount] = x;
		glowY[glowCount] = y;
		glowColor[glowCount] = color;
		glowPower[glowCount++] = strength;
	}

	void ray(float x, float y, float endX, float endY, int color, float strength) {
		float dx = endX - x, dy = endY - y;
		int steps = Math.max(1, Math.min(MAX_GLOWS, Math.round((float) Math.sqrt(dx * dx + dy * dy) / (0.75f * TILE))));
		for (int i = 0; i <= steps && glowCount < MAX_GLOWS; i++) {
			float t = i / (float) steps;
			spell(x + t * dx, y + t * dy, color, strength);
		}
	}

	// 在当前可见水面内用固定的位置次序打破平局，不消耗游戏随机数。
	private void findPools() {
		dirty = false;
		int w = level.width(), h = level.height();
		for (int y = 1; y < h - 1; y++) {
			for (int x = 1; x < w - 1; x++) {
				int cell = x + w * y;
				scores[cell] = 0;
				if (!open(cell) || !level.water[cell]) continue;
				int area = surface(cell, w);
				if (area >= 6) scores[cell] = area * 64 + ((x * 19 + y * 37 + x * y * 7) & 63);
			}
		}
		// 走进水池时，刚看见的高分格不能把仍有效的斜光挤走。普通分数最高为 9 * 64 + 63。
		for (int i = 0; i < poolCount; i++) {
			int cell = pools[i];
			if (!open(cell) || !level.water[cell]) continue;
			if (sameSurface(cell, w)) scores[cell] += 10 * 64;
		}
		poolCount = 0;
		for (int c = 0; c < level.length(); c++) {
			if (level.heroFOV[c]) observedWater[c] = level.water[c];
			if (scores[c] > 0 && peak(c, w, h)) pools[poolCount++] = c;
		}
	}

	// 只对比看得见的水岸。视野缩小时仍可保留旧点，暗处地形变化不会让光源跳动。
	private boolean sameSurface(int cell, int w) {
		for (int i = cell - w; i <= cell + w; i += w) {
			for (int k = i - 1; k <= i + 1; k++) {
				if (level.heroFOV[k] && (level.pit[k] || level.water[k] != observedWater[k])) return false;
			}
		}
		return true;
	}

	private int surface(int cell, int w) {
		// 不让暗处的水影响视野边缘的光束位置。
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
		// 从灯下的地面向外照，避免两侧的墙把扇形光束裁成一条线。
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
		for (int i = 0; i < reflectionCount; i++) drawReflection(reflections[i], intensity);
		if (glowCount > 0) drawSpells(intensity);
	}

	// 只收集地图上的可见角色。低档只画英雄，避免怪物密集时频繁切换纹理。
	public void reflect(CharSprite sprite) {
		if (setting == 0 || (setting == 1 && sprite.ch != Dungeon.hero) || reflectionCount == reflections.length
				|| level != Dungeon.level || !sprite.isVisible()
				|| !level.insideMap(sprite.ch.pos) || !level.heroFOV[sprite.ch.pos]) return;
		int below = sprite.ch.pos + level.width();
		if (level.water[sprite.ch.pos] || (below < level.length() && level.water[below])) {
			reflections[reflectionCount++] = sprite;
		}
	}

	// 逐行翻转当前动画帧，横向波纹裁在水面内，避免倒影越岸或盖住物品和预警。
	private void drawReflection(CharSprite sprite, float intensity) {
		if (!sprite.exists || !sprite.visible || sprite.parent == null || sprite.texture == null
				|| !sprite.canReflect() || sprite.angle != 0 || !level.insideMap(sprite.ch.pos) || !level.heroFOV[sprite.ch.pos]
				|| sprite.scale.x != 1 || sprite.scale.y != 1 || sprite.flipVertical || sprite.am <= 0
				|| sprite.width > 32 || sprite.height > 32 || sprite.width <= 0 || sprite.height <= 0) return;
		RectF frame = sprite.frame();
		if (frame == null) return;
		float foot = Math.round(sprite.y + sprite.height);
		float u = sprite.flipHorizontal ? frame.right : frame.left;
		float du = (frame.right - frame.left) / sprite.width * (sprite.flipHorizontal ? -1 : 1);
		float dv = (frame.bottom - frame.top) / sprite.height;
		int n = 0;
		for (int row = 0; row < sprite.height; row++) {
			float top = foot + row;
			if (top < 0 || top >= height) continue;
			int y = (int) top / TILE;
			float x = Math.round(sprite.x) + Math.round(Math.sin(time * 3 + top * 0.8) * (0.4 + row * 0.06));
			for (int col = Math.max(0, (int)x / TILE); col < level.width() && col*TILE < x + sprite.width; col++) {
				int cell = col + y * level.width();
				if (!level.water[cell] || !open(cell)) continue;
				float left = Math.max(x, col * TILE), right = Math.min(x + sprite.width, (col + 1) * TILE);
				if (right <= left) continue;
				if (n == 0) {
					if (vertices == null) vertices = Quad.createSet(BATCH);
					((Buffer) vertices).position(0);
				}
				Quad.fill(quad, left, right, top, top + 1, u + (left - x) * du, u + (right - x) * du,
						frame.bottom - row * dv, frame.bottom - (row + 1) * dv);
				vertices.put(quad);
				n++;
			}
		}
		if (n == 0) return;
		NoosaScript script = NoosaScript.get();
		sprite.texture.bind();
		script.camera(camera());
		script.uModel.valueM4(matrix);
		script.lighting(0.75f, 0.91f, 1f, sprite.am * 0.34f * intensity, 0, 0, 0, 0);
		script.drawQuadSet(vertices, n);
	}

	// 以移动的光心取纹理坐标，逐格裁掉视野外、实墙和墙后的部分。光影只画在地形层。
	private void drawSpells(float intensity) {
		if (vertices == null) vertices = Quad.createSet(BATCH);
		((Buffer) vertices).position(0);
		int w = level.width(), h = level.height(), n = 0;
		int color = 0;
		float power = 0;
		for (int i = 0; i < glowCount; i++) {
			float x = glowX[i], y = glowY[i];
			int cx = (int) (x / TILE), cy = (int) (y / TILE);
			int cell = cx + cy * w;
			if (!open(cell)) continue;
			if (n > 0 && (color != glowColor[i] || power != glowPower[i])) {
				flushSpell(n, color, power * intensity);
				((Buffer) vertices).position(0);
				n = 0;
			}
			color = glowColor[i];
			power = glowPower[i];
			float left = x - GLOW_SIZE / 2f, top = y - GLOW_SIZE / 2f;
			for (int ty = Math.max(0, (int) (top / TILE)); ty < h && ty * TILE < top + GLOW_SIZE; ty++) {
				for (int tx = Math.max(0, (int) (left / TILE)); tx < w && tx * TILE < left + GLOW_SIZE; tx++) {
					if (!reaches(cell, tx - cx, ty - cy)) continue;
					float u = (tx * TILE - left) / GLOW_SIZE, v = (ty * TILE - top) / GLOW_SIZE;
					Quad.fill(quad, tx * TILE, (tx + 1) * TILE, ty * TILE, (ty + 1) * TILE,
							u, u + TILE / (float) GLOW_SIZE, v, v + TILE / (float) GLOW_SIZE);
					vertices.put(quad);
					if (++n == BATCH) {
						flushSpell(n, color, power * intensity);
						((Buffer) vertices).position(0);
						n = 0;
					}
				}
			}
		}
		if (n > 0) flushSpell(n, color, power * intensity);
	}

	private void flushSpell(int n, int color, float power) {
		drawBatch(n, glowTexture(), (color >>> 16) / 255f, ((color >>> 8) & 255) / 255f, (color & 255) / 255f, power);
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
		if (water && warmPool) {
			drawBatch(n, texture(true), 1.3f, 0.61f, 0.32f, 0.68f * pulse * intensity);
		} else {
			drawBatch(n, texture(water), 1, 1, 1, pulse * intensity);
		}
	}

	private void drawBatch(int n, SmartTexture texture, float r, float g, float b, float power) {
		NoosaScript script = NoosaScript.get();
		texture.bind();
		script.camera(camera());
		script.uModel.valueM4(matrix);
		script.lighting(r * rm, g * gm, b * bm, am * power, ra, ga, ba, aa);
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
		// 火苗在第一行地面上方的墙上。
		double depth = y - 0.09;
		if (depth <= 0) return 0;
		double edge = (0.14 + 0.97 * depth - Math.abs(x)) / (0.15 + 0.54 * depth);
		double d = Math.hypot(x, depth);
		return fade(edge) * fade(depth * 2.6) * fade((3.37 - d) / 1.42)
				* (0.53 * Math.exp(-0.18 * d * d) + 0.20 * Math.exp(-0.99 * d * d));
	}

	private static SmartTexture glowTexture() {
		if (TextureCache.contains(GLOW)) return TextureCache.get(GLOW);
		Pixmap bitmap = new Pixmap(GLOW_SIZE, GLOW_SIZE, Pixmap.Format.RGBA8888);
		bitmap.setBlending(Pixmap.Blending.None);
		for (int y = 0; y < GLOW_SIZE; y++) {
			for (int x = 0; x < GLOW_SIZE; x++) {
				double d = Math.hypot(x + 0.5 - GLOW_SIZE / 2, y + 0.5 - GLOW_SIZE / 2);
				double falloff = fade(1 - d / (GLOW_SIZE / 2 - 1));
				bitmap.drawPixel(x, y, 0xFFFFFF00 | (int) Math.round(255 * falloff * falloff));
			}
		}
		SmartTexture glow = new SmartTexture(bitmap, SmartTexture.LINEAR, SmartTexture.CLAMP, false);
		TextureCache.put(GLOW, glow);
		return glow;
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
