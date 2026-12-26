package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ImpShopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.ImpShopRoom;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static rpdtest.scenarios.RegionBossSupport.*;

public class MapRoutes implements Scenario {
	public String describe() { return "原生龙窟的巨型通路、机甲门内侧移、商店和楼梯往返"; }

	// 不挖墙、不移核。普通门能推开，锁门不能走。巨龙还需要能容下巨型单位的转角。
	private static boolean[] reachable(Level level, int from, boolean large) {
		boolean[] seen = new boolean[level.length()];
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		queue.add(from);
		seen[from] = true;
		while (!queue.isEmpty()) {
			int cell = queue.remove();
			for (int offset : PathFinder.NEIGHBOURS8) {
				int next = cell + offset;
				if (!level.insideMap(next) || seen[next] || !level.passable[next] || level.pit[next]) continue;
				if (large && (level.solid[next] || !level.openSpace[next])) continue;
				Mob mob = level.findMob(next);
				if (mob instanceof DragonCore || mob instanceof ImpShopkeeper) continue;
				seen[next] = true;
				queue.add(next);
			}
		}
		return seen;
	}

	private static boolean approach(boolean[] seen, int target) {
		for (int offset : PathFinder.NEIGHBOURS8) if (seen[target + offset]) return true;
		return false;
	}

	private static void stairs(H h, int depth) {
		Level l = Dungeon.level;
		LevelTransition up = l.requireTransition(LevelTransition.regularLinkId(Branches.MAIN, depth - 1));
		LevelTransition down = l.requireTransition(LevelTransition.regularLinkId(Branches.MAIN, depth));
		h.check(Dungeon.depth == depth && up.cell() == l.entrance() && down.cell() == l.exit()
				&& up.direction == LevelTransition.Direction.UP && down.direction == LevelTransition.Direction.DOWN
				&& up.destDepth == depth - 1 && down.destDepth == depth + 1
				&& Branches.MAIN.equals(up.destBranch) && Branches.MAIN.equals(down.destBranch),
				"第 " + depth + " 层的主线楼梯配对");
	}

	private static void checkLair(H h) {
		Level l = Dungeon.level;
		CaveDragon dragon = find(CaveDragon.class);
		int nest = dragon.pos;
		h.check(dragon.isDormant() && !l.locked && l.openSpace[nest] && !l.heroFOV[nest]
				&& l.map[l.exit()] == Terrain.LOCKED_EXIT, "入口不惊醒巨龙，出口仍封闭");
		boolean[] path = reachable(l, nest, true);
		Set<Integer> cores = new HashSet<>();
		for (Mob mob : l.mobs) if (mob instanceof DragonCore) cores.add(mob.pos);
		h.check(cores.size() == 8 && dragon.cores() == 8
				&& cores.stream().allMatch(c -> l.passable[c] && c != l.entrance() && c != nest && approach(path, c)),
				"八核互不重叠，巨龙都能接近，种子 " + Dungeon.seed);
		h.check(path[l.entrance()] && approach(path, l.exit()), "巨龙能从巢穴到达入口和出口旁，种子 " + Dungeon.seed);

		int blocked = -1;
		for (int cell = 0; cell < l.length(); cell++) {
			if (l.passable[cell] && !cores.contains(cell) && !path[cell]) {
				blocked = cell;
				break;
			}
		}
		h.check(blocked < 0, "巨龙可以走到所有非龙核地面" + (blocked < 0 ? "" : "，异常 " + h.cellStr(blocked)));

		int best = 0;
		boolean clear = true;
		for (int y = -2; y <= 2; y++) for (int x = -2; x <= 2; x++) {
			int cell = nest + x + y * l.width();
			clear &= path[cell];
			if (cell == nest || !path[cell] || best >= 3) continue;
			int shots = 0;
			for (int rock = 0; rock < l.length(); rock++) {
				if (l.map[rock] == Terrain.MINE_BOULDER
						&& new Ballistica(rock, cell, Ballistica.PROJECTILE).collisionPos == cell) shots++;
			}
			best = Math.max(best, shots);
		}
		h.check(clear, "苏醒的五格见方范围没有堵点");
		h.check(best >= 3 && Arrays.stream(l.map).noneMatch(t -> t == Terrain.WALL_DECO),
				"巢穴附近能投出三枚飞石，矿壁不产暗金，种子 " + Dungeon.seed);
	}

