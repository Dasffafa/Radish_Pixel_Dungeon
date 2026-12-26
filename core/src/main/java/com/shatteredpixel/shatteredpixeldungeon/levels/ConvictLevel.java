/*
 * Radish Pixel Dungeon
 * 传奇重犯副本楼层（开阔竞技场，类似天狗二阶段）
 */

package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic;
import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LegendaryFelon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Grudge;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Arrays;

/**
 * 传奇重犯副本：单层竞技场，从主线监狱第 3 层进入。
 * 地形按用户给定的墙线片段生成：上方大竞技场，下方窄走廊（入口在走廊底部正中），
 * 中间那扇上锁的门在击败传奇重犯后打开。
 */
public class ConvictLevel extends Level {

	//用户给定片段：13 宽 × 18 高，left/top 取 0
	private static final int WIDTH = 13, HEIGHT = 18;

	//入口在走廊底部正中
	private static final int ENTRANCE_X = 6, ENTRANCE_Y = 16;
	//上锁的门
	private static final int DOOR_X = 6, DOOR_Y = 12;
	//传奇重犯的出生点：竞技场正中
	private static final int FELON_X = 6, FELON_Y = 6;

	private static final String FELON_SPAWNED = "felon_spawned";
	private boolean felonSpawned = false;

	{
		color1 = 0x6a723d;
		color2 = 0x88924c;
	}

	private static final String ARENA_TILES = "convict_arena_tiles";

	@Override
	public String tilesTex() {
		if (!TextureCache.contains(ARENA_TILES)) {
			// 只在牢房的图集中用血牢旧砖替换壁龛，保留原地形的拼接和破墙判定。
			Pixmap prison = TextureCache.get(Assets.Environment.TILES_PRISON).bitmap;
			Pixmap caves = TextureCache.get(Assets.Environment.TILES_CAVES).bitmap;
			Pixmap arena = new Pixmap(prison.getWidth(), prison.getHeight(), Pixmap.Format.RGBA8888);
			arena.setBlending(Pixmap.Blending.None);
			arena.drawPixmap(prison, 0, 0);
			Pixmap old = TextureCache.get(Assets.Environment.TILES_BLOOD_PRISON).bitmap;
			copyTiles(arena, DungeonTileSheet.FLOOR_DECO, caves, DungeonTileSheet.FLOOR_DECO, 1);
			copyTiles(arena, DungeonTileSheet.FLOOR_DECO_ALT, caves, DungeonTileSheet.FLOOR_DECO_ALT, 1);
			copyTiles(arena, DungeonTileSheet.FLAT_WALL_DECO, old, DungeonTileSheet.FLAT_WALL, 1);
			copyTiles(arena, DungeonTileSheet.FLAT_WALL_DECO_ALT, old, DungeonTileSheet.FLAT_WALL_ALT, 1);
			copyTiles(arena, DungeonTileSheet.RAISED_WALL_DECO, old, DungeonTileSheet.RAISED_WALL, 4);
			copyTiles(arena, DungeonTileSheet.RAISED_WALL_DECO_ALT, old, DungeonTileSheet.RAISED_WALL_ALT, 4);
			copyTiles(arena, DungeonTileSheet.WALL_INTERNAL_DECO, old, DungeonTileSheet.WALLS_INTERNAL, 16);
			copyTiles(arena, DungeonTileSheet.WALL_OVERHANG_DECO, old, DungeonTileSheet.WALL_OVERHANG, 4);
			TextureCache.put(ARENA_TILES, new SmartTexture(arena));
		}
		return ARENA_TILES;
	}

	private static void copyTiles(Pixmap arena, int dest, Pixmap source, int src, int count) {
		int size = DungeonTilemap.SIZE;
		int cols = arena.getWidth() / size;
		arena.drawPixmap(source, dest % cols * size, dest / cols * size,
				src % cols * size, src / cols * size, count * size, size);
	}

	@Override
	public String tileDesc(int tile) {
		return tile == Terrain.WALL_DECO ? Messages.get(this, "cracked_wall") : super.tileDesc(tile);
	}

