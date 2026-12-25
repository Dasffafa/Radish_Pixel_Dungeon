package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Senbon;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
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
import rpdtest.Reflect;
import rpdtest.Scenario;
import static rpdtest.scenarios.RegionBossSupport.*;

public class MechWeapons implements Scenario {
	public String describe() { return "机枪连射、钩爪、炸弹引信、连锁引爆与王座挑战"; }
	private static DwarfMech mech() { return find(DwarfMech.class); }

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
		h.world("移除第一枚炸弹避免干扰扫射", () -> find(PrimedBomb.class).banish());
		advance(h,1);
		h.check(h.get(() -> marks() == 5), "标记十字五格");
		int aim = h.heroPos();
		advance(h,1);
		h.world("首轮双发", () -> {
			h.check("-2".equals(Dungeon.hero.buff(DwarfMech.Shredded.class).iconTextDisplay()),"首轮两次各减一点闪避");
			h.check(mech().buff(DwarfMech.LockOn.class).desc().contains("40"), "校准说明显示当前加成");
			h.check(mech().baseCritDamage() == 1.9f, "两发命中叠加40个百分点暴伤");
			h.check(marks() == 5 && (int)Reflect.get(mech(),"bursts") == 2, "保留两轮");
			h.check(Statistics.qualifiedForBossChallengeBadge,"受到机枪攻击不影响掣君无刃");
		});
		h.saveAndReload();
		h.check(h.get(() -> "-2".equals(Dungeon.hero.buff(DwarfMech.Shredded.class).iconTextDisplay())), "削减数量读档");
		h.check(h.get(() -> mech().baseCritDamage() == 1.9f), "校准叠层读档");
		move(h,aim+2);
		int hp=h.get(() -> Dungeon.hero.HP);
		advance(h,1);
		h.check(h.get(() -> Dungeon.hero.HP == hp && (int)Reflect.get(mech(),"aim") == aim
				&& (int)Reflect.get(mech(),"bursts") == 1), "第二轮不追踪新位置");
		move(h,aim);
		advance(h,1);
		h.check(h.get(() -> "-4".equals(Dungeon.hero.buff(DwarfMech.Shredded.class).iconTextDisplay())
				&& marks() == 0 && pending(mech()).equals("null")), "第三轮仍是双发，结束清理瞄准");
		h.screenshot("burst-finished");
		h.world("在击退弹命中范围内放入炸弹", () -> {
			PrimedBomb bomb = new PrimedBomb();
			bomb.pos=aim+1;
			GameScene.add(bomb, 1);
		});
		advance(h,1);
		h.check(h.get(() -> pending(mech()).equals("SHELL") && marks() == 9), "击退弹预警");
		h.screenshot("shell");
		advance(h,1);
		h.check(h.get(() -> pending(mech()).equals("SHELL") && marks() == 9), "飞行时预警仍在");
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
			Reflect.set(Dungeon.hero,"defenseSkill",0);
		});
		move(h,h.get(() -> mech().pos+4*Dungeon.level.width()));
		advance(h,1);
		h.check(h.get(() -> mech().distance(Dungeon.hero) == 1 && mech().buff(DwarfMech.HookCooldown.class) != null),
				"相隔三格触发钩爪并拉至身旁，距离 " + h.get(() -> mech().distance(Dungeon.hero)));
		advance(h,1);
		int bombCell = h.get(() -> find(PrimedBomb.class).pos);
		h.world("隔离四回合引信", () -> {
			find(PrimedBomb.class).beckon(Dungeon.hero.pos);
			h.check(find(PrimedBomb.class).remaining()==4, "四格亮灯");
			Buff.prolong(mech(),Paralysis.class,10);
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
