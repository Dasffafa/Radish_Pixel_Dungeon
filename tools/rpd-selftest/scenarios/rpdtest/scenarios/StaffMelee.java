package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.AfterImage.AnotabsoluteEvasion;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class StaffMelee implements Scenario {
	public String describe() { return "战斗法师近战只触发一次杖芯，短棍格斗按各级概率生效"; }

	private static class CounterWand extends WandOfMagicMissile {
		int hits;

		@Override public void onHit(MagesStaff staff, Char attacker, Char defender, int damage) {
			hits++;
		}
	}

	private long seedFor(int roll) {
		for (long seed = 0; seed < 10000; seed++) {
			Random.pushGenerator(seed);
			try {
				if (Random.Int(100) == roll) return seed;
			} finally {
				Random.popGenerator();
			}
		}
		throw new AssertionError("找不到临界判定 " + roll);
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.MAGE);
		Rat rat = Arena.dummy(h, Arena.c(11, 10));
		h.world("老魔杖近战", () -> {
			Hero hero = Dungeon.hero;
			CounterWand wand = new CounterWand();
			MagesStaff staff = new MagesStaff(wand);
			staff.identify();
			hero.belongings.weapon = staff;
			wand.curCharges = 1;
			wand.partialCharge = 0f;
			h.require(hero.attack(rat, 1, 0, Char.INFINITE_ACCURACY), "普通法师命中");
			h.check(wand.hits == 0 && wand.partialCharge == 0, "普通法师不触发战法效果");

			hero.subClass = HeroSubClasses.BATTLEMAGE;
			Talent.initSubclassTalents(hero);
			hero.powerOfImp = true;
			Talent.initT4Talents(hero);
			h.require(hero.attack(rat, 1, 0, Char.INFINITE_ACCURACY), "战斗法师命中");
			h.check(wand.hits == 1 && wand.partialCharge == 0.5f, "一次效果，半点充能，实际 " + wand.hits + " 次，" + wand.partialCharge);
			wand.curCharges = wand.maxCharges;
			wand.partialCharge = 0;
			hero.attack(rat, 1, 0, Char.INFINITE_ACCURACY);
			h.check(wand.hits == 2 && wand.partialCharge == 0, "满充能仍触发一次，不储存额外充能");

			hero.subClass = HeroSubClasses.ARTIFICER;
			for (int rank = 1; rank <= 4; rank++) {
				hero.upgradeTalent(Talent.WAND_DODGE);
				h.require(hero.pointsInTalent(Talent.WAND_DODGE) == rank, "短棍格斗 +" + rank);
				int chance = 5 + 5 * rank;
				for (int roll : new int[]{chance - 1, chance}) {
					Buff.detach(hero, AnotabsoluteEvasion.class);
					Random.pushGenerator(seedFor(roll));
					try {
						int actual = staff.proc(hero, rat, 10);
						h.check(actual == 10 + 2 * rank && (hero.buff(AnotabsoluteEvasion.class) != null) == (roll < chance),
								"物伤和闪避 +" + rank + "，判定 " + roll);
					} finally {
						Random.popGenerator();
					}
				}
			}
			Buff.detach(hero, AnotabsoluteEvasion.class);
			h.check(staff.proc(rat, hero, 10) == 10 && hero.buff(AnotabsoluteEvasion.class) == null, "其他持杖者不借用英雄天赋");
			hero.talents.get(3).put(Talent.MAGIC_STICK, 1);
			h.check(new MagesStaff().proc(hero, rat, 10) == 10, "旧天赋遇到空老魔杖也能正常近战");
		});
	}
}