	private static void roundTrip(H h, int depth) {
		int exit = h.get(() -> Dungeon.level.exit());
		int[] saved = h.get(() -> Dungeon.level.map.clone());
		h.placeHero(exit);
		h.tap(exit);
		h.closeWindows();
		h.checkFatal(h.get(() -> Dungeon.depth == depth + 1 && Dungeon.hero.pos == Dungeon.level.entrance()
				&& Branches.MAIN.equals(Dungeon.branchId)), "点击出口抵达主线 " + (depth + 1) + " 层");
		h.tap(h.heroPos());
		h.closeWindows();
		h.checkFatal(h.get(() -> Dungeon.depth == depth && Dungeon.hero.pos == exit
				&& Branches.MAIN.equals(Dungeon.branchId)), "上楼返回原出口 " + depth);
		h.check(h.get(() -> Arrays.equals(saved, Dungeon.level.map) && !Dungeon.level.locked), "回访不重画场地或重新封门");
	}

	private static void lairs(H h) {
		h.give(new Pickaxe());
		for (long seed : new long[]{2, 3, 6, 9, 17, 24, 137, 631}) {
			h.world("选择龙窟种子 " + seed, () -> {
				Dungeon.seed = seed;
				Statistics.DM300MustBoss = Statistics.gnollMustBoss = false;
			});
			// 种子 2 走主线自然抽取。其余种子只指定关卡类，地形和怪物仍由关卡生成。
			h.gotoLevel(18, seed == 2 ? null : DragonBossLevel.class);
			h.checkFatal(h.get(() -> Dungeon.level instanceof DragonBossLevel), "进入龙窟 " + seed);
			h.world("检查原生矿区 " + seed, () -> checkLair(h));
			if (seed != 2) continue;
			h.world("检查封锁", () -> {
				stairs(h, 18);
				Level l = Dungeon.level;
				h.check(!l.activateTransition(Dungeon.hero, l.getTransition(LevelTransition.Type.REGULAR_EXIT)),
						"出口可以接近但不能提前下楼");
				hit(find(DragonCore.class), 200);
			});
			int[] saved = h.get(() -> Dungeon.level.map.clone());
			h.saveAndReload();
			h.world("龙核受击后读档", () -> {
				Level l = Dungeon.level;
				h.check(l.locked && find(CaveDragon.class).cores() == 7 && Arrays.equals(saved, l.map),
						"读档保存矿区、被摧毁的龙核和封门状态");
				hit(find(CaveDragon.class), 5000);
				h.check(!l.locked && l.map[l.entrance()] == Terrain.ENTRANCE && l.map[l.exit()] == Terrain.EXIT
						&& reachable(l, l.entrance(), false)[l.exit()], "巨龙战后不必再挖掘即可离开");
			});
			roundTrip(h, 18);
		}
	}

	private static boolean sidestep(CityBossLevel.Mech l, int cell, int dir) {
		for (int n = 1; n <= 2; n++) {
			int to = cell + dir * n;
			if (to / l.width() != cell / l.width() || !l.insideArena(to) || !l.passable[to] || l.pit[to]) return false;
		}
		return true;
	}

	private static int stock() {
		int count = 0;
		for (Heap heap : Dungeon.level.heaps.valueList()) if (heap.type == Heap.Type.FOR_SALE) count++;
		return count;
	}

	private static void checkShop(H h, boolean open) {
		Level l = Dungeon.level;
		ImpShopRoom shop = Reflect.get(l, "impShop");
		long keepers = l.mobs.stream().filter(ImpShopkeeper.class::isInstance).count();
		h.check(shop.shopSpawned() == open && keepers == (open ? 1 : 0) && (stock() > 0) == open,
				open ? "一位小恶魔商人和待售物品" : "没有提前或额外开店");
	}