	public static boolean breakableWall(int cell) {
		if (!(Dungeon.level instanceof ConvictLevel)) return false;
		ConvictLevel level = (ConvictLevel) Dungeon.level;
		return level.insideMap(cell) && level.inArena(cell)
				&& (level.map[cell] == Terrain.WALL || level.map[cell] == Terrain.WALL_DECO);
	}

	private int lastRumble = -1;

	public static void playRumble() {
		// 同一圈地裂波可能震坏多面墙，按世界回合合并碎石声。
		if (Dungeon.level instanceof ConvictLevel) {
			ConvictLevel level = (ConvictLevel) Dungeon.level;
			int turn = (int) (Statistics.duration + Actor.now());
			if (level.lastRumble == turn) return;
			level.lastRumble = turn;
		}
		Sample.INSTANCE.play(Assets.Sounds.ROCKS);
	}

	public static boolean shakeWall(int cell) {
		if (!breakableWall(cell)) return false;
		if (Dungeon.level.map[cell] == Terrain.WALL_DECO) return blastWall(cell);
		set(cell, Terrain.WALL_DECO);
		playRumble();
		GameScene.updateMap(cell);
		return false;
	}

	public static boolean blastWall(int cell) {
		if (!breakableWall(cell)) return false;
		set(cell, Terrain.EMPTY_DECO);
		playRumble();
		Dungeon.level.cleanWalls();
		GameScene.updateMap(cell);
		return true;
	}

	@Override
	public void destroy(int cell) {
		// 门在开战前可以推开，提前炸掉它会让重犯无法封门。
		if (cell != pointToCell(DOOR_X, DOOR_Y)) super.destroy(cell);
	}

	@Override
	public String waterTex() {
		return Assets.Environment.WATER_PRISON;
	}

	@Override
	protected boolean build() {

		setSize( WIDTH, HEIGHT );
		Arrays.fill( map, Terrain.WALL );

		//先铺内部空地（外圈留一圈墙）
		Painter.fill( this, 1, 1, WIDTH - 2, HEIGHT - 2, Terrain.EMPTY );

		//墙（照抄用户给的片段，left=0 / top=0）
		Painter.fill( this, 3, 1, 7, 1, Terrain.WALL );
		Painter.fill( this, 2, 2, 2, 1, Terrain.WALL );
		Painter.fill( this, 9, 2, 2, 1, Terrain.WALL );
		Painter.fill( this, 1, 3, 2, 1, Terrain.WALL );
		Painter.fill( this, 10, 3, 2, 1, Terrain.WALL );
		Painter.fill( this, 1, 4, 1, 6, Terrain.WALL );
		Painter.fill( this, 11, 4, 1, 6, Terrain.WALL );
		Painter.fill( this, 2, 9, 1, 2, Terrain.WALL );
		Painter.fill( this, 10, 9, 1, 2, Terrain.WALL );
		Painter.fill( this, 3, 10, 1, 7, Terrain.WALL );
		Painter.fill( this, 9, 10, 1, 7, Terrain.WALL );
		Painter.fill( this, 4, 11, 5, 1, Terrain.WALL );
		Painter.fill( this, 1, 12, 2, 1, Terrain.WALL );
		Painter.fill( this, 4, 12, 2, 1, Terrain.WALL );
		Painter.fill( this, 7, 12, 2, 1, Terrain.WALL );
		Painter.fill( this, 10, 12, 2, 1, Terrain.WALL );
		Painter.fill( this, 4, 13, 1, 2, Terrain.WALL );
		Painter.fill( this, 8, 13, 1, 2, Terrain.WALL );

		//门正上方（片段里的 top+11 那堵墙）开一格通道：
		//按片段原样画的话门后面是实心墙，玩家永远进不去竞技场，这里只补这一格。
		Level.set( pointToCell( DOOR_X, DOOR_Y - 1 ), Terrain.EMPTY, this );

		//门：一开始是能推开的普通门（否则玩家进不去），
		//Boss 发现玩家后会上锁（见 sealBossDoor），击败后重新打开。
		Level.set( pointToCell( DOOR_X, DOOR_Y ), Terrain.DOOR, this );

		//入口
		int entrance = pointToCell( ENTRANCE_X, ENTRANCE_Y );
		Level.set( entrance, Terrain.ENTRANCE, this );
		transitions.add( LevelTransition.branchUp( this, entrance,
				"convict:main-" + Dungeon.layout.at(8), Branches.MAIN, Dungeon.layout.at(8) ) );
		BranchStairsVisual.rebuild(this);

		return true;
	}

