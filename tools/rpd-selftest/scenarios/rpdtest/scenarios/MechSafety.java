package rpdtest.scenarios;

import java.util.Arrays;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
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

	private boolean exit(CityBossLevel.Mech level, int center, ArrayList<PrimedBomb> bombs) {
		HashSet<Integer> positions = new HashSet<>();
		positions.add(center);
		for (int step = 0; step < 3; step++) {
			for (int p : new ArrayList<>(positions)) {
				for (int dir : PathFinder.NEIGHBOURS8) {
					int to = p + dir;
					if (!level.insideArena(to) || !level.passable[to] || Actor.findChar(to) != null || !positions.add(to)) continue;
					if (bombs.stream().noneMatch(b -> level.distance(b.pos, to) <= 2)) return true;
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
				int rank = trial % 3;
				Reflect.set(mech, "phase", rank);
				int[] points = Reflect.call(mech, "gunCenters", new Class[]{int.class}, cell);
				HashSet<Integer> unique = new HashSet<>();
				for (int c : points) {
					spread &= Dungeon.level.distance(c, cell) <= 1 && unique.add(c);
					if (c == cell) center++;
				}
				spread &= points.length == rank + 2;
				int target = Reflect.call(mech, "shellCenter", new Class[]{int.class}, cell);
				for (int n=0; n<9; n++) if (target == cell + PathFinder.NEIGHBOURS9[n]) shell[n]++;
			}
		} finally {
			Random.popGenerator();
		}
		h.check(spread, "三阶段分别有2/3/4个不重复的九格落点");
		h.check(center > 6100 && center < 6500, "门边正中脚下的轮数 " + center + "/9000");
		h.check(Arrays.stream(shell).allMatch(n -> n >= 870 && n <= 1130)
				&& Arrays.stream(shell).sum() == 9000, "击退弹九格含门和墙等权 " + Arrays.toString(shell));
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
			distribution(h, cell, mech);
			Reflect.set(mech, "phase", 2);
			int width = 0, blocked = 0, full = 0;
			for (int x=-6; x<=6; x++) if (level.passable[cell + x]) width++;
			h.check(width >= 11, "门内横向可走 " + width + " 格");
			Random.pushGenerator(9317L);
			try {
				for (int seed = 0; seed < 40; seed++) {
					Reflect.call(mech, "placeBombs", new Class[]{int.class}, cell);
					ArrayList<PrimedBomb> bombs = new ArrayList<>();
					for (Mob mob : level.mobs) if (mob instanceof PrimedBomb) bombs.add((PrimedBomb)mob);
					if (bombs.size() == 3) full++;
					if (!exit(level, cell, bombs)) blocked++;
					for (PrimedBomb bomb : bombs) bomb.banish();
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
			bomb.pos = mech.pos + w + 3;
			GameScene.add(bomb, 1);
			h.check(!(boolean)Reflect.call(mech, "clearHook", new Class[]{Char.class}, Dungeon.hero), "钩爪落点恰在闪光弹三格边界也避让");
			bomb.banish();
			bomb = new PrimedBomb();
			bomb.pos = mech.pos + w + 1;
			GameScene.add(bomb, 1);
			Buff.prolong(mech, DwarfMech.BombCooldown.class, 20);
			h.require(level.distance(cell, bomb.pos) > 2, "英雄已经躲出爆炸区");
		});
		h.frames(5);
		advance(h, 1);
		h.check(h.heroPos() == cell && h.get(() -> find(DwarfMech.class).buff(DwarfMech.HookCooldown.class) == null),
				"钩爪落点处于炸弹范围时不会被拉回去，距离 " + h.get(() -> find(DwarfMech.class).distance(Dungeon.hero)));
		h.screenshot("after");
		h.require(h.get(() -> pending(find(DwarfMech.class)).equals("GUN")), "改用机枪");
		h.world("隐身避开后两轮", () -> {
			find(PrimedBomb.class).banish();
			Buff.prolong(Dungeon.hero, Invisibility.class, 5f);
		});
		move(h, cell+4);
		for (int i = 0; i < 2; i++) {
			advance(h, 1);
			h.check(h.get(() -> (int) Reflect.get(find(DwarfMech.class), "aim") == cell
					&& pending(find(DwarfMech.class)).equals("GUN")), "隐身后围绕最后看到的位置开火");
		}
	}
}