	private static void arena(H h, boolean earned) {
		h.world("设置小恶魔委托结果", () -> {
			Dungeon.seed = 1;
			Imp.Quest.reset();
			if (earned) {
				Imp.Quest.entranceDepth = 23;
				Reflect.setStatic(Imp.Quest.class, "spawned", true);
				Reflect.setStatic(Imp.Quest.class, "given", true);
				Imp.Quest.complete(1000);
			}
			h.require(Imp.Quest.earnedShop() == earned, "小恶魔商店资格 " + earned);
		});
		h.gotoLevel(24, null);
		h.checkFatal(h.get(() -> Dungeon.level instanceof CityBossLevel.Mech), "自然进入机甲房");
		int bottom = Reflect.getStatic(CityBossLevel.class, "bottomDoor");
		int top = Reflect.getStatic(CityBossLevel.class, "topDoor");
		int w = h.get(() -> Dungeon.level.width());
		h.world("进门前", () -> {
			stairs(h, 24);
			Level l = Dungeon.level;
			boolean[] seen = reachable(l, l.entrance(), false);
			h.check(seen[bottom - w] && !seen[l.exit()] && !l.locked, "能进入战场，不能绕过北门");
			checkShop(h, false);
		});
		move(h, bottom + w);
		h.walkTo(bottom);
		// 进门前隐身，单独让机甲对着门口发射击退弹。
		h.world("进门前隐身", () -> Buff.prolong(Dungeon.hero, Invisibility.class, 4f));
		h.walkTo(bottom - w);
		h.world("从门口走入机甲房", () -> {
			CityBossLevel.Mech l = (CityBossLevel.Mech) Dungeon.level;
			h.check(l.locked && l.map[bottom] == Terrain.LOCKED_DOOR && l.map[top] == Terrain.LOCKED_DOOR,
					"进场封住两扇门");
			boolean[] seen = reachable(l, bottom - w, false);
			h.check(!seen[l.entrance()] && !seen[l.exit()] && seen[top + w], "门内南北相通，门外两端都不能绕行");
			for (int cell : new int[]{bottom - w, top + w}) {
				h.check(sidestep(l, cell, -1) && sidestep(l, cell, 1), "门内左右各能横移两格 " + h.cellStr(cell));
			}
			Buff.detach(Dungeon.hero, Invisibility.class);
			DwarfMech mech = find(DwarfMech.class);
			Buff.prolong(mech, DwarfMech.HookCooldown.class, 10);
			Buff.detach(mech, DwarfMech.ShellCooldown.class);
			Buff.prolong(mech, DwarfMech.BombCooldown.class, 10);
			Buff.prolong(mech, DwarfMech.GunCooldown.class, 10);
		});
		for (int i = 0; i < 3 && h.get(() -> pending(find(DwarfMech.class)).equals("null")); i++) advance(h, 1);
		h.require(h.get(() -> pending(find(DwarfMech.class)).equals("SHELL") && Dungeon.hero.pos == bottom - w),
				"进门第一格被击退弹瞄准，当前 " + h.get(() -> pending(find(DwarfMech.class))) + " " + h.cellStr(h.heroPos()));
		int hp = h.get(() -> Dungeon.hero.HP);
		int step = earned ? -1 : 1;
		h.world("分别从左右两边躲开偏离的击退弹", () -> MechWeapons.shellAt(bottom - w - step));
		h.frames(3);
		if (earned) h.screenshot("mech-shell-at-gate");
		h.walkTo(bottom - w + step);
		h.check(h.get(() -> Dungeon.hero.pos == bottom - w + step && Dungeon.hero.HP == hp
				&& pending(find(DwarfMech.class)).equals("null")), "从门内平走一步避开击退弹，方向 " + step);
		h.world("检查侧翼和投弹", () -> {
			CityBossLevel.Mech l = (CityBossLevel.Mech) Dungeon.level;
			boolean[] seen = reachable(l, bottom - w, false);
			int left = bottom - w, right = bottom - w, bad = -1;
			for (int cell = 0; cell < l.length(); cell++) {
				if (!l.insideArena(cell) || !l.passable[cell] || l.pit[cell]) continue;
				if (cell % w < left % w) left = cell;
				if (cell % w > right % w) right = cell;
				boolean nearStatue = cell / w == CityBossLevel.throne / w;
				boolean vertical = nearStatue && l.passable[cell-w] && l.passable[cell-2*w]
						&& l.passable[cell+w] && l.passable[cell+2*w];
				if (!seen[cell] || !(vertical || sidestep(l, cell, -1) || sidestep(l, cell, 1))) {
					bad = cell;
				}
			}
			h.check(bad < 0, "所有可走格相通且能横移两格，雕像旁可改走南北" + (bad < 0 ? "" : "，异常 " + h.cellStr(bad)));
			h.check(seen[CityBossLevel.throne] && seen[CityBossLevel.throne + w], "地毯中央和前方均可到达");
			for (int edge : new int[]{left, right}) {
				boolean placed = Reflect.call(find(DwarfMech.class), "placeBombs", new Class[]{int.class}, edge);
				h.check(placed && l.mobs.stream().filter(PrimedBomb.class::isInstance)
						.allMatch(m -> seen[m.pos] && l.insideArena(m.pos)), "侧翼投弹仍在门内 " + h.cellStr(edge));
			}
			checkShop(h, false);
		});
		if (earned) h.screenshot("mech-gate");
		h.saveAndReload();
		h.world("重进战场并击败机甲", () -> {
			Level l = Dungeon.level;
			h.check(l.locked && !reachable(l, Dungeon.hero.pos, false)[l.exit()], "读档不能绕开封门");
			MechBattle.strikeTo(0);
			h.check(!l.locked && l.map[bottom] == Terrain.DOOR && l.map[top] == Terrain.DOOR
					&& reachable(l, l.entrance(), false)[l.exit()], "击败机甲后可以穿过商店到达楼梯");
			checkShop(h, earned);
		});
		int initial = h.get(MapRoutes::stock);
		h.saveAndReload();
		h.world("战后读档", () -> checkShop(h, earned));
		roundTrip(h, 24);
		h.world("回访王座", () -> {
			checkShop(h, earned);
			h.check(stock() == initial && items(KingsCrown.class) == 1
					&& Dungeon.level.mobs.stream().noneMatch(m -> m instanceof DwarfMech || m instanceof PrimedBomb),
					"回访商店库存、王冠和战斗清理状态均不变");
		});
	}

