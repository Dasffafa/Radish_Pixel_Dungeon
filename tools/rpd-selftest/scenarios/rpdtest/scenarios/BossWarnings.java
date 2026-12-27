package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.TestArenaLevel;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.utils.PointF;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class BossWarnings implements Scenario {
	@Override public String describe() { return "水晶尖塔逐波等待，古神激光和尖刺停手、读档后仍显示预警"; }

	@Override public void run(H h) {
		Arena.start(h);
		spire(h);
		h.gotoLevel(1, TestArenaLevel.class);
		eye(h);
	}

	private static int waves() {
		List<List<Integer>> pending = Reflect.get(find(CrystalSpire.class), "targetedCells");
		return pending.size();
	}

	private static Set<Integer> expected(boolean spire) {
		Set<Integer> cells = new HashSet<>();
		if (spire) {
			List<List<Integer>> pending = Reflect.get(find(CrystalSpire.class), "targetedCells");
			if (!pending.isEmpty()) cells.addAll(pending.get(0));
		} else {
			YogDzewa eye = find(YogDzewa.class);
			List<Integer> pending = Reflect.get(eye, "targetedCells");
			for (int cell : pending) cells.addAll(new Ballistica(eye.pos, cell, Ballistica.WONT_STOP).path);
		}
		cells.removeIf(i -> !Dungeon.level.insideMap(i) || !Dungeon.level.heroFOV[i]);
		return cells;
	}

	private static void verify(H h, boolean spire, String step) {
		h.frames(3);
		h.world(step, () -> {
			Set<Integer> cells = expected(spire);
			int n = cells.size(), visible = 0;
			List<Gizmo> members = Reflect.get(Dungeon.hero.sprite.parent, "members");
			for (Gizmo item : members) {
				if (!(item instanceof TargetedCell) || !item.alive || !item.visible) continue;
				TargetedCell mark = (TargetedCell)item;
				visible++;
				cells.removeIf(i -> {
					PointF point = DungeonTilemap.tileToWorld(i);
					return mark.x == point.x && mark.y == point.y;
				});
			}
			h.check(n > 0 && cells.isEmpty() && visible == n, step + " 应见 " + n + " 格，实见 " + visible + " 格");
		});
	}

	private static void waitAndReload(H h, boolean spire) {
		String label = spire ? "spire" : "eye";
		float start = h.get(() -> Game.timeTotal);
		h.require(h.waitUntil(() -> Game.timeTotal - start > 2.5f, 600), "已超过原红框淡出时间");
		verify(h, spire, label + " 停手");
		h.screenshot(label + "-wait");
		h.saveAndReload();
		verify(h, spire, label + " 读档");
		h.screenshot(label + "-reload");
	}

	private static void spire(H h) {
		CrystalSpire boss = h.spawn(new CrystalSpire(), Arena.c(10, 6));
		h.world("启动三波尖刺", () -> {
			boss.timeToNow();
			boss.HP = 75;
			Reflect.set(boss, "hits", 3);
			Reflect.set(boss, "abilityCooldown", 0f);
		});
		advance(h, 2.25f);
		h.require(h.get(() -> waves() == 3), "已选好三波，尚未结算");
		waitAndReload(h, true);
		move(h, Arena.c(14, 10));
		advance(h, 2.25f);
		h.check(h.get(() -> waves() == 2), "长动作后只结算第一波，剩 " + h.get(BossWarnings::waves));
		if (h.get(BossWarnings::waves) == 2) {
			verify(h, true, "第二波");
			h.screenshot("second");
			advance(h, 2.25f);
			h.check(h.get(() -> waves() == 1), "再一次长动作后只剩第三波");
			verify(h, true, "第三波");
			advance(h, 1);
			h.check(h.get(() -> waves() == 0 && marks() == 0), "三波打完，红框清空");
		}
	}

	private static void eye(H h) {
		YogDzewa eye = h.spawn(new YogDzewa(), Arena.c(10, 6));
		h.world("古神锁定英雄", () -> {
			eye.timeToNow();
			Reflect.set(eye, "phase", 1);
			Reflect.set(eye, "abilityCooldown", 0f);
			Reflect.set(eye, "summonCooldown", 40f);
		});
		advance(h, 2.25f);
		h.require(h.get(() -> expected(false).contains(Dungeon.hero.pos)), "激光尚未发射");
		waitAndReload(h, false);
		int hp = h.get(() -> Dungeon.hero.HP);
		h.tryTap(Arena.c(11, 10));
		h.frames(5);
		h.check(h.get(() -> Dungeon.hero.pos == Arena.c(11, 10) && Dungeon.hero.HP >= hp
				&& expected(false).isEmpty() && marks() == 0), "横移走出激光，发射后清空预警");
	}
}
