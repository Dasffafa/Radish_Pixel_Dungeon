package rpdtest.scenarios;

import java.util.Arrays;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import java.util.ArrayList;
import java.util.HashSet;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import static rpdtest.scenarios.RegionBossSupport.*;

public class MechSafety implements Scenario {
	public String describe() { return "机甲九格散射、三弹退路和钩爪落点"; }

	private boolean exit(CityBossLevel.Mech level, int center, ArrayList<Integer> bombs) {
		HashSet<Integer> positions = new HashSet<>();
		positions.add(center);
		for (int step = 0; step < 3; step++) {
			for (int p : new ArrayList<>(positions)) {
				for (int dir : PathFinder.NEIGHBOURS8) {
					int to = p + dir;
					if (!level.insideArena(to) || !level.passable[to] || Actor.findChar(to) != null || bombs.contains(to) || !positions.add(to)) continue;
					if (bombs.stream().noneMatch(b -> level.distance(b, to) <= 2)) return true;
				}
			}
		}
		return false;
	}

	private void distribution(H h, int cell, DwarfMech mech) {
		int center = 0;
		int[] shell = new int[9];
		boolean spread = true;
		Random.pushGenerator(1217L);
		try {
			for (int trial=0; trial<9000; trial++) {
				int rank = trial % 4;
				Reflect.set(mech, "phase", rank);
				int[] points = Reflect.call(mech, "gunCenters", new Class[]{int.class}, cell);
				HashSet<Integer> unique = new HashSet<>();
				for (int c : points) {
					spread &= Dungeon.level.distance(c, cell) <= 1 && unique.add(c);
					if (c == cell) center++;
				}
				spread &= points.length == (rank <= 1 ? 2 : rank + 1);
				int target = Reflect.call(mech, "shellCenter", new Class[]{int.class}, cell);
				for (int n=0; n<9; n++) if (target == cell + PathFinder.NEIGHBOURS9[n]) shell[n]++;
			}
		} finally {
			Random.popGenerator();
		}
		h.check(spread, "四阶段分别有2/2/3/4个不重复的九格落点");
		h.check(center > 6100 && center < 6500, "门边正中脚下的轮数 " + center + "/9000");
		int allowed = 0;
		for (int dir : PathFinder.NEIGHBOURS9) if (!Dungeon.level.solid[cell + dir]) allowed++;
		for (int n = 0; n < shell.length; n++) {
			boolean wall = Dungeon.level.solid[cell + PathFinder.NEIGHBOURS9[n]];
			h.check(wall ? shell[n] == 0 : Math.abs(shell[n] - 9000f / allowed) < 150,
					"炮弹跳过门墙，在可达地面等权抽取 " + n + " " + Arrays.toString(shell));
		}
	}

	public void run(H h) {
		MechBattle.enter(h);
		int w = h.get(() -> Dungeon.level.width());
		int cell = CityBossLevel.throne + 5 * w;
		move(h, cell);
		h.world("门边投弹及退路", () -> {
			CityBossLevel.Mech level = (CityBossLevel.Mech) Dungeon.level;
			DwarfMech mech = find(DwarfMech.class);
			for (int dx : new int[]{-4,-3,3,4}) {
				h.check(level.map[CityBossLevel.throne + dx] == Terrain.STATUE, "王座侧方保留雕像 " + dx);
			}
			boolean plain = true;
			for (int y = -5; y <= 5; y++) {
				for (int x = -6; x <= 6; x++) {
					int c = CityBossLevel.throne + y * w + x;
					if (Math.abs(x) <= 1 && Math.abs(y) <= 1) plain &= level.map[c] == Terrain.EMPTY_SP;
					else if (Math.abs(x) + Math.abs(y) == 6 || (y == 0 && Math.abs(x) == 5)) plain &= level.map[c] == Terrain.EMPTY;
				}
			}
			h.check(plain, "机甲场地保留九格地毯，碎石圈已换成普通地面");
			distribution(h, cell, mech);
			Reflect.set(mech, "phase", 2);
			int width = 0, blocked = 0, full = 0;
			for (int x=-6; x<=6; x++) if (level.passable[cell + x]) width++;
			h.check(width >= 11, "门内横向可走 " + width + " 格");
			Random.pushGenerator(9317L);
			try {
				for (int seed = 0; seed < 40; seed++) {
					ArrayList<Integer> bombs = Reflect.call(mech, "bombTargets", new Class[]{int.class}, cell);
					if (bombs.size() == 3) full++;
					if (!exit(level, cell, bombs)) blocked++;
				}
			} finally {
				Random.popGenerator();
			}
			h.check(full == 40, "保留三弹 " + full + "/40");
			h.check(blocked == 0, "三步走不出去 " + blocked + "/40");
			Reflect.set(mech, "phase", 0);
			mech.aggro(Dungeon.hero);
			Reflect.set(Dungeon.hero, "defenseSkill", 0);
			PrimedBomb bomb = new PrimedBomb();
			Buff.detach(mech, DwarfMech.HookCooldown.class);
			bomb.pos = mech.pos + w + 1;
			GameScene.add(bomb, 1);
			Buff.prolong(mech, DwarfMech.BombCooldown.class, 20);
			h.require(level.distance(cell, bomb.pos) > 2, "英雄已经躲出爆炸区");
		});
		h.frames(5);
		advance(h, 1);
		h.check(h.heroPos() == cell && h.get(() -> pending(find(DwarfMech.class)).equals("HOOK")),
				"即使勾爪落点在炸弹范围内，也正常准备勾爪");
		h.screenshot("hook");
		advance(h, 1);
		h.check(h.get(() -> find(DwarfMech.class).distance(Dungeon.hero) == 1
				&& find(PrimedBomb.class).isActive()), "预热炸弹仍在场时勾爪生效");
		h.world("准备测试丢失目标", () -> {
			find(PrimedBomb.class).banish();
			Buff.detach(find(DwarfMech.class), DwarfMech.GunCooldown.class);
		});
		move(h, cell);
		advance(h, 1);
		h.require(h.get(() -> pending(find(DwarfMech.class)).equals("GUN")), "机枪锁定");
		h.world("隐身避开后两轮", () -> Buff.prolong(Dungeon.hero, Invisibility.class, 5f));
		move(h, cell+4);
		advance(h, 1);
		h.check(h.get(() -> (int) Reflect.get(find(DwarfMech.class), "aim") == cell
				&& pending(find(DwarfMech.class)).equals("null") && Dungeon.hero.invisible > 0
				&& find(DwarfMech.class).buff(DwarfMech.GunCooldown.class) != null && marks() == 0),
				"离开十字后保留隐身，放弃其余连射并冷却");
	}
}
