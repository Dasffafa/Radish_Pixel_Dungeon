package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Midas;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import rpdtest.H;
import rpdtest.Scenario;

public class ArcanaGold implements Scenario {
	public String describe() { return "点金按本次扣血量结算，护盾、溢出伤害、同时发生的攻击与单击上限"; }

	private static AttackBundle hit(Sword sword, Rat rat, int damage) {
		return new AttackBundle(Dungeon.hero, rat,
				new DamageInfo(damage, DamageType.PHYSICAL_NO_ARMOR, Dungeon.hero, sword, Dungeon.hero),
				sword, null, null, null);
	}

	private static int earn(Sword sword, Rat rat, int damage) {
		Hero hero = Dungeon.hero;
		int coins = Dungeon.gold;
		AttackBundle bundle = hit(sword, rat, damage);
		AttackBundle old = AttackBundle.begin(bundle);
		try {
			sword.proc(hero, rat, damage);
			bundle.applyToTarget();
		} finally {
			AttackBundle.end(old);
		}
		return Dungeon.gold - coins;
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		Rat rat = Arena.dummy(h, Arena.c(11, 10));
		Rat other = Arena.dummy(h, Arena.c(12, 10));
		h.world("记录每一击的实际扣血与金币", () -> {
			Hero hero = Dungeon.hero;
			Sword sword = new Sword();
			sword.identify();
			sword.enchant(new Midas());
			hero.belongings.setWeapon(sword);
			int balance = Dungeon.gold;
			int total = Statistics.goldCollected;
			h.check(earn(sword, rat, 30) == 10, "无戒指，零级武器打三十得十金");
			AttackBundle outer = hit(sword, rat, 30);
			AttackBundle old = AttackBundle.begin(outer);
			int before = Dungeon.gold;
			try {
				sword.proc(hero, rat, 30);
				h.check(earn(sword, other, 12) == 4, "内层攻击独立计价");
				outer.applyToTarget();
			} finally {
				AttackBundle.end(old);
			}
			h.check(Dungeon.gold - before == 14, "内层攻击没有冲掉外层收益");
			RingOfArcana ring = new RingOfArcana();
			ring.level(4);
			hero.belongings.ring = ring;
			ring.activate(hero);
			h.check(earn(sword, rat, 30) == 22, "奥术增强收益，最后统一取整");
			h.check(earn(sword, rat, 2) == 1, "小额不提前取整");
			h.check(earn(sword, rat, 0) == 0, "零伤害不发钱");
			Buff.affect(rat, Barrier.class).setShield(35);
			h.check(earn(sword, rat, 30) == 0, "完全被盾挡住不发钱");
			h.check(earn(sword, rat, 35) == 22, "只按穿过盾的三十点算");
			rat.HP = 3;
			h.check(earn(sword, rat, 70) == 2, "击杀只按最后三点算");
			AttackBundle stopped = hit(sword, other, 30);
			old = AttackBundle.begin(stopped);
			try {
				sword.proc(hero, other, 30);
			} finally {
				AttackBundle.end(old);
			}
			int start = Dungeon.gold;
			hit(sword, other, 30).applyToTarget();
			h.check(Dungeon.gold == start, "被打断的点金不会误奖下一击");
			hero.STR = 22;
			int hp = other.HP;
			hero.attack(other, 1f, 10, Float.POSITIVE_INFINITY);
			int lost = hp - other.HP;
			h.check(lost > 0 && Dungeon.gold - start == Math.min(50, Math.round(lost * RingOfArcana.enchantPowerMultiplier(hero) / 3f)),
					"实际攻击链按扣血记账");
			sword.level(6);
			h.check(earn(sword, other, 120) == 50, "单次最多五十金");
			h.check(Statistics.goldCollected - total == Dungeon.gold - balance, "金币计入统计一次");
		});
	}
}
