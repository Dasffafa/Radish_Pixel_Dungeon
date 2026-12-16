package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Drowsy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifeLink;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfDestruction;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.Endure;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CapeOfThorns;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class DestructionPulse implements Scenario {
	public String describe() { return "破灭之戒按当前生命结算，并在反伤致死时取消整轮"; }

	public void run(H h) {
		Arena.start(h);
		Rat first = Arena.dummy(h, Arena.c(9, 10));
		Rat second = Arena.dummy(h, Arena.c(11, 10));
		Rat immune = Arena.dummy(h, Arena.c(10, 11));
		Rat partner = Arena.dummy(h, Arena.c(10, 9));
		h.world("伤害、反伤和取消", () -> {
			partner.alignment = Char.Alignment.ALLY;
			Hero hero = Dungeon.hero;
			RingOfDestruction ring = new RingOfDestruction();
			hero.belongings.ring = ring;
			ring.activate(hero);
			Buff.affect(immune, ChampionEnemy.AntiMagic.class);
			Dungeon.observe();
			RingOfDestruction.Destruction tick = hero.buff(RingOfDestruction.Destruction.class);
			CapeOfThorns cape = new CapeOfThorns();
			hero.belongings.artifact = cape;
			cape.activate(hero);
			Endure.EndureTracker endure = Buff.affect(hero, Endure.EndureTracker.class);
			first.HP = first.HT = 14000;
			hero.HP = 1;
			hero.talents.get(2).put(Talent.BEN_WORK, 1);
			Buff.affect(hero, Drowsy.class);
			Buff.affect(hero, LifeLink.class).object = second.id();
			tick.act();
			h.check(hero.buff(Talent.SlowHealingDeadCooldown.class) == null && hero.buff(Drowsy.class) != null,
					"取消不触发治疗冷却或解除睡意");
			h.check(second.HP == 500, "取消不伤害生命链接伙伴");
			h.check(endure.damageBonus == 0 && Reflect.<Integer>get(cape, "charge") == 0, "取消不为忍耐或披风充能");
			endure.detach();
			Buff.detach(hero, LifeLink.class);
			Buff.detach(hero, Drowsy.class);
			hero.talents.get(2).remove(Talent.BEN_WORK);
			first.HP = 400;
			second.HP = 300;
			hero.HP = 1;
			tick.act();
			h.check(first.HP == 400 && second.HP == 300 && hero.HP == 1, "致死时多个目标全部取消");
			hero.HP = 2;
			Buff.affect(hero, Doom.class);
			tick.act();
			h.check(first.HP == 400 && second.HP == 300 && hero.HP == 2, "放大后致死也取消");
			Buff.detach(hero, Doom.class);
			hero.HP = 1;
			Buff.affect(hero, Barrier.class).setShield(1);
			tick.act();
			h.check(hero.HP == 1 && hero.shielding() == 0, "有盾能承受反伤");
			h.check(first.HP == 388 && second.HP == 291 && immune.HP == 500, "按当前血量且跳过敌法");
			hero.HP = 100;
			tick.act();
			h.check(first.HP == 377 && second.HP == 283 && hero.HP == 99, "21 和 19 点合计反伤 2 点");
			ring.level(10);
			first.HP = 100;
			second.HP = 1;
			tick.act();
			h.check(first.HP == 87 && hero.HP == 99, "十级灼烧 13% 且免疫者不计反伤");
			hero.fieldOfView[first.pos] = false;
			tick.act();
			h.check(second.isAlive(), "累计不足一点不提前扣血");
			tick.act();
			h.check(!second.isAlive(), "小数累计到一点可击杀");
			hero.fieldOfView[first.pos] = true;
			first.HP = 1000;
			Buff.affect(hero, LifeLink.class).object = partner.id();
			Buff.affect(hero, Drowsy.class);
			tick.act();
			h.check(hero.HP == 95 && partner.HP == 496 && first.HP == 870, "成功时链接双方各分摊一次且不灼烧友军");
			h.check(hero.buff(Drowsy.class) == null, "成功时正常解除睡意");
			h.check(Reflect.<Integer>get(cape, "charge") == 3, "成功时按七点反伤充能一次");
		});
	}
}
