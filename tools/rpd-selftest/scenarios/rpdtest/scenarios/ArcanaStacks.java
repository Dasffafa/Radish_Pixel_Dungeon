package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Insight;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Insight.MindEyeTracker;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Reaping;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class ArcanaStacks implements Scenario {

	public String describe() { return "收割和心眼积累、命中、摘戒、魔免与存读"; }

	private static Sword held() { return (Sword) Dungeon.hero.belongings.equippedWeapon(); }

	private void checkEye(H h, Hero hero, Sword sword, int chance, long seed, boolean critical) {
		MindEyeTracker eye = Insight.trackerFor(hero, sword);
		eye.stacks = chance / 5;
		eye.critChance = chance;
		eye.critDamage = eye.stacks * 0.1f;
		Random.pushGenerator(seed);
		try {
			AttackBundle.CriticalRoll hit = AttackBundle.rollCritical(hero, new Rat(), 100);
			h.check(hit.critical == critical && (hero.buff(MindEyeTracker.class) == null) == critical,
					"心眼基础 " + chance + "%，种子 " + seed + "，应暴击 " + critical);
			if (!hit.critical) {
				h.check(eye.critChance == Math.min(60, chance + 5)
						&& Math.abs(eye.critDamage - (chance / 5 + 1) * 0.1f) < 0.001f, "不永久写入倍率或额外暴击伤害");
			}
		} finally {
			Random.popGenerator();
			Buff.detach(hero, MindEyeTracker.class);
		}
	}

	private static long seed(float min, float max) {
		for (long seed = 0; seed < 10000; seed++) {
			Random.pushGenerator(seed);
			float roll = 100 * Random.Float();
			Random.popGenerator();
			if (roll > min && roll < max) return seed;
		}
		throw new AssertionError("无对应掷点");
	}

	public void run(H h) {
		Arena.start(h);
		h.world("一血条件、层数上限与可见增益", () -> {
			Hero hero = Dungeon.hero;
			Sword sword = new Sword();
			sword.identify();
			sword.enchant(new Reaping());
			hero.belongings.setWeapon(sword);
			int base = sword.displayDamage(true);
			Rat rat = new Rat();
			rat.HP = 2;
			h.check(sword.proc(hero, rat, 10) == 10, "两血不收割");
			rat.HP = 1;
			for (int n = 1; n <= 12; n++) {
				h.check(sword.proc(hero, rat, 10) == 10 + Math.min(n, 10), "不戴戒指第 " + n + " 次");
			}
			RingOfArcana ring = new RingOfArcana();
			ring.level(4);
			hero.belongings.ring = ring;
			ring.activate(hero);
			h.check(sword.proc(hero, rat, 10) == 23, "先累计、后取整，+4 奥术收割十层加 13");
			h.check(sword.displayDamage(true) == base + 10 && !sword.enchantment.weaponDesc().contains("13"),
					"未鉴定戒指隐藏额外收益");
			ring.identify();
			h.check(sword.displayDamage(true) == base + 13 && sword.enchantment.weaponDesc().contains("13"),
					"收割面板与说明同步");
			ring.level(18);
			h.check(sword.proc(hero, rat, 10) == 25 && sword.enchantment.weaponDesc().contains("10/10"),
					"收益最多加 15，仍只有十层");
			Buff.affect(hero, MagicImmune.class, 5f);
			h.check(sword.displayDamage(true) == base && sword.proc(hero, rat, 10) == 10, "魔免暂停收割");
			Buff.detach(hero, MagicImmune.class);
		});
		h.saveAndReload();
		h.world("换戒和心眼触发", () -> {
			Hero hero = Dungeon.hero;
			Sword sword = held();
			RingOfArcana ring = (RingOfArcana) hero.belongings.ring;
			Rat rat = new Rat();
			h.check(sword.proc(hero, rat, 10) == 25, "读档保留十层和当前戒指");
			ring.onLoss(hero);
			hero.belongings.ring = null;
			h.check(sword.proc(hero, rat, 10) == 20, "摘戒仍为十层，不留额外伤害");
			sword.enchant(new Insight());
			float base = hero.baseCritSkill() + sword.critChanceBonus(hero, rat, rat.surprisedBy(hero));
			long mid = seed(base + 32, base + 38);
			checkEye(h, hero, sword, 30, mid, false);
			hero.belongings.ring = ring;
			ring.activate(hero);
			checkEye(h, hero, sword, 30, mid, true);
			checkEye(h, hero, sword, 50, seed(base + 62, base + 72), false);
			MindEyeTracker eye = Insight.trackerFor(hero, sword);
			eye.stacks = 6;
			eye.critChance = 30;
			eye.critDamage = 0.6f;
			h.check(eye.desc().contains("+45%"), "已鉴定奥术显示当前暴击率");
		});
		h.saveAndReload();
		h.world("心眼读档与摘戒", () -> {
			Hero hero = Dungeon.hero;
			MindEyeTracker eye = hero.buff(MindEyeTracker.class);
			h.checkFatal(eye != null && eye.critChance == 30 && eye.desc().contains("+45%"), "读档只存原始积累");
			hero.belongings.ring.onLoss(hero);
			hero.belongings.ring = null;
			h.check(eye.desc().contains("+30%") && eye.desc().contains("+0.6"), "摘戒恢复原始暴击率，倍率不变");
		});
	}
}