	/**
	 * 传奇重犯醒着的每个回合都会来调一次。门只在英雄和他都在门里面时锁着（玩家被困住，直到击败他）：
	 * 只要有一方在门外，锁着的门就会让两边再也碰不到面，而这一层在打败他之前是出不去的，
	 * 所以那种时候不锁，已经锁上的也要重新打开。
	 */
	public void sealBossDoor() {
		if (!inArena( Dungeon.hero.pos ) || felonOutsideArena()) {
			openBossDoor();
			return;
		}
		int door = pointToCell( DOOR_X, DOOR_Y );
		//门上站着角色或压着物品时地形是 OPEN_DOOR，要等门合上才锁，不会把谁封在门里
		if (map[door] == Terrain.DOOR) {
			//还有同伴落在门外时，和原版矮人王层锁门时一样把同伴带到英雄身边，免得整场战斗被关在外面。
			//同伴都已经进来了就不动他们
			if (allyOutsideArena()) {
				Mob.holdAllies( this, door );
				Mob.restoreAllies( this, Dungeon.hero.pos, door );
			}
			Level.set( door, Terrain.LOCKED_DOOR, this );
			//Level.set 只改数据不改贴图，必须通知场景重画这一格，否则看着还是普通门
			GameScene.updateMap( door );
		}
	}

	private boolean felonOutsideArena() {
		for (Mob m : mobs) {
			if (m instanceof LegendaryFelon && !inArena( m.pos )) {
				return true;
			}
		}
		return false;
	}

	private boolean allyOutsideArena() {
		for (Mob m : mobs) {
			if (m.alignment == Char.Alignment.ALLY && !inArena( m.pos )) {
				return true;
			}
		}
		return false;
	}

	/** 把上锁的门重新打开：击败传奇重犯时，以及有一方到了门外时 */
	public void openBossDoor() {
		int door = pointToCell( DOOR_X, DOOR_Y );
		if (map[door] == Terrain.LOCKED_DOOR) {
			Level.set( door, Terrain.DOOR, this );
			GameScene.updateMap( door );
		}
	}

	private int pointToCell( int x, int y ) {
		return x + y * width();
	}

	@Override
	public Mob createMob() {
		return null;
	}

	@Override
	protected void createMobs() {
		int[] corners = {pointToCell(1, 1), pointToCell(WIDTH - 2, 1),
				pointToCell(1, DOOR_Y - 1), pointToCell(WIDTH - 2, DOOR_Y - 1)};
		int guard = Random.Int(corners.length);
		// 每份权重只抽一次，骷髅占两份，其余怪物最多各一只。
		ArrayList<Class<? extends Mob>> pool = new ArrayList<>(Arrays.asList(
				Thief.class, Skeleton.class, Skeleton.class, DM100.class, Grudge.class));
		for (int i = 0; i < corners.length; i++) {
			Mob mob = i == guard ? new Guard() : Reflection.newInstance(pool.remove(Random.Int(pool.size())));
			mob.pos = corners[i];
			mobs.add(mob);
		}
	}

	@Override
	public void occupyCell( Char ch ) {
		super.occupyCell( ch );
		if (ch == Dungeon.hero && !felonSpawned && inArena( ch.pos )) {
			spawnFelon();
		}
	}

	/** 门上方算竞技场里面，门格本身不算。 */
	private boolean inArena( int cell ) {
		return cell / width() < DOOR_Y;
	}

