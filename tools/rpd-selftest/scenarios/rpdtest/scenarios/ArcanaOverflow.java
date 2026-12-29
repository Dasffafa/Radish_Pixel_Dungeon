package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Combos;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Distortion;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Flawless;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.FlowingLight;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Rainstorm;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class ArcanaOverflow implements Scenario {

	public String describe() { return "奥术增幅超过必定触发后，扭曲、流光、无瑕、暴雨和连击的额外收益"; }

	public static class Striker extends Rat {
		@Override public int damageRoll() { return 20; }
	}

	public static class Target extends Rat {
		int hits, first, later;
		@Override public void damage(DamageInfo hit) {
			if (hits++ == 0) first = hit.getBaseDamage();
			else later = hit.getBaseDamage();
			super.damage(hit);
		}
	}

	private static long seed(float low, float high) {
		for (int n = 0; n < 10000; n++) {
			Random.pushGenerator(n);
			float roll = Random.Float();
			Random.popGenerator();
			if (roll >= low && roll < high) return n;
		}
		throw new AssertionError("找不到指定区间");
	}

	private void distort(H h, Hero hero, Sword sword, Rat rat, long seed, int expected) {
		sword.enchant(new Distortion());
		Random.pushGenerator(seed);
		try {
			sword.proc(hero, rat, 100);
			Distortion.Distorted status = rat.buff(Distortion.Distorted.class);
			float turns = status == null ? 0 : status.cooldown();
			h.check(turns == expected, "扭曲持续 " + expected + " 回合，实际 " + turns);
			if (status != null) status.detach();
		} finally {
			Random.popGenerator();
		}
	}

	private void haste(H h, Hero hero, Sword sword, Rat rat, long seed, float extra) {
		sword.enchant(new FlowingLight());
		float duration = 1f + 1.5f / Math.max(0.4f, sword.delayFactor(hero)) + extra;
		Random.pushGenerator(seed);
		try {
			sword.proc(hero, rat, 100);
			Haste buff = hero.buff(Haste.class);
			h.check(buff != null && Math.abs(buff.cooldown() - duration) < 0.001f,
					"流光极速额外 " + extra + " 回合");
			sword.proc(hero, rat, 100);
			h.check(buff != null && buff == hero.buff(Haste.class) && buff.cooldown() <= duration + 0.001f,
					"流光只刷新，不累加");
			Buff.detach(hero, Haste.class);
		} finally {
			Random.popGenerator();
		}
	}

	private void cleanse(H h, Hero hero, Sword sword, Rat rat, long seed, int hp, int expected) {
		sword.enchant(new Flawless());
		hero.HP = hp;
		Buff.affect(hero, Weakness.class);
		Buff.affect(hero, Cripple.class);
		Buff.affect(hero, Vulnerable.class);
		Random.pushGenerator(seed);
		try {
			sword.proc(hero, rat, 100);
			int removed = (hero.buff(Weakness.class) == null ? 1 : 0) + (hero.buff(Cripple.class) == null ? 1 : 0)
					+ (hero.buff(Vulnerable.class) == null ? 1 : 0);
			h.check(removed == expected, "无瑕在 " + hp + " 血时驱散 " + expected + " 项，实际 " + removed);
		} finally {
			Random.popGenerator();
			Buff.detach(hero, Weakness.class);
			Buff.detach(hero, Cripple.class);
			Buff.detach(hero, Vulnerable.class);
			hero.HP = hero.HT;
		}
	}

	public void run(H h) {
		Arena.start(h);
		Rat rat = Arena.dummy(h, Arena.c(11, 10));
		Rat other = Arena.dummy(h, Arena.c(12, 10));
		Rat friend = Arena.dummy(h, Arena.c(12, 9));
		Striker striker = h.spawn(new Striker(), Arena.c(8, 10));
		Target target = h.spawn(new Target(), Arena.c(7, 10));
		long low = seed(0, 0.03f), high = seed(0.91f, 1f);
		h.world("基础、部分溢出与封顶", () -> {
			Hero hero = Dungeon.hero;
			hero.STR = 18;
			Sword sword = new Sword();
			sword.identify();
			hero.belongings.setWeapon(sword);
			friend.alignment = Char.Alignment.ALLY;
			distort(h, hero, sword, rat, high, 0);
			distort(h, hero, sword, rat, low, 5);
			haste(h, hero, sword, rat, low, 0);
			cleanse(h, hero, sword, rat, low, 150, 1);
			cleanse(h, hero, sword, rat, low, 225, 3);
			RingOfArcana ring = new RingOfArcana();
			ring.level(10);
			hero.belongings.ring = ring;
			ring.activate(hero);
			float power = RingOfArcana.enchantPowerMultiplier(hero);
			for (Weapon.Enchantment enchant :
					new Weapon.Enchantment[]{
						new Rainstorm(), new Distortion(), new Combos(), new FlowingLight(), new Flawless()}) {
				sword.enchant(enchant);
				hero.HP = 150;
				h.check(enchant.weaponDesc().equals(enchant.desc()), "未鉴定戒指不显示额外效果 " + enchant.getClass().getSimpleName());
			}
			ring.identify();
			h.check(sword.enchantment.weaponDesc().contains("100%"), "无瑕在已鉴定戒指和低血时提示额外驱散");
			hero.HP = hero.HT;
			h.check(sword.enchantment.weaponDesc().equals(sword.enchantment.desc()), "无瑕高血时仍只显示全部驱散");
			h.require(power > 5.2f && power < 6.1f, "部分溢出");
			distort(h, hero, sword, rat, low, 6);
			distort(h, hero, sword, rat, high, 5);
			haste(h, hero, sword, rat, high, (0.25f * power - 1f) / 2f);
			ring.level(4);
			cleanse(h, hero, sword, rat, low, 150, 2);
			cleanse(h, hero, sword, rat, high, 150, 1);
			ring.level(20);
			distort(h, hero, sword, rat, high, 6);
			haste(h, hero, sword, rat, low, 0.5f);
			cleanse(h, hero, sword, rat, high, 150, 2);
			cleanse(h, hero, sword, rat, high, 225, 3);
			Buff.affect(hero, MagicImmune.class);
			distort(h, hero, sword, rat, low, 0);
			Buff.detach(hero, MagicImmune.class);

			sword.enchant(new Rainstorm());
			h.check(sword.enchantment.weaponDesc().contains("22.5%"), "已知的暴雨溢出上限");
			sword.proc(hero, rat, 200);
			h.check(rat.HP == 455 && other.HP == 455, "新淹地面后的暴雨溅射封顶为 22.5%，含主目标");
			h.check(friend.HP == 500 && hero.HP == hero.HT, "不溅射友军与攻击者");
			sword.proc(hero, rat, 200);
			h.check(rat.HP == 455 && other.HP == 455, "没有新水格时不再溅射");

			striker.state = striker.PASSIVE;
			target.state = target.PASSIVE;
			target.HP = target.HT = 2000;
			Combos combos = new Combos() {
				@Override protected float procChanceMultiplier(Weapon source, Char ch) { return 5; }
			};
			for (int n = 0; n < 32 && target.hits < 2; n++) {
				target.hits = 0;
				combos.proc(sword, striker, target, 100);
			}
			h.check(target.hits >= 2 && target.first == 15 && target.later == 10,
					"连击只强化首段，实际 " + target.first + " / " + target.later);
		});
	}
}
