package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Bones;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.DragonBreath;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DragonOrb;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfClairvoyance;
import com.shatteredpixel.shatteredpixeldungeon.levels.builders.FigureEightBuilder;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.MiningLevelPainter;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.CaveRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom.SizeCategory;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.NoosaScript;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.particles.Emitter;
import java.util.BitSet;
import com.watabou.noosa.Image;
import com.watabou.noosa.Tilemap;
import com.watabou.noosa.Visual;
import com.watabou.utils.Bundle;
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
	private FireWaterTiles fireWaterTiles;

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
			int dist = distance(cell, up);
			if (dist <= 8) continue;
			if (nest < 0 && room.minWidth() >= SizeCategory.LARGE.minDim && dist > 10) {
				nest = cell;
				for (int y = -2; y <= 2; y++) for (int x = -2; x <= 2; x++) {
					map[cell + y * width() + x] = Terrain.MINE_BOULDER;
				}
				map[cell] = Terrain.EMPTY;
			} else {
				// 龙核视野八格，入口补给与点火范围各占一圈。近房先向里挪，留不下九格再换房。
				if (dist <= 10) {
					int dx = cell % width() - up % width();
					int dy = cell / width() - up / width();
					int step = Math.abs(dx) == dist ? Integer.signum(dx) : Integer.signum(dy) * width();
					cell += (11 - dist) * step;
					if (!room.inside(cellToPoint(cell + step))) continue;
				}
				for (int offset : PathFinder.NEIGHBOURS9) map[cell + offset] = Terrain.EMPTY;
				if (placed < cores.length) cores[placed++] = cell;
				for (int offset : PathFinder.NEIGHBOURS8) {
					int rock = cell + 2 * offset;
					if (map[rock] == Terrain.EMPTY && room.inside(cellToPoint(rock)) && Random.Int(4) == 0) {
						map[rock] = Terrain.MINE_BOULDER;
					}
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
		prepareFireWaterTiles();
		return true;
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		prepareFireWaterTiles();
	}

	private void prepareFireWaterTiles() {
		for (CustomTilemap tiles : customTiles) {
			if (tiles instanceof FireWaterTiles) {
				fireWaterTiles = (FireWaterTiles)tiles;
				return;
			}
		}
		// 旧版龙窟没有单独的液面图层。
		fireWaterTiles = new FireWaterTiles();
		fireWaterTiles.setRect(0, 0, width(), height());
		customTiles.add(fireWaterTiles);
	}

	public void refreshFireWater(int cell) {
		fireWaterTiles.refresh(cell);
		GameScene.updateMap(cell);
	}

	// 复用洞窟水面的四格纹理。在正常地面和角色之间绘制，不遮住道具和预警。
	public static class FireWaterTiles extends CustomTilemap {
		private int[] tiles;

		{
			texture = Assets.Environment.WATER_C;
		}

		private static void tintWater(Visual visual) {
			visual.hardlight(4.5f, 0.78f, 0.35f);
			visual.ra = 0.12f;
		}

		private int frame(int cell) {
			if (Blob.volumeAt(cell, DragonBreath.FireWater.class) <= 0) return -1;
			return (cell % tileW & 1) + (cell / tileW & 1) * 2;
		}

		@Override
		public Tilemap create() {
			if (vis != null && vis.alive) vis.killAndErase();
			TextureFilm film = new TextureFilm(texture, SIZE, SIZE);
			// 洞窟水面以 2×2 格重复，沿用普通水面的滚动方向和速度。
			for (int dy = 1; dy < 2 * SIZE; dy++) for (int i = 0; i < 4; i++) {
				int x = (i % 2) * SIZE, y = (i / 2) * SIZE - dy;
				film.add(4 * dy + i, x, y, x + SIZE, y + SIZE);
			}
			Tilemap surface = vis = new Tilemap(texture, film) {
				final DragonBreath.Forecast forecast = new DragonBreath.Forecast();
				final BitSet moving = new BitSet(), changed = new BitSet();
				float offset;

				@Override
				protected NoosaScript script() { return NoosaScript.get(); }

				@Override
				public void update() {
					super.update();
					if (!visible || Emitter.freezeEmitters || Dungeon.level == null) return;
					int last = (int) offset;
					offset = (offset + 5 * Game.elapsed) % (2 * SIZE);
					if (last == (int) offset) return;
					DragonBreath gas = (DragonBreath) Dungeon.level.blobs.get(DragonBreath.class);
					if (gas != null && gas.isEvolving()) return;
					changed.clear();
					changed.or(moving);
					forecast.edges(gas, moving);
					changed.or(moving);
					for (int cell = changed.nextSetBit(0); cell >= 0; cell = changed.nextSetBit(cell + 1)) {
						int base = FireWaterTiles.this.frame(cell);
						int next = base < 0 || !moving.get(cell) ? base : base + 4 * (int) offset;
						if (tiles[cell] != next) {
							tiles[cell] = next;
							updateMapCell(cell);
						}
					}
				}
			};
			surface.x = tileX * SIZE;
			surface.y = tileY * SIZE;
			tiles = new int[tileW * tileH];
			for (int i = 0; i < tiles.length; i++) tiles[i] = frame(i);
			surface.map(tiles, tileW);
			tintWater(surface);
			Blob pools = Dungeon.level.blobs.get(DragonBreath.FireWater.class);
			surface.visible = pools != null && pools.volume > 0;
			return surface;
		}

		private void refresh(int cell) {
			if (vis == null || tiles == null) return;
			tiles[cell] = frame(cell);
			vis.updateMapCell(cell);
			vis.visible = Dungeon.level.blobs.get(DragonBreath.FireWater.class).volume > 0;
		}

		@Override
		public Image image(int x, int y) {
			Image image = super.image(x, y);
			if (image != null) tintWater(image);
			return image;
		}

		@Override
		public String name(int x, int y) {
			return Messages.get(DragonBossLevel.class, "fire_water");
		}

		@Override
		public String desc(int x, int y) {
			return Messages.get(DragonBossLevel.class, "fire_water_desc");
		}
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

	// 本次开凿是否在视野内破坏了至少一格岩壁。一次移动只播放一次破岩声。
	public boolean excavate(int center, int radius) {
		boolean changed = false, visible = false;
		for (int y = -radius; y <= radius; y++) for (int x = -radius; x <= radius; x++) {
			int cell = center + y * width() + x;
			if (distance(center, cell) <= radius && breakRock(cell)) {
				changed = true;
				visible |= heroFOV[cell];
			}
		}
		if (changed) Dungeon.observe();
		return visible;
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
			// 原有巨石被砸碎，普通岩壁先凿开，再按空地规则检查落点。
			boolean boulder = map[cell] == Terrain.MINE_BOULDER;
			if (breakRock(cell) && boulder) continue;
			if (Actor.findChar(cell) != null || heaps.get(cell) != null || plants.get(cell) != null
					|| traps.get(cell) != null || !passable[cell]) continue;
			boolean fireWater = map[cell] == Terrain.CUSTOM_DECO_EMPTY
					&& Blob.volumeAt(cell, DragonBreath.FireWater.class) > 0;
			if (!fireWater && map[cell] != Terrain.EMPTY && map[cell] != Terrain.EMPTY_DECO
					&& map[cell] != Terrain.GRASS && map[cell] != Terrain.EMBERS && map[cell] != Terrain.WATER) continue;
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
			// 确认能落石后再清除液面和这口龙息，避免凿开岩石时旧火云重新漫入。
			if (fireWater) blobs.get(DragonBreath.FireWater.class).clear(cell);
			Blob breath = blobs.get(DragonBreath.class);
			if (breath != null && (fireWater || map[cell] == Terrain.WATER)) breath.clear(cell);
			set(cell, Terrain.MINE_BOULDER);
			GameScene.updateMap(cell);
		}
		Dungeon.observe();
	}

	@Override
	public boolean setCellToWater(boolean includeTraps, int cell) {
		// 先移除液面，否则通用铺水逻辑会把它当成受保护的自定义地块。
		Blob pools = blobs.get(DragonBreath.FireWater.class);
		boolean covered = pools != null && pools.volume > 0 && pools.cur[cell] > 0;
		if (covered) pools.clear(cell);
		boolean changed = super.setCellToWater(includeTraps, cell);
		if (water[cell] && blobs.containsKey(DragonBreath.class)) blobs.get(DragonBreath.class).clear(cell);
		return changed || (covered && water[cell]);
	}

	@Override
	public void occupyCell(Char ch) {
		super.occupyCell(ch);
		if (ch instanceof CaveDragon) ((CaveDragon) ch).onStep();
		if (!ch.flying && Blob.volumeAt(ch.pos, DragonBreath.FireWater.class) > 0) {
			((DragonBreath.FireWater) blobs.get(DragonBreath.FireWater.class)).touch(ch);
		} else if (Blob.volumeAt(ch.pos, DragonBreath.class) > 0) {
			DragonBreath.ignite(ch, 5);
		}
	}

	@Override
	public Group addWallVisuals() {
		super.addWallVisuals();
		CavesLevel.addCavesVisuals(this, wallVisuals, true);
		return wallVisuals;
	}

	@Override
	public String tileName(int tile) {
		return tile == Terrain.MINE_BOULDER ? Messages.get(MiningLevel.class, "boulder_name") : super.tileName(tile);
	}

	@Override
	public String tileDesc(int tile) {
		if (tile == Terrain.MINE_BOULDER) return Messages.get(MiningLevel.class, "boulder_desc");
		if (tile == Terrain.WALL) return Messages.get(MiningLevel.class, "wall_desc");
		if (tile == Terrain.WALL_DECO) {
			return Messages.get(CavesLevel.class, "wall_deco_desc") + "\n\n"
					+ Messages.get(MiningLevel.class, "gold_extra_desc");
		}
		if (tile == Terrain.LOCKED_EXIT) return Messages.get(this, "exit_desc");
		return super.tileDesc(tile);
	}
}
