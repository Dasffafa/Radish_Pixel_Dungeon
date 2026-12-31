package rpdtest.scenarios;

import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Gizmo;
import com.watabou.utils.Random;
import java.util.List;
import java.util.Arrays;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Senbon;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.*;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.HarnessGame;
import rpdtest.Reflect;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.watabou.noosa.Game;
import rpdtest.Scenario;
import static rpdtest.scenarios.RegionBossSupport.*;

public class MechWeapons implements Scenario {
	public String describe() { return "机枪连射、钩爪、炸弹引信、连锁引爆与王座挑战"; }
	private static DwarfMech mech() { return find(DwarfMech.class); }

	private static boolean bulletVisible() {
		List<Gizmo> members = Reflect.get(mech().sprite.parent, "members");
		for (Gizmo member : members) {
			if (member instanceof ColorBlock && member.alive && member.visible) return true;
		}
		return false;
	}

	// 用实际抽点逻辑选出一个两条十字都覆盖英雄的预警，再交还给游戏推进回合。
	static void overlap(H h, int center) {
		DwarfMech mech = mech();
		Random.pushGenerator(47028L);
		try {
			for (int i = 0; i < 32; i++) {
				int[] points = Reflect.get(mech, "points");
				if (points.length == 2 && points[0] != points[1] && points[0] == center
						&& (Math.abs(points[1] - center) == 1 || Math.abs(points[1] - center) == Dungeon.level.width())) return;
				Reflect.call(mech, "aimGun", new Class[]{int.class}, center);
			}
			h.require(false, "未抽到交叠十字");
		} finally {
			Random.popGenerator();
		}
	}

	// 将弹着点固定在预警范围内的指定位置，分别验证一步躲开和命中侧面时的击退方向。
	static void shellAt(int center) {
		DwarfMech mech = mech();
		Reflect.call(mech, "aimShell", new Class[]{int.class}, center);
	}

	private static void challenge(H h, String name, DamageInfo info, boolean qualified) {
		Statistics.qualifiedForBossChallengeBadge = true;
		DwarfKing.checkThroneChallenge(info);
		h.check(Statistics.qualifiedForBossChallengeBadge == qualified, name);
	}

