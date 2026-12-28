package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.SmallGrassMiniLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.plants.VineTrap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;

public class SceneDetails extends Gizmo {

	private static final int SIZE = DungeonTilemap.SIZE;
	private static final float RAIN_VOLUME = 0.10f;
	private final Level level = Dungeon.level;
	private final ColorBlock pixel = new ColorBlock(1, 1, 0xFFFFFFFF);
	final EnchantmentTrail trail = new EnchantmentTrail();
	private final int[] falls = new int[12];
	private final int[] sources = new int[falls.length];
	private final int[] vines = new int[21 * 21];
	private int vineCount;
	private final int[] rainCells = level instanceof SmallGrassMiniLevel ? new int[vines.length] : null;
	private int rainCount;
	private float rainIn;
	private int count, frog = -1, beetle = -1, pool = -1;
	private float time, scanIn, dripIn = 6f;
	private int dripCell = -1;
	private float frogWait, beetleWait;

	@Override
	public void destroy() {
		trail.destroy();
		pixel.destroy();
		super.destroy();
	}

	private boolean seen(int cell) {
		return cell >= 0 && cell < level.length() && level.heroFOV[cell];
	}

	private boolean beside(int cell, boolean[] terrain) {
		int w = level.width();
		return (seen(cell-1) && terrain[cell-1]) || (seen(cell+1) && terrain[cell+1])
				|| (seen(cell-w) && terrain[cell-w]) || (seen(cell+w) && terrain[cell+w]);
	}

	private boolean ground(int cell) {
		if (!seen(cell) || cell == Dungeon.hero.pos || level.heaps.get(cell, null) != null) return false;
		int tile = level.map[cell];
		if (tile != Terrain.EMPTY && tile != Terrain.GRASS && tile != Terrain.EMPTY_DECO) return false;
		Char ch = Actor.findChar(cell);
		// 飞行不踩地。隐形单位也不能借装饰物的消失暴露位置。
		return ch == null || ch.flying || ch.invisible > 0;
	}

	private boolean known(int cell) {
		return cell >= 0 && cell < level.length() && (level.heroFOV[cell] || level.visited[cell] || level.mapped[cell]);
	}

	// 瀑布随已探明的地形显示，平移镜头时也能看到。仍由迷雾统一压暗。
	private void scanFalls() {
		count = 0;
		Camera view = Camera.main;
		if (view == null) return;
		int w = level.width();
		int left = Math.max(1, (int) (view.scroll.x / SIZE) - 1);
		int top = Math.max(1, (int) (view.scroll.y / SIZE) - 1);
		int right = Math.min(w - 2, (int) ((view.scroll.x + view.width) / SIZE) + 1);
		int bottom = Math.min(level.height() - 2, (int) ((view.scroll.y + view.height) / SIZE) + 1);
		for (int y = top; y <= bottom && count < falls.length; y++) {
			for (int x = left; x <= right && count < falls.length; x++) {
				int c = x + y * w;
				if (!level.water[c] || !known(c)) continue;
				edge(c, c + w);
				edge(c, c - 1);
				edge(c, c + 1);
			}
		}
	}

	// 只扫描英雄附近。按格号确定小生物的位置，避免渲染帧数干扰地牢随机序列。
	private void scan() {
		scanFalls();
		vineCount = 0;
		rainCount = 0;
		pool = -1;
		// 视野扩展不迁移已有动物。原栖息地消失时留出空档，避免同一帧换格。
		if (frog >= 0 && (!ground(frog) || !beside(frog, level.water))) {
			frog = -1;
			frogWait = 1.5f;
		}
		if (beetle >= 0 && (!ground(beetle) || !beside(beetle, level.solid) || beside(beetle, level.water))) {
			beetle = -1;
			beetleWait = 1.5f;
		}
		boolean findFrog = frog < 0 && frogWait <= 0;
		boolean findBeetle = beetle < 0 && beetleWait <= 0;
		int w = level.width(), cx = Dungeon.hero.pos % w, cy = Dungeon.hero.pos / w;
		for (int y = Math.max(1, cy - 10); y <= Math.min(level.height() - 2, cy + 10); y++) {
			for (int x = Math.max(1, cx - 10); x <= Math.min(w - 2, cx + 10); x++) {
				int c = x + y * w;
				if (!seen(c)) continue;
				if (rainCells != null && !level.solid[c] && !level.pit[c]) rainCells[rainCount++] = c;
				if (hasVine(c)) vines[vineCount++] = c;
				if (level.water[c]) {
					if (pool < 0 || level.distance(c, Dungeon.hero.pos) < level.distance(pool, Dungeon.hero.pos)) pool = c;
				} else if ((findFrog || findBeetle) && ground(c)) {
					if (beside(c, level.water)) {
						if (findFrog && (frog < 0 || c % 17 < frog % 17)) frog = c;
					} else if (findBeetle && beside(c, level.solid)
							&& (beetle < 0 || c % 23 < beetle % 23)) {
						beetle = c;
					}
				}
			}
		}
	}

