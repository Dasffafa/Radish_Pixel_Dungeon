package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
import com.shatteredpixel.shatteredpixeldungeon.levels.builders.FigureEightBuilder;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.MiningLevelPainter;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom.SizeCategory;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.CaveRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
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
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfClairvoyance;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class DragonBossLevel extends Level {

	// 只复用矿洞的布局和涂绘，任务房本身会布置豺狼、矿工和支线出口。
	private static class Cavern extends CaveRoom {
		private final LevelTransition.Type stairs;

		Cavern(SizeCategory size, LevelTransition.Type stairs) {
			sizeCat = size;
			this.stairs = stairs;
		}

		@Override
		public int minWidth() { return Math.max(7, super.minWidth()); }

		@Override
		public int minHeight() { return Math.max(7, super.minHeight()); }

		@Override
		public boolean isEntrance() { return stairs == LevelTransition.Type.REGULAR_ENTRANCE; }

		@Override
		public boolean isExit() { return stairs == LevelTransition.Type.REGULAR_EXIT; }
	}

	private int nest;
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
		Cavern entrance = new Cavern(SizeCategory.NORMAL, LevelTransition.Type.REGULAR_ENTRANCE);
		Cavern exit = new Cavern(SizeCategory.NORMAL, LevelTransition.Type.REGULAR_EXIT);
		ArrayList<Room> caverns = new ArrayList<>();
		caverns.add(new Cavern(SizeCategory.GIANT, null));
		for (int i = 0; i < 3; i++) caverns.add(new Cavern(SizeCategory.LARGE, null));
		int small = Random.NormalIntRange(6, 8);
		for (int i = 0; i < small; i++) caverns.add(new Cavern(SizeCategory.NORMAL, null));

		ArrayList<Room> rooms = new ArrayList<>(caverns);
		rooms.add(entrance);
		rooms.add(exit);
		Random.shuffle(rooms);
		rooms = new FigureEightBuilder().setPathLength(0.8f, new float[]{1})
				.setTunnelLength(new float[]{1}, new float[]{1}).build(rooms);
		if (rooms == null || !new MiningLevelPainter().setWater(0.35f, 6).setGrass(0.10f, 3).paint(this, rooms)) {
			return false;
		}

		int up = landing(entrance, Terrain.ENTRANCE);
		landing(exit, Terrain.LOCKED_EXIT);
		Random.shuffle(caverns);
		int placed = 0;
		nest = -1;
		for (Room room : caverns) {
			int cell = pointToCell(room.center());
			if (distance(cell, up) <= 8) continue;
			if (nest < 0 && room.minWidth() >= SizeCategory.LARGE.minDim && distance(cell, up) > 10) {
				nest = cell;
				for (int y = -2; y <= 2; y++) for (int x = -2; x <= 2; x++) {
					map[cell + y * width() + x] = Terrain.MINE_BOULDER;
				}
				map[cell] = Terrain.EMPTY;
			} else {
				for (int offset : PathFinder.NEIGHBOURS9) map[cell + offset] = Terrain.EMPTY;
				if (placed < cores.length) cores[placed++] = cell;
				for (int offset : PathFinder.NEIGHBOURS8) {
					int rock = cell + 2 * offset;
					if (map[rock] == Terrain.EMPTY && Random.Int(4) == 0) map[rock] = Terrain.MINE_BOULDER;
				}
			}
		}
		if (nest == -1 || placed < cores.length || !placeGold()) return false;

		MiningLevel.BorderTopDarken top = new MiningLevel.BorderTopDarken();
		top.setRect(0, 0, width(), 1);
		customTiles.add(top);
		MiningLevel.BorderWallsDarken walls = new MiningLevel.BorderWallsDarken();
		walls.setRect(0, 0, width(), height());
		customWalls.add(walls);
		return true;
	}

	private int landing(Cavern room, int terrain) {
		int cell = pointToCell(room.center());
		for (int offset : PathFinder.NEIGHBOURS9) map[cell + offset] = Terrain.EMPTY;
		map[cell] = terrain;
		transitions.add(new LevelTransition(this, cell, room.stairs));
		return cell;
	}

	// 先安置岩巢和补给，再从露出的岩壁里选矿脉，避免覆盖矿石或反复抽取同一堵墙。
	private boolean placeGold() {
		ArrayList<Integer> walls = new ArrayList<>();
		for (int cell = 0; cell < length(); cell++) {
			if (map[cell] != Terrain.WALL || !insideMap(cell)) continue;
			for (int offset : PathFinder.NEIGHBOURS4) {
				if ((Terrain.flags[map[cell + offset]] & Terrain.PASSABLE) != 0) {
					walls.add(cell);
					break;
				}
			}
		}
		int amount = Random.NormalIntRange(21, 23);
		if (walls.size() < amount) return false;
		Random.shuffle(walls);
		for (int i = 0; i < amount; i++) map[walls.get(i)] = Terrain.WALL_DECO;
		return true;
	}

	@Override
	protected void createMobs() {
		CaveDragon dragon = new CaveDragon();
		dragon.pos = nest;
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
			drop(new StoneOfClairvoyance().quantity(2), entrance() - width());
			drop(new PotionOfPurity(), entrance() - width() + 1);
			drop(new AquaBrew().quantity(8), entrance() + 1);
		}
		Random.pushGenerator(Random.Long());
		try {
			ArrayList<Item> remains = Bones.get();
			if (remains != null) {
				for (Item item : remains) drop(item, entrance() + width()).setHauntedIfCursed().type = Heap.Type.REMAINS;
			}
		} finally {
			Random.popGenerator();
		}
	}

	@Override
	public int randomRespawnCell(Char ch) {
		int start = entrance();
		ArrayList<Integer> options = new ArrayList<>();
		for (int offset : PathFinder.NEIGHBOURS8) {
			int c = start + offset;
			if (passable[c] && findMob(c) == null && Actor.findChar(c) == null
					&& (!(ch instanceof Hero) || traps.get(c) == null)
					&& (!Char.hasProp(ch, Char.Property.LARGE) || openSpace[c])) options.add(c);
		}
		if (!options.isEmpty()) return Random.element(options);
		if (!(ch instanceof Hero)) return -1;

		// 羊群可能占满入口八邻格。未封门时复活沿用原地图，改找最近的安全空位。
		int best = -1;
		int nearest = Integer.MAX_VALUE;
		for (int i = 0; i < length(); i++) {
			int c = (start + i) % length();
			if (!passable[c] || pit[c] || traps.get(c) != null || distance(c, start) >= nearest) continue;
			if (Char.hasProp(ch, Char.Property.LARGE) && !openSpace[c]) continue;
			Char occupant = Actor.findChar(c);
			if (findMob(c) != null || (occupant != null && occupant != ch)) continue;
			best = c;
			nearest = distance(c, start);
			if (nearest == 0) break;
		}
		return best;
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

	// 龙窟的岩石可凿穿。门、边框和其他楼层的承重墙不在此列。
	public boolean rock(int cell) {
		return insideMap(cell) && (map[cell] == Terrain.MINE_BOULDER
				|| map[cell] == Terrain.WALL || map[cell] == Terrain.WALL_DECO);
	}

	public void excavate(int center, int radius) {
		boolean changed = false;
		for (int y = -radius; y <= radius; y++) for (int x = -radius; x <= radius; x++) {
			int cell = center + y * width() + x;
			if (distance(center, cell) <= radius && breakRock(cell)) changed = true;
		}
		if (changed) Dungeon.observe();
	}

	private boolean breakRock(int cell) {
		if (!rock(cell)) return false;
		boolean gold = map[cell] == Terrain.WALL_DECO;
		set(cell, Terrain.EMPTY_DECO);
		for (int offset : PathFinder.NEIGHBOURS9) discoverable[cell + offset] = true;
		GameScene.updateMap(cell);
		if (gold) drop(new DarkGold(), cell).sprite.drop();
		return true;
	}

	public boolean nearStairs(int cell) {
		return distance(cell, entrance()) <= 1 || distance(cell, exit()) <= 1;
	}

	public void rockfall(int[] cells) {
		for (int cell : cells) {
			if (!insideMap(cell) || nearStairs(cell)) continue;
			if (breakRock(cell)) continue;
			if (Actor.findChar(cell) != null || heaps.get(cell) != null || plants.get(cell) != null
					|| traps.get(cell) != null || !passable[cell] || water[cell]) continue;
			if (map[cell] != Terrain.EMPTY && map[cell] != Terrain.EMPTY_DECO
					&& map[cell] != Terrain.GRASS && map[cell] != Terrain.EMBERS) continue;
			// 避免新岩石把角色原本仅有的出口堵死。
			boolean trapped = false;
			for (int offset : PathFinder.NEIGHBOURS8) {
				int neighbor = cell + offset;
				if (Actor.findChar(neighbor) == null) continue;
				boolean exit = false;
				for (int side : PathFinder.NEIGHBOURS8) {
					int next = neighbor + side;
					if (next != cell && passable[next] && Actor.findChar(next) == null) {
						exit = true;
						break;
					}
				}
				if (!exit) {
					trapped = true;
					break;
				}
			}
			if (trapped) continue;
			set(cell, Terrain.MINE_BOULDER);
			GameScene.updateMap(cell);
		}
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
