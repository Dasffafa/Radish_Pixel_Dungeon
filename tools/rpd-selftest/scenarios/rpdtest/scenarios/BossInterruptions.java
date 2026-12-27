package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.CleansingDart;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DragonOrb;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.*;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTerror;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import static rpdtest.scenarios.RegionBossSupport.*;

public class BossInterruptions implements Scenario {
	public String describe() { return "苏醒时机、蓄力免控、宝珠打断与预警清理"; }
	private static CaveDragon dragon() { return find(CaveDragon.class); }

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "RANGEBOSS");
		h.setHeroHP(1500,1500);
		h.give(new Pickaxe());
		h.gotoLevel(18,DragonBossLevel.class);
		int c=h.get(() -> dragon().pos);
		int width=h.get(() -> Dungeon.level.width());
		h.fillTerrain(c%width-5,c/width-5,c%width+5,c/width+5,Terrain.EMPTY);
		move(h,c+4);
		h.require(h.get(() -> Dungeon.level.heroFOV[c]), "巨龙在卷轴作用范围内");
		h.useAndWait(h.give(new ScrollOfRage()), Scroll.AC_READ);
		h.check(h.get(() -> dragon().isDormant() && dragon().state==dragon().SLEEPING && dragon().pos==c
				&& dragon().buff(Amok.class)==null && pending(dragon()).equals("null") && !Dungeon.level.locked),
				"狂怒卷轴不能让沉睡的巨龙跳过苏醒过程");
		h.useAndWait(h.give(new ScrollOfTerror()), Scroll.AC_READ);
		h.check(h.get(() -> dragon().isDormant() && dragon().state==dragon().SLEEPING && dragon().pos==c
				&& dragon().buff(Terror.class)==null && !Dungeon.level.locked), "恐惧卷轴不会让沉睡的巨龙离巢");
		h.world("强制选中英雄", () -> dragon().aggro(Dungeon.hero));
		advance(h,1);
		h.check(h.get(() -> dragon().isDormant() && dragon().state==dragon().SLEEPING && marks()==0),
				"直接改变目标也不能绕过苏醒预警");
		h.input("在苏醒范围外攻击", () -> {
			hit(dragon(),10);
			Dungeon.hero.spendAndNext(1f);
		});
		h.waitReady();
		h.check(h.get(() -> pending(dragon()).equals("AWAKEN") && (int) Reflect.get(dragon(),"windup")==2),
				"被远程唤醒后仍有两回合预警");
		h.saveAndReload();
		advance(h,1);
		h.check(h.get(() -> pending(dragon()).equals("AWAKEN") && (int) Reflect.get(dragon(),"windup")==1),
				"还剩一回合");
		advance(h,1);
		h.check(h.get(() -> pending(dragon()).equals("null") && Dungeon.hero.HP == 1500 && marks()==0),
				"锁定范围外没有受伤");
		DragonPowers.prime(h,"ROCKS",0);
		h.world("免疫恐惧、睡眠与定命，蓄力时免疫控制", () -> {
			CaveDragon d = dragon();
			Buff.prolong(d, Terror.class, 8).object = Dungeon.hero.id();
			Buff.prolong(d, Sleep.class, 8);
			Buff.affect(d, Doom.class);
			Buff.affect(d, MagicalSleep.class);
			Buff.prolong(d, Paralysis.class, 8);
			Buff.prolong(d, Roots.class, 8);
			Buff.prolong(d, Vertigo.class, 8);
			Buff.prolong(d, Frost.class, 8);
			h.check(d.buff(Terror.class) == null && d.buff(Sleep.class) == null && d.buff(Doom.class) == null
					&& d.buff(MagicalSleep.class) == null && !d.rooted && d.paralysed == 0
					&& d.buff(Vertigo.class) == null && d.buff(Frost.class) == null, "免控不留下计数");
			h.require(pending(d).equals("ROCKS") && d.state == d.HUNTING, "控制没有打断落石雨");
			d.clearEnemy();
			h.check(pending(d).equals("ROCKS") && d.getEnemy() == null, "丢失目标仍按原预警施放");
		});
		h.saveAndReload();
		h.check(h.get(() -> marks() > 0 && pending(dragon()).equals("ROCKS")
				&& (int)Reflect.get(dragon(), "windup") == 2), "读档保留原预警和两回合蓄力");
		h.world("净化飞镖命中后的延迟失去目标", () -> {
			CaveDragon d = dragon();
			new CleansingDart().proc(Dungeon.hero, d, 1);
			hit(d, 1);
		});
		advance(h, 1);
		h.check(h.get(() -> pending(dragon()).equals("ROCKS") && marks() > 0
				&& (int)Reflect.get(dragon(), "windup") == 1), "净化飞镖不能打断石雨，仍剩一个回合");
		h.throwAt(h.give(new DragonOrb()), c);
		h.frames(8);
		h.world("宝珠打断后不再易伤", () -> {
			CaveDragon d = dragon();
			h.check(marks() == 0 && pending(d).equals("null") && d.baseEvasion() == 0, "打断后不残留红格");
			int before = d.HP;
			Buff.detach(d, Barrier.class);
			hit(d, 10);
			h.check(d.HP == before-10, "打断后承伤正常");
			Buff.prolong(d, Roots.class, 3);
			h.check(d.rooted, "没有蓄力时普通控制仍生效");
		});
		h.saveAndReload();
		h.check(h.get(() -> marks() == 0 && pending(dragon()).equals("null")), "中断后重载无旧技能");
		h.gotoLevel(18, DragonBossLevel.class);
		int nest = h.get(() -> dragon().pos);
		h.setTerrain(nest+1,Terrain.EMPTY);
		move(h,nest+1);
		int hp = h.get(() -> Dungeon.hero.HP);
		h.input("长动作中唤醒", () -> {
			hit(dragon(), 1);
			Dungeon.hero.spendAndNext(6);
		});
		h.waitReady();
		h.check(h.get(() -> pending(dragon()).equals("AWAKEN") && marks()>0 && Dungeon.hero.HP==hp),
				"长动作中触发苏醒时仍有避让机会");
	}
}
