package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LegendaryFelon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Artillerist;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.ClusteredSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.ClusteredSkeleton.DeathClock;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.TestArenaLevel;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Gizmo;
import com.watabou.utils.PointF;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class WarningTurns implements Scenario {
	public String describe() { return "长动作后的瞄准、三次扫射、独立引信与聚合骷髅爆炸"; }

	@Override
	public void run(H h) {
		gun(h);
		hook(h);
		bombs(h);
		bones(h, 2.25f);
		bones(h, 6);
		charge(h, new LegendaryFelon());
		charge(h, new Artillerist());
		charge(h, new GnollKing());
	}

	private static DwarfMech mech() { return find(DwarfMech.class); }

	private static void gun(H h) {
		MechBattle.enter(h);
		h.world("只启用机枪", () -> {
			mech().aggro(Dungeon.hero);
			mech().timeToNow();
			Buff.prolong(mech(), DwarfMech.BombCooldown.class, 20f);
			Buff.prolong(mech(), DwarfMech.ShellCooldown.class, 20f);
			Buff.detach(mech(), DwarfMech.GunCooldown.class);
		});
		for (int n = 3; n >= 1; n--) {
			int remaining = n;
			advance(h, 2.25f);
			h.world("每次新瞄准都要等玩家操作", () -> {
				int bursts = Reflect.get(mech(), "bursts");
				h.check(pending(mech()).equals("GUN") && bursts == remaining,
						"应剩 " + remaining + " 次，实际 " + bursts);
				h.check(Math.abs(mech().cooldown() - remaining * 0.25f) < 0.01f,
						"向上取整后剩余 " + mech().cooldown());
			});
			// 选点不等渲染，弹道播完才亮下一轮十字；不推进游戏回合。
			h.check(h.waitUntil(() -> marks() > 0, 40), "本轮扫射预警在弹道结束后可见");
			if (n == 2) h.saveAndReload();
		}
		advance(h, 1);
		h.check(h.get(() -> !pending(mech()).equals("GUN")), "三轮后正常结束");
	}

	private static void hook(H h) {
		MechBattle.reenter(h);
		int original = h.get(() -> mech().pos + 5*Dungeon.level.width());
		move(h, original);
		h.world("只启用勾爪", () -> {
			mech().aggro(Dungeon.hero);
			mech().timeToNow();
			Buff.prolong(mech(), DwarfMech.BombCooldown.class, 20f);
			Buff.prolong(mech(), DwarfMech.ShellCooldown.class, 20f);
			Buff.prolong(mech(), DwarfMech.GunCooldown.class, 20f);
			Buff.detach(mech(), DwarfMech.HookCooldown.class);
		});
		advance(h, 2.25f);
		h.check(h.get(() -> Dungeon.hero.pos == original && pending(mech()).equals("HOOK")
				&& mech().cooldown() == 0.75f), "勾爪已锁定，英雄仍在原地");
	}

	private static void bombs(H h) {
		MechBattle.reenter(h);
		h.world("引信按原时刻起算", () -> {
			mech().aggro(Dungeon.hero);
			mech().timeToNow();
		});
		advance(h, 3);
		h.check(h.get(() -> find(PrimedBomb.class).remaining() == 2), "预热炸弹不等玩家，三回合后还剩两回合");
	}

	private static void bones(H h, float delay) {
		h.gotoLevel(1, TestArenaLevel.class);
		h.setHeroHP(1000, 1000);
		int start = h.heroPos();
		ClusteredSkeleton skeleton = h.spawn(new ClusteredSkeleton(), start+1);
		h.input("致命攻击在扣除耗时之前触发预警", () -> {
			hit(skeleton, 1000);
			Dungeon.hero.spendAndNext(delay);
		});
		h.waitReady();
		h.frames(10);
		h.world("死亡倒计时", () -> {
			DeathClock countdown = skeleton.buff(DeathClock.class);
			h.check(Dungeon.level.mobs.contains(skeleton) && countdown != null && countdown.shielding() == 10
					&& countdown.cooldown() == Math.ceil(delay)-delay, "当前动作后还有逃离机会 " + delay);
		});
		if (!h.get(() -> Dungeon.level.mobs.contains(skeleton))) return;
		h.saveAndReload();
		h.frames(45);
		h.check(h.get(() -> marks() == 8 && find(ClusteredSkeleton.class).buff(DeathClock.class).shielding() == 10),
				"读档不刷新护盾，八格预警仍在");
		h.screenshot("bones-" + (int)delay);
		if (delay == 2.25f) {
			push(h, h.get(() -> find(ClusteredSkeleton.class)), start+3);
			h.check(h.get(() -> marks() == 8 && !marked(start) && marked(start+4)), "濒死骷髅被推远，八格红框跟随新位置");
			h.screenshot("bones-pushed");
		}
		int hp = h.get(() -> Dungeon.hero.HP);
		h.tryTap(start-1);
		h.check(h.get(() -> Dungeon.hero.pos == start-1 && Dungeon.hero.HP >= hp && marks() == 0
				&& Dungeon.level.mobs.stream().noneMatch(ClusteredSkeleton.class::isInstance)), "走出范围，爆炸照常结算一次");
	}

	static boolean marked(int cell) {
		PointF where = DungeonTilemap.tileToWorld(cell);
		List<Gizmo> members = Reflect.get(Dungeon.hero.sprite.parent, "members");
		for (Gizmo member : members) {
			if (!(member instanceof TargetedCell) || !member.alive || !member.visible) continue;
			TargetedCell mark = (TargetedCell) member;
			if (mark.x == where.x && mark.y == where.y) return true;
		}
		return false;
	}

	static void push(H h, Mob target, int to) {
		h.input("震爆击退，不附加碰撞伤害", () -> {
			Ballistica ray = new Ballistica(target.pos, to, Ballistica.PROJECTILE);
			WandOfBlastWave.throwChar(target, ray, 2*ray.dist, false, false, new WandOfBlastWave());
			Dungeon.hero.spendAndNext(0.125f);
		});
		h.waitReady();
		h.frames(12);
		h.check(h.get(() -> target.pos == to), "震爆实际完成位移 " + h.get(() -> target.pos) + "/" + to);
	}

	private static void charge(H h, Mob mob) {
		h.gotoLevel(1, TestArenaLevel.class);
		h.setHeroHP(1000, 1000);
		int target = h.heroPos();
		h.spawn(mob, target+5);
		h.world("锁定英雄", () -> {
			mob.timeToNow();
			mob.aggro(Dungeon.hero);
			mob.state = mob.HUNTING;
			if (mob instanceof LegendaryFelon) Reflect.set(mob, "roarCd", 30);
			if (mob instanceof GnollKing) {
				Reflect.set(mob, "leapCooldown", 0);
				Reflect.set(mob, "summonCooldown", 20);
				Reflect.set(mob, "stickCooldown", 20);
				Reflect.set(mob, "lastEnemyPos", target);
			}
		});
		int hp = h.get(() -> Dungeon.hero.HP);
		advance(h, 2.25f);
		h.frames(45);
		h.world("一次锁定留出一次躲避", () -> {
			String name = mob.getClass().getSimpleName();
			h.check(mob.pos == target+5 && Dungeon.hero.HP == hp && marks() > 0 && mob.cooldown() == 0.75f,
					name + " 原地蓄力，预警 " + marks() + " 格，余 " + mob.cooldown() + " 回合");
		});
		h.saveAndReload();
		h.frames(45);
		h.check(h.get(() -> marks() > 0), mob.getClass().getSimpleName() + " 重载预警");
		if (mob instanceof GnollKing) {
			GnollKing king = h.get(() -> find(GnollKing.class));
			int destination = h.get(() -> king.pos + 2*Dungeon.level.width() + 2);
			push(h, king, destination);
			h.check(h.get(() -> marks() == 4 && !marked(target+1) && marked(destination-1)),
					"大酋长被推远，红框改为新起点到原目标方向的前四格");
			h.screenshot("king-pushed");
			advance(h, 1);
			h.frames(30);
			h.screenshot("king-released");
			h.check(h.get(() -> king.pos == target+3 + Dungeon.level.width() && marks() == 0 && king.cooldown() > 0),
					"四格后停下，预警消失，不会立刻追加移动或普攻");
		}
	}
}
