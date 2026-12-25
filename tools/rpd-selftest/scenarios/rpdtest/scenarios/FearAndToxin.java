package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LegendaryFelon;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Chibayari;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Sprouted_Potato.Potato_Poison;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.LockChain;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Spear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class FearAndToxin implements Scenario {
	public String describe() { return "恐惧限制长柄武器和锁链，满血时按自然恢复节奏代谢毒素"; }

	public void run(H h) {
		Arena.start(h);
		LegendaryFelon boss = h.spawn(new LegendaryFelon(), h.heroPos() + 2);
		h.world("恐惧与攻击距离", () -> {
			Hero hero = Dungeon.hero;
			hero.belongings.weapon = new Spear();
			Reflect.set(hero, "enemy", boss);
			h.require(hero.canAttack(boss), "长矛可达两格");
			h.check(!blocked(hero), "未恐惧可攻击");
			Terror fear = Buff.prolong(hero, Terror.class, 8f);
			fear.object = boss.id();
			h.check(blocked(hero), "两格长矛仍属近战");
			hero.belongings.weapon = new Chibayari();
			h.check(blocked(hero), "传承千叶枪仍属近战");
			hero.belongings.weapon = new LockChain();
			HeroAction.Attack attack = new HeroAction.Attack(boss);
			hero.ready = false;
			hero.curAction = attack;
			Reflect.call(hero, "actAttack", new Class<?>[]{HeroAction.Attack.class}, attack);
			h.check(hero.ready && hero.curAction == null && boss.pos == hero.pos + 2, "锁链拉人前取消攻击并归还操作权");
			hero.belongings.thrownWeapon = new ThrowingStone();
			h.check(!blocked(hero), "投掷武器不受影响");
			hero.belongings.thrownWeapon = null;
			fear.detach();
			h.check(!blocked(hero), "恐惧结束");
		});
		h.world("满血代谢", () -> {
			Hero hero = Dungeon.hero;
			Regeneration regen = hero.buff(Regeneration.class);
			Hunger hunger = hero.buff(Hunger.class);
			hero.updateHT(false);
			int max = hero.HT;
			Potato_Poison poison = Buff.affect(hero, Potato_Poison.class);
			poison.harden(3);
			hero.HP = hero.HT;
			Reflect.set(hunger, "level", hunger.getMaxHunger());
			regen.act();
			h.check(hero.isStarving() && poison.level() == 3, "饥饿不代谢");
			hunger.satisfy(10000);
			Buff.prolong(hero, HealingBlocked.class, 4f);
			regen.act();
			h.check(!hero.isStarving() && poison.level() == 3, "禁疗不代谢");
			Buff.detach(hero, HealingBlocked.class);
			Buff.affect(hero, LockedFloor.class).removeTime(100);
			regen.act();
			h.check(poison.level() == 3, "锁层停回时不代谢");
			Buff.detach(hero, LockedFloor.class);
			regen.act();
			h.check(poison.level() == 2 && hero.HT == max - 2 && hero.HP == hero.HT, "满血恢复上限后正常回血");
			hero.HP -= 2;
			regen.act();
			h.check(poison.level() == 2 && hero.HP == hero.HT - 1, "保留半点进度，单次只回一点血");
			for (int i = 0; i < 3; i++) regen.act();
			h.check(hero.buff(Potato_Poison.class) == null && hero.HT == max && hero.HP == max, "毒素完全解除");
		});
	}

	private static boolean blocked(Hero hero) {
		return Reflect.call(hero, "fearBlocksMelee", new Class<?>[0]);
	}
}