	private void spawnFelon() {
		for (Mob m : mobs) {
			//更早的存档里他在建关时就放好了，不再多生成一个
			if (m instanceof LegendaryFelon) {
				felonSpawned = true;
				return;
			}
		}

		int cell = felonSpawnCell();
		if (cell == -1) {
			//竞技场里一个能站的格子都没有：这次先不生成，英雄下一次挪动时再试
			return;
		}

		//出生格上的绵羊直接顶掉，和原版矮人王召唤随从时一样，不能因为一只羊就不出来
		Char sheep = Actor.findChar( cell );
		if (sheep != null) {
			sheep.die( null );
		}

		felonSpawned = true;
		LegendaryFelon felon = new LegendaryFelon();
		felon.pos = cell;
		felon.resetLeapCooldown();
		felon.aggro( Dungeon.hero );
		GameScene.add( felon );
		seal();
		sealBossDoor();
	}

	/**
	 * 传奇重犯该站的格子：离出生点最近、上面没有别的角色的那一格（绵羊不算，会被顶掉）。
	 * 出生点上只有一只羊时还是出生点；被别的角色占着时（比如英雄直接传送到了正中间）让到旁边。
	 * 只在竞技场里、从出生点走得到的格子里找，找不到返回 -1。
	 */
	private int felonSpawnCell() {
		PathFinder.buildDistanceMap( pointToCell( FELON_X, FELON_Y ), passable );
		int best = -1;
		for (int cell = 0; cell < length(); cell++) {
			if (!inArena( cell ) || PathFinder.distance[cell] == Integer.MAX_VALUE) {
				continue;
			}
			Char ch = Actor.findChar( cell );
			if (ch != null && !(ch instanceof Sheep)) {
				continue;
			}
			if (best == -1 || spawnCost( cell ) < spawnCost( best )) {
				best = cell;
			}
		}
		return best;
	}

	//离出生点越近越好；一样近时，空格优先于要顶掉一只绵羊的格子
	private int spawnCost( int cell ) {
		return 2 * PathFinder.distance[cell] + (Actor.findChar( cell ) == null ? 0 : 1);
	}

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( FELON_SPAWNED, felonSpawned );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		BranchStairsVisual.rebuild(this);
		//没有这个键的存档来自建关时就把他放好的版本：不管他现在是死是活，都算已经生成过。
		//缺省成 false 的话，在早就打败他的存档里再走进竞技场，他会重新出现一次
		felonSpawned = !bundle.contains( FELON_SPAWNED ) || bundle.getBoolean( FELON_SPAWNED );
	}

	//和原版的 Boss 层一样只给入口旁边的空位。基类会在全图随便挑一个能走的格子，
	//而这张图的围墙外面有几块封死的空腔：未祝福的十字架复活时，英雄或遗失的背包会被放进去，再也出不来
	@Override
	public int randomRespawnCell( Char ch ) {
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int i : PathFinder.NEIGHBOURS8) {
			int cell = entrance() + i;
			if (passable[cell]
					&& Actor.findChar( cell ) == null
					&& (!Char.hasProp( ch, Char.Property.LARGE ) || openSpace[cell])) {
				candidates.add( cell );
			}
		}

		if (candidates.isEmpty()) {
			return -1;
		} else {
			return Random.element( candidates );
		}
	}

	@Override
	public Actor addRespawner() {
		return null;
	}

	@Override
	protected void createItems() {
		// 无
	}

	@Override
	public void seal() {
		if (locked) return;
		super.seal();
		refreshMusic();
	}

	@Override
	public void unseal() {
		super.unseal();
		refreshMusic();
	}

	private void refreshMusic() {
		Game.runOnRenderThread(() -> {
			if (Dungeon.level == this) DungeonMusic.refresh();
		});
	}

	@Override
	public void playLevelMusic() {
		if (locked) Music.INSTANCE.play(Assets.Music.PRISON_TENSE, true);
		else Music.INSTANCE.end();
	}
}
