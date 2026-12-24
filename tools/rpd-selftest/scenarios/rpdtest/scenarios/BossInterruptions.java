package rpdtest.scenarios;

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
	public String describe() { return "远程苏醒的两回合与恐惧、沉睡、中断后的蓄力清理"; }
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
		DragonPowers.prime(h,"METEORS",0);
		h.world("恐惧打断", () -> {
			Buff.prolong(dragon(),Terror.class,8).object = Dungeon.hero.id();
			h.require(dragon().state == dragon().FLEEING, "恐惧生效");
			h.check(pending(dragon()).equals("null"), "恐惧中断技能");
			int before = dragon().HP;
			hit(dragon(),10);
			h.check(dragon().HP == before-10, "打断后不再承受双倍伤害");
		});
		h.frames(8);
		h.check(h.get(RegionBossSupport::marks) == 0, "打断后不残留红格");
		h.saveAndReload();
		h.check(h.get(() -> marks()==0 && pending(dragon()).equals("null")), "中断后重载无旧技能");
		h.check(h.get(() -> !dragon().isDormant() && dragon().buff(Terror.class)!=null), "读档保留苏醒后的恐惧");
		h.world("重新追击", () -> {
			Buff.detach(dragon(), Terror.class);
			dragon().aggro(Dungeon.hero);
		});
		DragonPowers.prime(h,"ROCKS",0);
		h.world("失去目标",() -> dragon().clearEnemy());
		h.frames(6);
		h.check(h.get(() -> marks()==0 && pending(dragon()).equals("null")), "清空目标不残留预警");
		h.world("恢复攻击",() -> dragon().aggro(Dungeon.hero));
		DragonPowers.prime(h,"BREATH",0);
		h.world("陷入睡眠",() -> Buff.prolong(dragon(),Sleep.class,8));
		h.frames(6);
		h.check(h.get(() -> marks()==0 && pending(dragon()).equals("null")), "睡眠中断吐息");
		h.gotoLevel(18, DragonBossLevel.class);
		move(h,h.get(() -> dragon().pos+1));
		int hp=h.get(() -> Dungeon.hero.HP);
		advance(h,6);
		h.check(h.get(() -> pending(dragon()).equals("AWAKEN") && marks()>0 && Dungeon.hero.HP==hp),
				"长动作中触发苏醒时仍有避让机会");
	}
}
