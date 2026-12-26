package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.DragonBreath;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Bones;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DragonOrb;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.AquaBlast;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfClairvoyance;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class DragonBossLevel extends Level {

	private static final int SIDE = 37;
	private static final int CENTER = SIDE / 2;
	private static final int NEST = CENTER * SIDE + CENTER;
	private final int[] cores = new int[8];

	@Override
	public String tilesTex() {
		return Assets.Environment.TILES_CAVES_GNOLL;
	}

	@Override
	public String waterTex() {
		return Assets.Environment.WATER_C;
	}

	@Override
	protected boolean build() {
		setSize(SIDE, SIDE);
		// 内圈留出战斗空间。八条通路穿过可凿的岩柱，外圈绕通所有龙核。
		for (int y = 1 - CENTER; y < CENTER; y++) {
			for (int x = 1 - CENTER; x < CENTER; x++) {
				int far = Math.max(Math.abs(x), Math.abs(y));
				int near = Math.min(Math.abs(x), Math.abs(y));
				boolean cavern = far <= 11 && far + near <= 17;
				boolean spoke = near <= 1 || far - near <= 2;
				boolean ring = far >= 9 || far + near >= 13;
				boolean stairway = Math.abs(x) <= 2 && Math.abs(y) >= 10;
				if (stairway || (cavern && (far <= 5 || spoke || ring))) {
					map[NEST + x + y * SIDE] = Terrain.EMPTY;
				}
			}
		}

		int offset = Random.IntRange(2, 3);
		for (int i = 0; i < 4; i++) {
			int forward = PathFinder.CIRCLE4[i];
			int side = PathFinder.CIRCLE4[(i + 1) % 4];
			// 正向龙核偏离主路，给出入口和巨型单位留足转身空间。
			cores[2 * i] = NEST + 12 * forward + (Random.Int(2) == 0 ? -3 : 3) * side;
			cores[2 * i + 1] = NEST + 10 * (forward + side);
			map[NEST + 6 * forward + offset * side] = Terrain.MINE_BOULDER;
			map[NEST + 6 * forward - offset * side] = Terrain.MINE_BOULDER;
		}
		for (int core : cores) {
			for (int y = -2; y <= 2; y++) {
				for (int x = -2; x <= 2; x++) {
					if (x * x + y * y <= 5) map[core + x + y * SIDE] = Terrain.EMPTY;
				}
			}
		}
		for (int i = 0; i < map.length; i++) {
			if (map[i] == Terrain.EMPTY && Random.Int(5) == 0) map[i] = Terrain.EMPTY_DECO;
		}

		int up = NEST + 15 * SIDE, down = NEST - 15 * SIDE;
		map[up] = Terrain.ENTRANCE;
		map[down] = Terrain.LOCKED_EXIT;
		transitions.add(new LevelTransition(this, up, LevelTransition.Type.REGULAR_ENTRANCE));
		transitions.add(new LevelTransition(this, down, LevelTransition.Type.REGULAR_EXIT));

		MiningLevel.BorderTopDarken top = new MiningLevel.BorderTopDarken();
		top.setRect(0, 0, SIDE, 1);
		customTiles.add(top);
		MiningLevel.BorderWallsDarken walls = new MiningLevel.BorderWallsDarken();
		walls.setRect(0, 0, SIDE, SIDE);
		customWalls.add(walls);
		return true;
	}

	@Override
	protected void createMobs() {
		CaveDragon dragon = new CaveDragon();
		dragon.pos = NEST;
		mobs.add(dragon);
		for (int pos : cores) {
			DragonCore core = new DragonCore();
			core.pos = pos;
			mobs.add(core);
		}
	}

	@Override
	protected void createItems() {
		// 无祝福复活会把旧地面的物品和背包送回入口，不能再发一份补给。
		if (InterlevelScene.mode != InterlevelScene.Mode.RESURRECT) {
			drop(new DragonOrb(), entrance() - 1);
			drop(new StoneOfClairvoyance(), entrance() - SIDE);
			drop(new AquaBlast().quantity(8), entrance() + 1);
		}
		Random.pushGenerator(Random.Long());
		try {
			ArrayList<Item> remains = Bones.get();
			if (remains != null) {
				for (Item item : remains) drop(item, entrance() + SIDE).setHauntedIfCursed().type = Heap.Type.REMAINS;
			}
		} finally {
			Random.popGenerator();
		}
	}

	@Override
	public int randomRespawnCell(Char ch) {
		ArrayList<Integer> options = new ArrayList<>();
		for (int offset : PathFinder.NEIGHBOURS8) {
			int c = entrance() + offset;
			if (passable[c] && findMob(c) == null && Actor.findChar(c) == null
					&& (!Char.hasProp(ch, Char.Property.LARGE) || openSpace[c])) options.add(c);
		}
		return options.isEmpty() ? -1 : Random.element(options);
	}

	@Override
	public Actor addRespawner() {
		return null;
	}

	@Override
	public boolean activateTransition(Hero hero, LevelTransition transition) {
		if (locked || (transition.type == LevelTransition.Type.REGULAR_EXIT && map[exit()] != Terrain.EXIT)) return false;
		return super.activateTransition(hero, transition);
	}

	@Override
	public void seal() {
		if (locked) return;
		super.seal();
		Statistics.qualifiedForBossChallengeBadge = true;
		set(entrance(), Terrain.EMPTY);
		GameScene.updateMap(entrance());
		Dungeon.observe();
	}

	@Override
	public void unseal() {
		super.unseal();
		set(entrance(), Terrain.ENTRANCE);
		set(exit(), Terrain.EXIT);
		GameScene.updateMap(entrance());
		GameScene.updateMap(exit());
		Dungeon.observe();
	}

	@Override
	public boolean setCellToWater(boolean includeTraps, int cell) {
		boolean changed = super.setCellToWater(includeTraps, cell);
		if (water[cell] && blobs.containsKey(DragonBreath.class)) blobs.get(DragonBreath.class).clear(cell);
		return changed;
	}

	@Override
	public void occupyCell(Char ch) {
		super.occupyCell(ch);
		if (Blob.volumeAt(ch.pos, DragonBreath.class) > 0) DragonBreath.ignite(ch, 5);
	}

	@Override
	public String tileName(int tile) {
		return tile == Terrain.MINE_BOULDER ? Messages.get(MiningLevel.class, "boulder_name") : super.tileName(tile);
	}

	@Override
	public String tileDesc(int tile) {
		if (tile == Terrain.MINE_BOULDER) return Messages.get(MiningLevel.class, "boulder_desc");
		if (tile == Terrain.WALL) return Messages.get(MiningLevel.class, "wall_desc");
		if (tile == Terrain.LOCKED_EXIT) return Messages.get(this, "exit_desc");
		return super.tileDesc(tile);
	}
}