	private boolean hasVine(int cell) {
		return seen(cell) && level.map[cell] == Terrain.FURROWED_GRASS && level.plants.get(cell, null) instanceof VineTrap;
	}

	private void edge(int from, int to) {
		if (count < falls.length && known(to) && level.map[to] == Terrain.CHASM) {
			sources[count] = from;
			falls[count++] = to;
		}
	}

	@Override
	public void update() {
		if (Dungeon.level != level || Dungeon.hero == null || Emitter.freezeEmitters) return;
		float dt = Math.min(Game.elapsed, 0.1f);
		time += dt;
		if (frogWait > 0) frogWait -= dt;
		if (beetleWait > 0) beetleWait -= dt;
		if ((scanIn -= dt) <= 0) {
			scan();
			scanIn = 0.25f;
		}
		if (rainCount > 0 && (rainIn -= dt) <= 0) {
			float pitch = 1f + 0.05f * (float)Math.sin(time * 1.7f);
			Sample.INSTANCE.play(Assets.Sounds.MOSS_RAIN, RAIN_VOLUME, pitch);
			rainIn = 1.5f / pitch;
		}
		float before = dripIn;
		dripIn -= dt;
		if (before > 0.3f && dripIn <= 0.3f) dripCell = pool;
		if (before > 0 && dripIn <= 0 && seen(dripCell) && level.water[dripCell]) {
			Sample.INSTANCE.play(Assets.Sounds.AMBIENT_DRIP, 0.23f, 0.95f + (dripCell % 5) * 0.03f);
		}
		if (dripIn < -0.45f) {
			dripCell = -1;
			dripIn = 7 + (int)time % 5;
		}
	}