	@Override
	public void run(H h) {
		MechBattle.enter(h);
		h.world("王座挑战", () -> {
			Char hero = Dungeon.hero;
			h.check(DwarfKing.throneBoss(mech()) && DwarfKing.throneBoss(new DwarfKing()),"两种首领使用同一套判定");
			challenge(h,"徒手攻击不失格", DamageInfo.of(10, DamageType.PHYSICAL, hero, hero),true);
			challenge(h,"武器攻击失格",new DamageInfo(10,DamageType.PHYSICAL, hero, hero.attackingWeapon(),hero),false);
			challenge(h,"普通法杖直击失格",DamageInfo.of(10,DamageType.MAGICAL, hero,new WandOfMagicMissile()),false);
			challenge(h,"千本直接投掷失格",DamageInfo.physical(10,hero,new Senbon()),false);
			challenge(h,"闪电链跳转不失格",DamageInfo.of(10,DamageType.LIGHTNING, hero,new WandOfLightning()),true);
			RingOfForce.Force force = new RingOfForce().new Force();
			force.attachTo(hero);
			challenge(h,"戴武力戒指直接攻击失格", DamageInfo.of(10,DamageType.PHYSICAL, hero, hero),false);
			challenge(h,"持有戒指时的环境伤害不失格", DamageInfo.of(10,DamageType.FALL, null, DamageType.FALL),true);
			force.detach();
			Reflect.set(hero, "defenseSkill", 0);
		});
		advance(h,1);
		h.world("隔离首轮扫射", () -> {
			find(PrimedBomb.class).banish();
			Buff.detach(mech(), DwarfMech.GunCooldown.class);
		});
		advance(h,1);
		h.check(h.get(() -> marks() > 5 && marks() <= 10), "标记两个十字的并集");
		int aim = h.heroPos();
		h.world("锁定可见英雄所在的交叠十字", () -> overlap(h, aim));
		float previousSpeed = HarnessGame.timeScale;
		h.timeScale(0.15f);
		h.input("观察第一轮弹道", () -> Dungeon.hero.spendAndNext(1));
		h.checkFatal(h.waitUntil(() -> bulletVisible() && (int)Reflect.get(mech(), "bursts") == 2, 300),
				"第一轮弹道与下一轮瞄准并存");
		h.check(h.get(() -> marks() == 0), "子弹飞行时不显示下一轮十字");
		h.screenshot("burst-flight");
		h.timeScale(1f);
		h.waitReady();
		h.check(h.waitUntil(() -> !bulletVisible() && marks() > 5, 60), "弹道结束重新显示十字");
		h.screenshot("burst-retarget");
		h.timeScale(previousSpeed);
		h.world("首轮双发", () -> {
			h.check("-2".equals(Dungeon.hero.buff(DwarfMech.Shredded.class).iconTextDisplay()),"首轮两次各减一点闪避");
			h.check(mech().buff(DwarfMech.LockOn.class).desc().contains("40"), "校准说明显示当前加成");
			h.check(mech().baseCritDamage() == 1.9f, "两发命中叠加40个百分点暴伤");
			h.check(marks() > 5 && (int)Reflect.get(mech(),"bursts") == 2, "保留两轮");
			h.check(Statistics.qualifiedForBossChallengeBadge,"受到机枪攻击不影响掣君无刃");
		});
		int[] saved = h.get(() -> (int[]) Reflect.get(mech(), "points"));
		h.saveAndReload();
		h.check(h.get(() -> Arrays.equals(saved, (int[]) Reflect.get(mech(), "points"))), "读档不重抽第二轮弹着点");
		h.check(h.get(() -> "-2".equals(Dungeon.hero.buff(DwarfMech.Shredded.class).iconTextDisplay())), "削减数量读档");
		h.check(h.get(() -> mech().baseCritDamage() == 1.9f), "校准叠层读档");
		move(h,aim+3);
		int hp=h.get(() -> Dungeon.hero.HP);
		advance(h,1);
		h.check(h.get(() -> Dungeon.hero.HP == hp && (int)Reflect.get(mech(),"aim") == aim+3
				&& (int)Reflect.get(mech(),"bursts") == 1), "第二轮不越过预警，第三轮在新位置瞄准");
		h.world("新位置双发重叠", () -> overlap(h, aim+3));
		advance(h,1);
		h.check(h.get(() -> "-4".equals(Dungeon.hero.buff(DwarfMech.Shredded.class).iconTextDisplay())
				&& marks() == 0 && pending(mech()).equals("null")), "第三轮仍是双发，结束清理瞄准");
		h.check(h.get(() -> mech().buff(DwarfMech.GunCooldown.class).cooldown() == 11f), "连射结束才进入12回合冷却，玩家再次行动已过一回合");
		h.screenshot("burst-finished");
		move(h, aim);
		h.world("提前转好击退弹", () -> Buff.detach(mech(), DwarfMech.ShellCooldown.class));
		advance(h,1);
		h.require(h.get(() -> pending(mech()).equals("SHELL") && (int)Reflect.get(mech(),"windup") == 1), "击退弹只蓄力一回合");
		h.world("在击退弹命中范围内放入炸弹", () -> {
			PrimedBomb bomb = new PrimedBomb();
			int[] cells = Reflect.get(mech(), "area");
			bomb.pos = Arrays.stream(cells).filter(c -> c != aim && c != mech().pos && Dungeon.level.passable[c]).findFirst().getAsInt();
			GameScene.add(bomb, 1);
		});
		h.frames(5);
		h.check(h.get(() -> pending(mech()).equals("SHELL") && marks() > 0), "击退弹预警");
		h.screenshot("shell");
		h.world("遮住炮弹预警区", () -> {
			Buff.prolong(Dungeon.hero, Blindness.class, 4f);
			Dungeon.observe();
		});
		h.frames(6);
		h.check(h.get(() -> {
			List<Gizmo> effects = Reflect.get(Reflect.get(Game.scene(), "overFogEffects"), "members");
			long visible = effects.stream().filter(e -> e instanceof TargetedCell && e.alive && e.visible).count();
			long hidden = Arrays.stream(Reflect.<int[]>get(mech(), "area")).filter(c -> !Dungeon.level.heroFOV[c]).count();
			h.note("视野外格数 " + hidden + "，雾上预警 " + visible);
			return hidden > 0 && visible == hidden;
		}), "视野外整片预警位于迷雾上层");
		h.screenshot("shell-fog");
		h.world("恢复视野", () -> {
			Buff.detach(Dungeon.hero, Blindness.class);
			Dungeon.observe();
		});
		advance(h,1);
		h.check(h.get(() -> Dungeon.level.mobs.stream().noneMatch(PrimedBomb.class::isInstance)
				&& pending(mech()).equals("null") && marks() == 0), "引信尚未到时即被击退弹引爆");
		h.gotoLevel(24, CityBossLevel.Mech.class);
		int bottom = Reflect.getStatic(CityBossLevel.class,"bottomDoor");
		move(h,bottom);
		h.world("再次进场",()-> {
			Dungeon.hero.move(bottom-Dungeon.level.width());
			// 四格外游荡有概率先走近一格。钩爪测的是已经锁定目标时的距离判定。
			mech().aggro(Dungeon.hero);
			Buff.detach(mech(), DwarfMech.HookCooldown.class);
			Buff.prolong(mech(), DwarfMech.BombCooldown.class, 20f);
			Reflect.set(Dungeon.hero,"defenseSkill",0);
		});
		move(h,h.get(() -> mech().pos+4*Dungeon.level.width()));
		advance(h,1);
		h.check(h.get(() -> pending(mech()).equals("HOOK") && mech().distance(Dungeon.hero) == 4), "准备勾爪时尚无位移");
		advance(h,1);
		h.check(h.get(() -> mech().distance(Dungeon.hero) == 1 && mech().buff(DwarfMech.HookCooldown.class) != null),
				"相隔三格触发钩爪并拉至身旁，距离 " + h.get(() -> mech().distance(Dungeon.hero)));
		h.world("让投弹就绪", () -> Buff.detach(mech(), DwarfMech.BombCooldown.class));
		advance(h,1);
		int bombCell = h.get(() -> find(PrimedBomb.class).pos);
		h.world("隔离四回合引信", () -> {
			find(PrimedBomb.class).beckon(Dungeon.hero.pos);
			h.check(find(PrimedBomb.class).remaining()==4, "四格亮灯");
			Buff.prolong(mech(), DwarfMech.ShieldCooldown.class, 20);
			Buff.prolong(mech(), Paralysis.class, 10);
		});
		advance(h,3);
		h.check(h.get(() -> find(PrimedBomb.class).pos == bombCell
				&& find(PrimedBomb.class).state == find(PrimedBomb.class).PASSIVE), "被呼唤的炸弹仍留在投掷格");
		h.check(h.get(() -> find(PrimedBomb.class).remaining()==1),"三回合后剩一格");
		h.saveAndReload();
		advance(h,1);
		h.check(h.get(() -> Dungeon.level.mobs.stream().noneMatch(PrimedBomb.class::isInstance)), "跨存档第四回合自爆");
	}
}