	private static void oldThrone(H h) {
		h.gotoLevel(24, CityBossLevel.class);
		h.world("模拟早期扩层档的机甲王座", () -> {
			Level king = Dungeon.level;
			h.checkFatal(king.getClass() == CityBossLevel.class, "扩层档仍能进入原矮人王房");
			// 最初机甲和矮人王共用同一套地形。用未开战的原王座构造该存档，不覆盖正在游玩的地图。
			Bundle saved = new Bundle();
			king.storeInBundle(saved);
			CityBossLevel.Mech old = new CityBossLevel.Mech();
			old.restoreFromBundle(saved);
			h.check(Arrays.equals(old.map, king.map) && old.awaitingEntry()
					&& old.entrance() == king.entrance() && old.exit() == king.exit(),
					"旧机甲房读档保留原有基座、门和楼梯");
		});
	}

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "MAPROUTES");
		h.setHeroHP(2000, 2000);
		lairs(h);
		arena(h, false);
		arena(h, true);
		oldThrone(h);
		h.world("切换五层一区的旧布局", () -> Dungeon.layout = FloorLayout.CLASSIC);
		h.gotoLevel(15, null);
		h.check(h.get(() -> Dungeon.bossLevel() && !(Dungeon.level instanceof DragonBossLevel)), "旧布局有镐也沿用原矿区");
		h.gotoLevel(20, null);
		h.saveAndReload();
		h.world("旧布局王座读档", () -> {
			stairs(h, 20);
			h.check(Dungeon.layout == FloorLayout.CLASSIC && Dungeon.level.getClass() == CityBossLevel.class
					&& Arrays.stream(Dungeon.level.map).filter(t -> t == Terrain.PEDESTAL).count() >= 4,
					"旧布局的矮人王和召唤台不受机甲房影响");
		});
	}
}
