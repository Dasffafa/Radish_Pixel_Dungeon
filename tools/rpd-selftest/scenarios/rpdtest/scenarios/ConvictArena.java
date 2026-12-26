package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic;
import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic.Theme;
import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Camera;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LegendaryFelon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deviloon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Grudge;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.ArcaneBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.RegrowthBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.ShrapnelBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.DaughterWine;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDragonsBreath;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfShockBomb;
import com.shatteredpixel.shatteredpixeldungeon.levels.ConvictLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

import java.util.HashSet;

import com.watabou.noosa.audio.Music;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ConvictArena implements Scenario {

	@Override
	public String describe() {
		return "重犯牢房四角守卫、首次大跳冷却、震裂与炸墙、存读档和外墙保护";
	}

	private static int at(int x, int y) {
		return x + Dungeon.level.width() * y;
	}

	private static boolean floor(int cell) {
		Level level = Dungeon.level;
		return level.map[cell] == Terrain.EMPTY_DECO && level.passable[cell] && !level.solid[cell]
				&& !level.losBlocking[cell] && level.discoverable[cell];
	}

	private static boolean matches(int tile, String texture, int source) {
		Pixmap arena = TextureCache.get(Dungeon.level.tilesTex()).bitmap;
		Pixmap other = TextureCache.get(texture).bitmap;
		int side = DungeonTilemap.SIZE;
		int columns = other.getWidth() / side;
		for (int y = 0; y < side; y++) {
			for (int x = 0; x < side; x++) {
				if (arena.getPixel(tile % columns * side + x, tile / columns * side + y)
						!= other.getPixel(source % columns * side + x, source / columns * side + y)) return false;
			}
		}
		return true;
	}

	private static void checkWalls(H h) {
		String old = Assets.Environment.TILES_BLOOD_PRISON;
		h.check(matches(DungeonTileSheet.FLAT_WALL_DECO, old, DungeonTileSheet.FLAT_WALL)
				&& matches(DungeonTileSheet.FLAT_WALL_DECO_ALT, old, DungeonTileSheet.FLAT_WALL_ALT),
				"震裂后的两种平面检查图都用旧砖墙");
		for (int side = 0; side < 4; side++) {
			h.check(matches(DungeonTileSheet.RAISED_WALL_DECO + side, old, DungeonTileSheet.RAISED_WALL + side)
					&& matches(DungeonTileSheet.RAISED_WALL_DECO_ALT + side, old, DungeonTileSheet.RAISED_WALL_ALT + side),
					"旧墙正面不带壁龛，拼接方向 " + side);
		}
		int wall = Terrain.WALL;
		int damaged = Terrain.WALL_DECO;
		int floor = Terrain.EMPTY;
		int edge = DungeonTileSheet.stitchInternalWallTile(damaged, floor, floor, wall, wall, wall);
		int top = DungeonTileSheet.stitchWallOverhangTile(floor, wall, damaged, floor);
		h.check(matches(edge, old, DungeonTileSheet.WALLS_INTERNAL + 3)
				&& matches(top, old, DungeonTileSheet.WALL_OVERHANG + 2), "侧墙及上沿同步变旧");
		h.check(matches(DungeonTileSheet.RAISED_WALL, Assets.Environment.TILES_PRISON, DungeonTileSheet.RAISED_WALL)
				&& matches(DungeonTileSheet.FLOOR_DECO, Assets.Environment.TILES_CAVES, DungeonTileSheet.FLOOR_DECO),
				"完好的墙与炸开后的碎石不变");
	}

	private static LegendaryFelon boss() {
		for (Mob mob : Dungeon.level.mobs) if (mob instanceof LegendaryFelon) return (LegendaryFelon) mob;
		return null;
	}

	private static boolean corners() {
		HashSet<Integer> cells = new HashSet<>();
		int guards = 0, thieves = 0, skeletons = 0, robots = 0, grudges = 0;
		for (Mob mob : Dungeon.level.mobs) {
			if (mob instanceof Guard) guards++;
			else if (mob instanceof Thief) thieves++;
			else if (mob instanceof Skeleton) skeletons++;
			else if (mob instanceof DM100) robots++;
			else if (mob instanceof Grudge) grudges++;
			else if (mob instanceof LegendaryFelon) continue;
			else return false;
			cells.add(mob.pos);
		}
		return guards == 1 && thieves <= 1 && skeletons <= 2 && robots <= 1 && grudges <= 1
				&& thieves + skeletons + robots + grudges == 3 && cells.contains(at(1, 1)) && cells.contains(at(11, 1))
				&& cells.contains(at(1, 11)) && cells.contains(at(11, 11));
	}

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "RPDTEST");
		h.setHeroHP(500, 500);
		h.world("重犯牢房的原配乐", () -> {
			Theme.PRISON.choose(DungeonMusic.CLASSIC);
			Theme.FELON.choose(DungeonMusic.CLASSIC);
		});
		h.gotoLevel(9, null);
		h.closeWindows();
		h.world("主线监狱不允许破墙", () -> {
			Level level = Dungeon.level;
			for (int cell = 0; cell < level.length(); cell++) {
				if (!level.insideMap(cell) || level.map[cell] != Terrain.WALL) continue;
				ConvictLevel.shakeWall(cell);
				ConvictLevel.blastWall(cell);
				h.check(level.map[cell] == Terrain.WALL && level.solid[cell], "普通楼层的墙保持原样");
				return;
			}
			h.require(false, "主线楼层有可供测试的墙");
		});
		int stair = h.get(() -> {
			for (LevelTransition t : Dungeon.level.transitions) {
				if (Branches.CONVICT.equals(t.destBranch) && "convict:main-9".equals(t.linkId)) return t.cell();
			}
			return -1;
		});
		h.require(stair >= 0, "找到九层入口");
		h.placeHero(stair);
		h.tap(stair);
		h.waitReady();
		h.closeWindows();
		h.require(h.get(() -> Dungeon.level instanceof ConvictLevel), "实走重犯牢房");
		h.check(h.get(() -> Reflect.get(Music.INSTANCE, "lastPlayed") == null), "重犯战前静音");
		h.world("牢房专用墙面", () -> checkWalls(h));
		h.check(h.get(() -> boss() == null && corners()), "未入场时只有四角小怪，种类和数量符合上限");
		h.world("在门外引爆炸弹", () -> {
			new Bomb().explode(at(6, 13));
			h.check(Dungeon.level.map[at(6, 12)] == Terrain.DOOR && Dungeon.level.map[at(5, 12)] == Terrain.WALL,
					"门外爆炸不能毁掉之后要上锁的门");
		});
		h.placeHero(h.get(() -> at(6, 11)));
		h.world("入场", () -> Dungeon.level.occupyCell(Dungeon.hero));
		h.require(h.get(() -> boss() != null), "进门刷出重犯");
		h.frames(3);
		h.check(h.get(() -> Assets.Music.PRISON_TENSE.equals(Reflect.get(Music.INSTANCE, "lastPlayed"))), "重犯战斗曲");
		int cd = h.get(() -> Reflect.get(boss(), "skillCd"));
		h.check(cd >= 9 && cd <= 11, "首次大跳进入完整冷却，实际 " + cd);
		h.world("大跳第一圈", () -> {
			Level.set(at(3, 5), Terrain.HIGH_GRASS);
			Level.set(at(3, 6), Terrain.FURROWED_GRASS);
			Reflect.set(boss(), "markedCell", at(2, 5));
			Reflect.call(boss(), "doQuake", new Class<?>[]{int.class}, 1);
			h.check(Dungeon.level.map[at(3, 5)] == Terrain.GRASS && Dungeon.level.map[at(3, 6)] == Terrain.GRASS,
					"两类高草都被震平");
			h.check(Dungeon.level.map[at(1, 5)] == Terrain.WALL_DECO && Dungeon.level.solid[at(1, 5)]
					&& Dungeon.level.map[at(1, 7)] == Terrain.WALL, "仅本圈的墙被震裂，仍阻挡通行");
		});
		h.placeHero(h.get(() -> at(7, 4)));
		h.world("靠近旧墙", () -> {
			ConvictLevel.shakeWall(at(8, 1));
			ConvictLevel.shakeWall(at(9, 1));
			Dungeon.observe();
			Camera.main.snapTo(Dungeon.hero.sprite.center());
		});
		h.frames(6);
		h.screenshot("shaken-wall");
		h.placeHero(h.get(() -> at(6, 11)));
		h.saveAndReload();
		h.check(h.get(() -> corners() && (int) Reflect.get(boss(), "skillCd") == cd), "读档保留四个小怪及冷却");
		h.world("延迟震爆", () -> {
			Level level = Dungeon.level;
			h.check(level.map[at(1, 5)] == Terrain.WALL_DECO && !level.tileDesc(Terrain.WALL_DECO).isEmpty()
					&& !level.tileDesc(Terrain.WALL_DECO).equals(Messages.NO_TEXT_FOUND),
					"裂缝及说明随存档保留");
			WandOfShockBomb.ShockBombTracker tracker = new WandOfShockBomb.ShockBombTracker();
			tracker.setPos(at(2, 5), 0);
			Reflect.call(tracker, "explode", new Class<?>[0]);
			h.check(floor(at(1, 5)) && level.map[at(1, 7)] == Terrain.WALL_DECO, "震爆打通旧裂墙，新墙只裂一次");
			h.check(level.map[at(0, 5)] == Terrain.WALL && level.map[at(11, 5)] == Terrain.WALL, "外沿与跨行对侧不受波及");
			new WandOfBlastWave().onZap(new Ballistica(at(5, 3), at(5, 2), Ballistica.STOP_TARGET));
			h.check(level.map[at(5, 1)] == Terrain.WALL_DECO, "冲击波能震裂墙面");
			new Bomb().explode(at(6, 2));
			h.check(floor(at(5, 1)) && floor(at(7, 1)) && level.map[at(6, 0)] == Terrain.WALL, "炸弹同时炸开有无裂缝的墙");
			new PotionOfDragonsBreath().shatter(at(10, 5));
			h.check(floor(at(11, 5)), "爆破合剂能直接拆墙");
			Reflect.call(new Deviloon.BlastRune(), "explode", new Class<?>[]{int.class, Deviloon.class}, at(10, 8), null);
			h.check(floor(at(11, 8)), "火印能直接拆墙");
			new RegrowthBomb().explode(at(5, 10));
			h.check(level.map[at(5, 11)] == Terrain.WALL, "无伤害的再生炸弹不拆墙");
			new Bomb().explode(at(5, 11));
			h.check(floor(at(5, 11)) && level.map[at(5, 12)] == Terrain.WALL
					&& level.map[at(6, 12)] == Terrain.LOCKED_DOOR, "门前内墙可破，门锁和外墙保留");
			new ArcaneBomb().explode(at(7, 9));
			h.check(floor(at(7, 11)) && level.map[at(7, 12)] == Terrain.WALL, "奥术炸弹只炸到范围内的墙");
			new ShrapnelBomb().explode(at(6, 4));
			h.check(floor(at(8, 1)) && level.map[at(8, 0)] == Terrain.WALL, "破片炸弹按视野拆墙");
			// 前面的破片和奥术炸弹可能已拆墙，重新放置并确认起始状态。
			Level.set(at(3, 10), Terrain.WALL);
			Level.set(at(4, 11), Terrain.WALL);
			ConvictLevel.shakeWall(at(3, 10));
			h.require(level.map[at(3, 10)] == Terrain.WALL_DECO && level.map[at(4, 11)] == Terrain.WALL,
					"酒坛落点旁分别有裂墙和新墙");
			Blob.seed(at(4, 10), 2, Fire.class);
			new DaughterWine().shatter(at(4, 10));
			h.check(floor(at(3, 10)) && floor(at(4, 11)) && level.map[at(4, 12)] == Terrain.WALL,
					"酒坛炸开新墙和旧墙，门外墙不受影响");
			Level.set(at(9, 10), Terrain.WALL);
			h.require(ConvictLevel.breakableWall(at(9, 10)), "地面酒坛旁仍有可破坏的墙");
			Dungeon.level.drop(new DaughterWine(), at(9, 9));
			Fire.burn(at(9, 9));
			h.check(floor(at(9, 10)) && level.map[at(6, 12)] == Terrain.LOCKED_DOOR,
					"地面爆燃同样可以拆墙，不影响锁门");
		});
		h.saveAndReload();
		h.check(h.get(() -> floor(at(1, 5)) && floor(at(5, 11)) && Dungeon.level.map[at(6, 12)] == Terrain.LOCKED_DOOR),
				"破墙后的地面、通行标记和门锁读档正常");
		h.check(h.get(() -> Assets.Music.PRISON_TENSE.equals(Reflect.get(Music.INSTANCE, "lastPlayed"))), "读档恢复战斗曲");
		h.world("切换重犯专曲", () -> {
			Theme.FELON.choose(DungeonMusic.SECOND);
			DungeonMusic.refresh();
		});
		h.saveAndReload();
		h.check(h.get(() -> DungeonMusic.current() == Theme.FELON
				&& Theme.FELON.file(2).equals(Reflect.get(Music.INSTANCE, "lastPlayed"))), "读档保留指定的重犯曲");
		h.world("击败重犯", () -> {
			Statistics.RectorGetHP = true;
			boss().die(Dungeon.hero);
			h.check(Statistics.RectorGetHP, "胜利横幅不重置小木十字架");
		});
		h.frames(25);
		h.check(h.get(() -> !Dungeon.level.locked && Reflect.get(Music.INSTANCE, "lastPlayed") == null), "战后静音");
		h.screenshot("felon-victory");
	}
}