	@Override
	public void draw() {
		if (Dungeon.level != level || Dungeon.hero == null) return;
		int w = level.width(), color = ImpactBurst.waterColor();
		if (rainCount > 0) drawRain(w);
		for (int i = 0; i < vineCount; i++) {
			int cell = vines[i];
			if (!hasVine(cell)) continue;
			int x = cell % w * SIZE + 8, y = cell / w * SIZE + 11;
			float glow = 0.8f + 0.2f * (float)Math.sin(4 * time + cell);
			rect(x-4, y, 8, 2, 0x194626, 1);
			for (int side = -1; side <= 1; side += 2) {
				rect(x+side*3-1, y-2, 2, 3, 0x6ECB49, glow);
				rect(x+side*2-1, y-3, 2, 1, 0xD6FF70, glow);
				rect(x+side*5-1, y-1, 2, 1, 0x98EE69, glow);
			}
			rect(x-2, y, 4, 1, 0xA8F359, glow);
		}
		for (int i = 0; i < count; i++) {
			int src = sources[i], dst = falls[i];
			if (!known(src) || !known(dst) || !level.water[src] || level.map[dst] != Terrain.CHASM) continue;
			int side = dst % w - src % w;
			int x = dst % w * SIZE, y = dst / w * SIZE;
			float foam = 0.48f + 0.12f * (float)Math.sin(12 * time + src);
			int lip = side < 0 ? SIZE - 1 : 0;
			rect(x + lip, y, side == 0 ? SIZE : 1, side == 0 ? 1 : SIZE, color, foam);
			for (int k = 0; k < (side == 0 ? 6 : 3); k++) {
				float phase = time * 2.2f + k * 0.38f + src * 0.17f;
				float p = phase % 1;
				int offset = 1 + (src + k * 5 + (int)phase * 3) % 14;
				float dx = side == 0 ? offset : lip + side * p * (4 + k * 2);
				float dy = side == 0 ? 1 + p * (2 + 9 * p) : offset * 0.55f + p * p * 4;
				rect(x + dx, y + dy, 1, 1 + 2 * p, (k & 1) == 0 ? color : 0xDEFFFF, 0.85f * (1 - p * p));
			}
		}
		if (seen(dripCell) && level.water[dripCell]) {
			int x = dripCell % w * SIZE + 8, y = dripCell / w * SIZE + 8;
			if (dripIn > 0) rect(x, y - 120 * dripIn * (0.6f - dripIn), 1, 3, 0xDEFFFF, 0.9f);
			else for (int side = -1; side <= 1; side += 2) rect(x + side * (1 - dripIn * 13), y, 2, 1, color, 1 + dripIn * 2);
		}
		if (ground(frog) && beside(frog, level.water)) {
			float hop = Math.max(0, 1 - Math.abs(time % 4 - 2) * 4);
			int x = frog % w * SIZE + 8 + Math.round(3 * (float)Math.sin(time * 0.8f));
			int y = frog / w * SIZE + 10 - Math.round(4 * hop);
			rect(x-3, y, 6, 2, 0x355C38, 1);
			rect(x-2, y-1, 4, 2, 0x86B94C, 1);
			rect(x-2, y-2, 1, 1, 0xEFF591, 1);
			rect(x+1, y-2, 1, 1, 0xEFF591, 1);
		}
		if (ground(beetle) && beside(beetle, level.solid)) {
			int x = beetle % w * SIZE + 8 + Math.round(4 * (float)Math.sin(time * 3));
			int y = beetle / w * SIZE + 8 + Math.round(2 * (float)Math.cos(time * 5));
			int dir = Math.cos(time * 3) > 0 ? 1 : -1;
			rect(x-2, y, 4, 2, 0x331F1B, 1);
			rect(x-1, y, 2, 1, 0xB57341, 1);
			rect(x+dir*2, y-1, 1, 1, 0x46251C, 1);
			rect(x+dir*2, y+2, 1, 1, 0x46251C, 1);
		}
	}

	private void drawRain(int width) {
		for (int i = 0; i < rainCount; i++) {
			int cell = rainCells[i];
			if (!seen(cell) || level.solid[cell] || level.pit[cell]) continue;
			// 以格号错开落雨的间隔与落点，雨丝和水花都不越出可见地格。
			float cycle = time * (0.65f + cell % 7 * 0.07f) + cell * 0.618034f;
			float age = cycle - (int)cycle;
			if (age >= 0.32f) continue;
			int x = cell % width * SIZE + 3 + (cell * 7 + (int)cycle * 3) % 10;
			int y = cell / width * SIZE;
			if (age < 0.18f) {
				int tail = Math.round(age * 60);
				rect(x, y + tail, 1, 4, 0xAAE3ED, 0.36f);
				rect(x, y + tail + 3, 1, 1, 0xDAFFFF, 0.46f);
			} else {
				float fade = (0.32f - age) / 0.14f;
				if (level.water[cell]) {
					int radius = Math.round(2 * (1 - fade));
					rect(x - radius, y + 14, 1 + 2 * radius, 1, 0xB7F2FF, 0.66f * fade);
				} else {
					rect(x - 1, y + 13, 1, 1, 0xDCFFFF, 0.55f * fade);
					rect(x + 1, y + 14, 1, 1, 0xB5E1E1, 0.42f * fade);
				}
			}
		}
	}

	public void rect(float x, float y, float width, float height, int color, float alpha) {
		pixel.camera = camera();
		pixel.x = Math.round(x);
		pixel.y = Math.round(y);
		pixel.size(width, height);
		pixel.hardlight(color);
		pixel.alpha(alpha);
		pixel.draw();
	}
}
