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
		// 每个方向各留一处独立的龙核矿穴。径向的碎石带可以直接凿穿，不需要赌挖掘方向。
		hollow(NEST, 7, true);
		for (int i = 0; i < cores.length; i++) {
			int dx = PathFinder.CIRCLE8[i] % SIDE;
			if (dx > 1) dx -= SIDE;
			if (dx < -1) dx += SIDE;
			int dy = (PathFinder.CIRCLE8[i] - dx) / SIDE;
			int reach = (dx * dy == 0 ? 11 : 8) + Random.Int(2);
			int step = dx + SIDE * dy;
			int end = NEST + reach * step;
			cores[i] = end + Random.IntRange(-1, 1) * (dy - SIDE * dx);
			hollow(cores[i], 3, true);
			for (int d = 4; d < reach; d++) {
				int cell = NEST + d * step;
				if (map[cell] == Terrain.WALL) map[cell] = Terrain.MINE_BOULDER;
			}
		}

		int up = NEST + 15 * SIDE, down = NEST - 15 * SIDE;
		for (int stairs : new int[]{up, down}) {
			hollow(stairs, 3, false);
		}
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

	private void hollow(int center, int radius, boolean rubble) {
		for (int y = -radius; y <= radius; y++) {
			for (int x = -radius; x <= radius; x++) {
				int d2 = x * x + y * y;
				if (d2 > radius * radius || (rubble && d2 > (radius - 1) * (radius - 1) && Random.Int(3) == 0)) continue;
				int cell = center + x + SIDE * y;
				if (!insideMap(cell)) continue;
				if (rubble && d2 > 6 && Random.Int(6) == 0) map[cell] = Terrain.MINE_BOULDER;
				else map[cell] = Random.Int(5) == 0 ? Terrain.EMPTY_DECO : Terrain.EMPTY;
			}
		}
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
