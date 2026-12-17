package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.plants.VineTrap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;

public class SceneDetails extends Gizmo {

	private static final int SIZE = DungeonTilemap.SIZE;
	private final Level level = Dungeon.level;
	private final ColorBlock pixel = new ColorBlock(1, 1, 0xFFFFFFFF);
	private final int[] falls = new int[12];
	private final int[] sources = new int[falls.length];
	private final int[] vines = new int[21 * 21];
	private int vineCount;
	private int count, frog = -1, beetle = -1, pool = -1;
	private float time, scanIn, dripIn = 6f;
	private int dripCell = -1;

	@Override
	public void destroy() {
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
		return tile == Terrain.EMPTY || tile == Terrain.GRASS || tile == Terrain.EMPTY_DECO;
	}

	// 只扫描英雄附近。按格号确定小生物的位置，避免渲染帧数干扰地牢随机序列。
	private void scan() {
		count = 0;
		vineCount = 0;
		frog = beetle = pool = -1;
		int w = level.width(), cx = Dungeon.hero.pos % w, cy = Dungeon.hero.pos / w;
		for (int y = Math.max(1, cy - 10); y <= Math.min(level.height() - 2, cy + 10); y++) {
			for (int x = Math.max(1, cx - 10); x <= Math.min(w - 2, cx + 10); x++) {
				int c = x + y * w;
				if (!seen(c)) continue;
				if (hasVine(c)) vines[vineCount++] = c;
				if (level.water[c]) {
					if (pool < 0 || level.distance(c, Dungeon.hero.pos) < level.distance(pool, Dungeon.hero.pos)) pool = c;
					edge(c, c + w);
					edge(c, c - w);
					edge(c, c - 1);
					edge(c, c + 1);
				} else if (ground(c)) {
					if (beside(c, level.water)) {
						if (frog < 0 || c % 17 < frog % 17) frog = c;
					} else if (beside(c, level.solid)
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
		if (count < falls.length && seen(to) && level.map[to] == Terrain.CHASM) {
			sources[count] = from;
			falls[count++] = to;
		}
	}

	@Override
	public void update() {
		if (Dungeon.level != level || Dungeon.hero == null || Emitter.freezeEmitters) return;
		float dt = Math.min(Game.elapsed, 0.1f);
		time += dt;
		if ((scanIn -= dt) <= 0) {
			scan();
			scanIn = 0.25f;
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
			if (!seen(src) || !seen(dst) || !level.water[src] || level.map[dst] != Terrain.CHASM) continue;
			int dx = dst % w - src % w, dy = dst / w - src / w;
			int x = dst % w * SIZE + 8 - dx * 7, y = dst / w * SIZE + 8 - dy * 7;
			for (int k = -2; k <= 2; k++) {
				float p = (time * 1.8f + (k + 2) * 0.37f + (src % 7) * 0.43f) % 1;
				int px = x + (dx == 0 ? k * 2 : 0), py = y + (dy == 0 ? k * 2 : 0);
				rect(px, py, 2, 1, 0xDEFFFF, 0.35f + p * 0.55f);
				rect(px, py + 1, 2, 1 + p * 3, color, 0.35f * (1-p));
				rect(px + dx * p * 4, py + dy * p * 5 + p * p * 5, 2, 2 + p * 2, color, 0.9f * (1-p));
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
