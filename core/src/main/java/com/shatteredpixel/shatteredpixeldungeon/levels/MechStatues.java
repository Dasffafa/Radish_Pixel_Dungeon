package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.MechStatue;
import com.shatteredpixel.shatteredpixeldungeon.effects.StatueSlide;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Arrays;

import static com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel.throne;

public final class MechStatues {
	private final CityBossLevel.Mech level;
	private int[] positions = {throne - 4, throne - 3, throne + 3, throne + 4};
	private int[] health = new int[positions.length];

	MechStatues(CityBossLevel.Mech level) {
		this.level = level;
		Arrays.fill(health, MechStatue.HEALTH);
	}

	void storeInBundle(Bundle bundle) {
		bundle.put("statue_cells", positions);
		bundle.put("statue_health", health);
	}

	boolean restoreFromBundle(Bundle bundle) {
		if (!bundle.contains("statue_cells")) return false;
		positions = bundle.getIntArray("statue_cells");
		health = bundle.getIntArray("statue_health");
		return true;
	}

	public boolean contains(int cell) {
		if (!level.insideMap(cell) || level.map[cell] != Terrain.STATUE) return false;
		for (int pos : positions) if (pos == cell) return true;
		return false;
	}

	private boolean canMoveTo(int to) {
		return level.insideMap(to) && level.insideArena(to) && (Terrain.flags[level.map[to]] & Terrain.SOLID) == 0
				&& !level.pit[to] && Actor.findChar(to) == null;
	}

	public void pull(int cell, int to) {
		if (!contains(cell) || !canMoveTo(to)) return;
		for (int i = 0; i < positions.length; i++) {
			if (positions[i] != cell) continue;
			int[] from = positions.clone();
			positions[i] = to;
			ArrayList<Integer> moves = new ArrayList<>();
			moves.add(i);
			move(from, moves, true);
			return;
		}
	}

	public void push(int center, int[] area) {
		// 所有目的格都按击退前的占用情况判定，不会因为先挪了前一座而连推。
		int[] from = positions.clone();
		ArrayList<Integer> moves = new ArrayList<>();
		for (int cell : area) {
			if (!contains(cell) || !level.adjacent(cell, center)) continue;
			int to = cell + (cell - center);
			if (!canMoveTo(to)) continue;
			for (int i = 0; i < from.length; i++) {
				if (from[i] != cell) continue;
				positions[i] = to;
				moves.add(i);
			}
		}
		if (!moves.isEmpty()) move(from, moves, false);
	}

	private void move(int[] from, ArrayList<Integer> moves, boolean hooked) {
		for (int i : moves) {
			int cell = from[i], to = positions[i];
			Char body = Actor.findChar(cell);
			if (body instanceof MechStatue) {
				body.pos = to;
				if (body.sprite != null) body.sprite.place(to);
			}
			Level.set(cell, Terrain.EMPTY_DECO, level);
			if (level.plants.get(to) != null) level.uproot(to);
			for (Blob blob : level.blobs.values()) blob.clear(to);
			Level.set(to, Terrain.EMPTY, level);
			GameScene.updateMap(cell);
			GameScene.updateMap(to);
		}
		refreshTiles();
		// 和角色击退一样，先保存终点并更新通行性，平移结束后才在终点画出静态贴图。
		for (int i : moves) {
			int to = positions[i];
			Level.set(to, Terrain.STATUE, level);
			if (level.heaps.get(to) != null) ejectAfterAction();
		}
		syncBodies();
		Dungeon.observe();
		int[] arrived = positions.clone();
		StatueSlide.play(level, from, arrived, moves, hooked, () -> {
			for (int i : moves) GameScene.updateMap(arrived[i]);
			refreshTiles();
		});
	}

	private void refreshTiles() {
		for (CustomTilemap t : level.customTiles) {
			if (t instanceof CityBossLevel.CustomGroundVisuals) GameScene.add(t, false);
		}
		for (CustomTilemap t : level.customWalls) {
			if (t instanceof CityBossLevel.CustomWallVisuals) GameScene.add(t, true);
		}
	}

	private void remove(int i) {
		int pos = positions[i];
		positions[i] = -1;
		Char body = Actor.findChar(pos);
		if (body instanceof MechStatue) ((MechStatue) body).banish();
		Level.set(pos, Terrain.EMPTY_DECO, level);
		GameScene.updateMap(pos);
	}

	public void shatter(int cell) {
		for (int i = 0; i < positions.length; i++) {
			if (positions[i] != cell) continue;
			remove(i);
			syncBodies();
			refreshTiles();
			Dungeon.observe();
			return;
		}
	}

	void openDoors(int top, int bottom) {
		for (int i = 0; i < positions.length; i++) {
			int pos = positions[i];
			if (contains(pos) && (level.adjacent(pos, top) || level.adjacent(pos, bottom))) remove(i);
		}
		syncBodies();
		refreshTiles();
	}

	// 与虚空锁链一样按八方向通行格判定。只有移开雕像后能到达的区域才算雕像封路。
	private boolean enclosed() {
		boolean[] path = BArray.or(level.passable, level.avoid, null);
		int start = Dungeon.hero.pos;
		if (!path[start]) return false;
		PathFinder.buildDistanceMap(start, path);
		ArrayList<Integer> blocked = new ArrayList<>();
		for (int i = 0; i < path.length; i++) {
			if (path[i] && level.insideArena(i) && PathFinder.distance[i] == Integer.MAX_VALUE) blocked.add(i);
		}
		if (blocked.isEmpty()) return false;
		for (int pos : positions) if (contains(pos)) path[pos] = true;
		PathFinder.buildDistanceMap(start, path);
		for (int cell : blocked) if (PathFinder.distance[cell] != Integer.MAX_VALUE) return true;
		return false;
	}

	private void syncBodies() {
		boolean sealed = enclosed();
		for (int i = 0; i < positions.length; i++) {
			int pos = positions[i];
			if (!contains(pos)) continue;
			Char ch = Actor.findChar(pos);
			if (sealed && ch == null) {
				MechStatue body = new MechStatue();
				body.HP = health[i];
				body.pos = pos;
				GameScene.add(body);
			} else if (!sealed && ch instanceof MechStatue) {
				health[i] = ch.HP;
				((MechStatue) ch).banish();
			}
		}
	}

	void ejectAfterAction() {
		if (level == Dungeon.level && Dungeon.hero.buff(Eject.class) == null) {
			Buff.affect(Dungeon.hero, Eject.class).schedule();
		}
	}

	public static final class Eject extends Buff {
		{
			actPriority = HERO_PRIO - 1;
		}

		private void schedule() {
			// 同一刻先轮到英雄做决定，实际花费时间后才轮到弹出物品。
			postpone(Dungeon.hero.cooldown());
		}

		@Override
		public boolean act() {
			detach();
			if (Dungeon.level instanceof CityBossLevel.Mech) ((CityBossLevel.Mech) Dungeon.level).statues.eject();
			return true;
		}
	}

	private void eject() {
		for (int pos : positions) {
			if (!contains(pos)) continue;
			Heap heap = level.heaps.get(pos);
			if (heap == null || heap.type != Heap.Type.HEAP) continue;
			ArrayList<Integer> choices = new ArrayList<>();
			for (int offset : PathFinder.NEIGHBOURS8) {
				int other = pos + offset;
				if (level.passable[other] && !level.solid[other]) choices.add(other);
			}
			if (choices.isEmpty()) continue;
			while (!heap.isEmpty()) level.drop(heap.pickUp(), Random.element(choices)).sprite.drop(pos);
		}
	}
}
