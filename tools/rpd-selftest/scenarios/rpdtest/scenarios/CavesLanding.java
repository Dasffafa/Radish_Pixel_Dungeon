package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.Camera;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import com.watabou.utils.Rect;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.ArrayList;
import java.util.HashSet;

public class CavesLanding implements Scenario {
	public String describe() { return "DM-300 落点全满、仅有羊群、保留楼梯物品与开战后重载"; }

	// 限制旧实现的随机重试次数，在一次行动内报告错误，不让超时掩盖卡死。
	private static class RepeatedSearch extends RuntimeException { }

	private static class Guard extends Rect {
		int calls;
		Guard(Rect area) { super(area); }
		@Override public ArrayList<Point> getPoints() {
			if (++calls > 1024) throw new RepeatedSearch();
			return super.getPoints();
		}
	}

	private static int count(Class<? extends Mob> type) {
		int total = 0;
		for (Mob m : Dungeon.level.mobs) if (type.isInstance(m)) total++;
		return total;
	}

	private void unique(H h) {
		HashSet<Integer> positions = new HashSet<>();
		for (Char ch : Actor.chars()) h.require(positions.add(ch.pos), "角色没有重叠 " + ch.pos);
		h.check(count(DM300.class) == 1 && Dungeon.level.locked
				&& Dungeon.hero.buff(LockedFloor.class) != null, "只有一台 DM-300 且封门状态正确");
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "CAVESFULL");
		h.setHeroHP(500, 500);
		h.gotoLevel(18, CavesBossLevel.class);
		h.world("所有可用落点均被占据", () -> {
			Level level = Dungeon.level;
			Rect arena = CavesBossLevel.mainArena;
			int entrance = level.entrance();
			// 模拟楼梯封墙前，唯一宽敞落点的 2×2 空地包含楼梯。
			{
				int candidate = -1;
				for (Point point : arena.getPoints()) {
					int cell = level.pointToCell(point);
					if (level.openSpace[cell] && level.passable[cell] && level.map[cell] != Terrain.EMPTY_SP
							&& Actor.findChar(cell) == null) {
						candidate = cell;
						break;
					}
				}
				h.require(candidate > 0, "有用于检查封门的落点");
				int x = candidate % level.width(), y = candidate / level.width();
				try {
					CavesBossLevel.mainArena = new Rect(x, y, x, y);
					int chosen = Reflect.call(level, "bossLanding", new Class<?>[]{int.class}, candidate + 1);
					h.check(chosen == -1, "与入口相邻的空位封墙后不一定能放下大型首领");
				} finally {
					CavesBossLevel.mainArena = arena;
				}
			}
			Food ration = new Food();
			level.drop(ration, entrance);
			ArrayList<Rat> guards = new ArrayList<>();
			for (Point point : arena.getPoints()) {
				int cell = level.pointToCell(point);
				if (!level.openSpace[cell] || level.map[cell] == Terrain.EMPTY_SP
						|| cell == entrance || Actor.findChar(cell) != null) continue;
				Rat rat = new Rat();
				rat.pos = cell;
				rat.state = rat.PASSIVE;
				rat.alignment = Char.Alignment.NEUTRAL;
				GameScene.add(rat);
				guards.add(rat);
			}
			h.require(guards.size() > 10, "正常场地有多个合法位置");
			CavesBossLevel.mainArena = new Guard(arena);
			try {
				level.seal();
				h.check(!level.locked && Dungeon.hero.buff(LockedFloor.class) == null && count(DM300.class) == 0
						&& level.map[entrance] == Terrain.ENTRANCE && Dungeon.hero.pos == entrance
						&& level.heaps.get(entrance) != null, "普通角色占满，不锁门、不移物、不叠怪");
				int total = guards.size();
				for (Rat rat : guards) {
					Sheep sheep = new Sheep();
					sheep.lifespan = 300;
					sheep.pos = rat.pos;
					rat.destroy();
					rat.sprite.killAndErase();
					GameScene.add(sheep);
				}
				h.require(count(Sheep.class) == total, "立刻换成羊群，仍无空位");
				level.seal();
				h.check(count(Sheep.class) == total - 1 && count(DM300.class) == 1, "只清理落点上一只羊");
				h.check(level.map[entrance] == Terrain.WALL && level.heaps.get(entrance) == null
						&& Dungeon.hero.pos != entrance, "封场前安置楼梯上的角色和物品");
				boolean found = false;
				for (int i : PathFinder.NEIGHBOURS8) {
					if (level.heaps.get(entrance + i) != null && level.heaps.get(entrance + i).items.contains(ration)) found = true;
				}
				h.check(found, "楼梯上的口粮仍在");
				level.seal();
				unique(h);
			} catch (RepeatedSearch ex) {
				h.fail("首领没有落点，仍在同一回合内反复搜索");
				return;
			} finally {
				CavesBossLevel.mainArena = arena;
			}
		});
		h.world("查看场内的首领和羊群", () -> {
			Buff.affect(Dungeon.hero, MindVision.class, 10f);
			Dungeon.observe();
			for (Mob mob : Dungeon.level.mobs) if (mob instanceof DM300) Camera.main.snapTo(mob.sprite.center());
		});
		h.frames(10);
		h.screenshot("sheep");
		h.saveAndReload();
		h.world("开战后读档", () -> unique(h));
	}
}
