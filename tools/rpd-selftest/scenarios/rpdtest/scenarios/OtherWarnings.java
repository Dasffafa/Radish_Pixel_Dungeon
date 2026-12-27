package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DelayedRockFall;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental.NewbornFireElemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollShamanKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RipperDemon;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.TestArenaLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.watabou.noosa.Game;
import com.watabou.utils.PathFinder;
import java.util.Arrays;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class OtherWarnings implements Scenario {
	@Override public String describe() { return "撕裂者跳跃、火元素蓄力及落石预警的停手、读档与清理"; }

	@Override public void run(H h) {
		Arena.start(h);
		leap(h, 2.25f);
		h.gotoLevel(1, TestArenaLevel.class);
		leap(h, 1);
		h.gotoLevel(1, TestArenaLevel.class);
		predict(h);
		h.gotoLevel(1, TestArenaLevel.class);
		fire(h);
		rocks(h, new DM300());
		rocks(h, new GnollShamanKing());
		rocks(h, new GnollSapper());
		overlap(h);
	}

	private static void pause(H h, int count, String label) {
		float start = h.get(() -> Game.timeTotal);
		h.require(h.waitUntil(() -> Game.timeTotal - start > 2.5f, 600), "超过预警淡出时长");
		h.check(h.get(() -> marks() == count), label + " 停手后应见 " + count + " 实见 " + h.get(RegionBossSupport::marks));
		h.saveAndReload();
		h.frames(15);
		h.check(h.get(() -> marks() == count), label + " 读档后应见 " + count + " 实见 " + h.get(RegionBossSupport::marks));
		h.screenshot(label);
	}

	private static void aim(H h, Mob mob) {
		h.world("锁定英雄", () -> {
			mob.timeToNow();
			mob.aggro(Dungeon.hero);
			mob.state = mob.HUNTING;
		});
	}

	private static void leap(H h, float delay) {
		int c = h.heroPos();
		RipperDemon mob = h.spawn(new RipperDemon(), c + 4);
		aim(h, mob);
		h.world("预判原地", () -> Reflect.set(mob, "lastEnemyPos", c));
		advance(h, delay);
		boolean ready = h.get(() -> mob.pos == c+4 && (int)Reflect.get(mob, "leapPos") == c);
		h.check(ready, "跳跃等待英雄行动 " + delay);
		if (!ready) return;
		pause(h, 1, delay == 1 ? "leap" : "long");
		move(h, c - 3);
		if (delay == 1) {
			Monk monk = h.spawn(new Monk(), c);
			h.world("友方武僧站上落点", () -> {
				monk.alignment = Char.Alignment.ALLY;
				monk.state = monk.PASSIVE;
				Actor.delayChar(monk, 30);
				Buff.affect(monk, Monk.Focus.class);
				find(RipperDemon.class).aggro(Dungeon.hero);
			});
			advance(h, 0.5f);
			h.check(h.get(() -> monk.buff(Monk.Focus.class) == null
					&& monk.buff(Bleeding.class) == null && monk.HP == monk.HT), "格挡由实际受击的武僧消耗");
		} else {
			advance(h, 1);
		}
		h.check(h.get(() -> marks() == 0 && (int)Reflect.get(find(RipperDemon.class), "leapPos") == -1), "跳跃后清空标记");
	}

	private static void predict(H h) {
		int c = h.heroPos();
		RipperDemon demon = h.spawn(new RipperDemon(), c - 5);
		Rat ally = Arena.dummy(h, c - 1);
		h.world("盟友向着英雄移动过一格", () -> {
			ally.alignment = Char.Alignment.ALLY;
			Actor.delayChar(ally, 40);
			demon.timeToNow();
			demon.state = demon.HUNTING;
			demon.aggro(ally);
			Reflect.set(demon, "lastEnemyPos", c - 2);
		});
		advance(h, 2.25f);
		h.world("扑向盟友的预判点是英雄脚下", () -> {
			h.require(Reflect.get(demon, "enemy") == ally, "撕裂者仍盯着盟友");
			h.check(demon.pos == c - 5 && (int)Reflect.get(demon, "leapPos") == c && marks() == 1,
					"英雄应有躲避机会，起点 " + (c - 5) + "，实际位置 " + demon.pos + "，瞄准格 " + Reflect.get(demon, "leapPos"));
			h.check(Dungeon.hero.buff(Bleeding.class) == null, "英雄尚未被击中");
		});
		h.screenshot("prediction");
		move(h, c + 3);
		advance(h, 0.5f);
		h.check(h.get(() -> marks() == 0 && Dungeon.hero.buff(Bleeding.class) == null),
				"英雄在预判后移开，扑击结算完毕");
	}

	private static void fire(H h) {
		int c = h.heroPos();
		NewbornFireElemental fire = h.spawn(new NewbornFireElemental(), c + 4);
		aim(h, fire);
		h.world("蓄力已就绪", () -> Reflect.set(fire, "rangedCooldown", 0));
		advance(h, 2.25f);
		h.require(h.get(() -> (int)Reflect.get(fire, "targetingPos") != -1), "火球尚未发射");
		pause(h, 9, "fire");
		NewbornFireElemental restored = h.get(() -> find(NewbornFireElemental.class));
		int to = Arena.c(14, 12);
		int wall = h.get(() -> new Ballistica(to, (int)Reflect.get(restored, "targetingPos"), Ballistica.WONT_STOP).path.get(1));
		h.setTerrain(wall, Terrain.WALL);
		WarningTurns.push(h, restored, to);
		h.world("击退后弹道撞墙，预警随之移到墙前", () -> {
			int visible = 0;
			for (int offset : PathFinder.NEIGHBOURS9) {
				int cell = to + offset;
				if (Dungeon.level.solid[cell] || !Dungeon.level.heroFOV[cell]) continue;
				visible++;
				h.check(WarningTurns.marked(cell), "可见落点 " + cell);
			}
			h.check(visible > 0 && marks() == visible && !WarningTurns.marked(c), "旧爆心附近没有残留红框");
		});
		h.screenshot("pushed");
		move(h, c - 4);
		advance(h, 1);
		h.check(h.get(() -> marks() == 0 && (int)Reflect.get(find(NewbornFireElemental.class), "targetingPos") == -1), "火球落地后清空标记");
	}

	private static void rocks(H h, Mob source) {
		h.gotoLevel(1, TestArenaLevel.class);
		int c = h.heroPos();
		h.spawn(source, c + 5);
		h.world("施放落石", () -> {
			Actor.delayChar(source, 50);
			source.fieldOfView = new boolean[Dungeon.level.length()];
			Dungeon.level.updateFieldOfView(source, source.fieldOfView);
			if (source instanceof DM300) ((DM300)source).dropRocks(Dungeon.hero);
			else if (source instanceof GnollShamanKing) ((GnollShamanKing)source).dropRocks(Dungeon.hero);
			else GnollGeomancer.prepRockFallAttack(Dungeon.hero, source, 2, false);
		});
		int count = h.get(() -> {
			DelayedRockFall buff = source.buffs(DelayedRockFall.class).iterator().next();
			int[] cells = Reflect.get(buff, "rockPositions");
			return (int)Arrays.stream(cells).filter(i -> Dungeon.level.heroFOV[i]).count();
		});
		h.require(count > 0, "有实际落点");
		pause(h, count, source.getClass().getSimpleName());
		h.world("重新绑定贴图", () -> find(source.getClass()).updateSpriteState());
		h.frames(5);
		h.check(h.get(() -> marks() == count), "重建时不叠加");
		move(h, c - 5);
		advance(h, 2);
		h.check(h.get(() -> marks() == 0 && find(source.getClass()).buffs(DelayedRockFall.class).isEmpty()), "结算后不留红框");
	}

	private static void overlap(H h) {
		h.gotoLevel(1, TestArenaLevel.class);
		int c = h.heroPos();
		DM300 machine = h.spawn(new DM300(), c + 5);
		h.world("同一单位有两批未结算的落石", () -> {
			Actor.delayChar(machine, 50);
			Buff.append(machine, DM300.FallingRockBuff.class, 1).setRockPositions(Arrays.asList(c + 2, c + 3));
			Buff.append(machine, DM300.FallingRockBuff.class, 3).setRockPositions(Arrays.asList(c - 2));
		});
		h.saveAndReload();
		h.frames(5);
		h.check(h.get(() -> marks() == 3 && find(DM300.class).buffs(DelayedRockFall.class).size() == 2),
				"读档保留两批独立预警");
		advance(h, 2);
		h.check(h.get(() -> marks() == 1 && WarningTurns.marked(c - 2)
				&& find(DM300.class).buffs(DelayedRockFall.class).size() == 1), "第一批落地不提前清除第二批");
		advance(h, 2);
		h.check(h.get(() -> marks() == 0 && find(DM300.class).buffs(DelayedRockFall.class).isEmpty()),
				"第二批结束后清空");
	}
}
