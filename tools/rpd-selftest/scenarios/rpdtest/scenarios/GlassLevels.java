package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Berserk;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlessAWP;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.mage.WildMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.RiverCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class GlassLevels implements Scenario {
	public String describe() { return "塑形玻璃、神赐之礼、狂野魔法和狂热施法的等级与怒气"; }

	public void run(H h) {
		Arena.start(h);
		WandOfMagicMissile wand = h.give(new WandOfMagicMissile());
		h.world("等级保底与临时增益", () -> {
			Hero hero = Dungeon.hero;
			Dagger blade = new Dagger();
			ClothArmor armor = new ClothArmor();
			hero.belongings.setWeapon(blade);
			hero.belongings.armor = armor;
			hero.talents.get(2).put(Talent.GIFT, 4);
			Buff.prolong(hero, Bless.class, 5f);
			h.check(blade.buffedLvl() == 7 && armor.buffedLvl() == 7, "未携带玻璃时的祝福保底");
			RiverCrystal glass = new RiverCrystal();
			h.require(glass.collect(), "获得塑形玻璃");
			for (int i = 0; i <= 3; i++) {
				glass.level(i);
				int expect = 7 + glass.virtualLevel();
				h.check(blade.buffedLvl() == expect && armor.buffedLvl() == expect,
						"玻璃+" + i + " 武器/护甲 " + blade.buffedLvl() + "/" + armor.buffedLvl() + " 应为 " + expect);
			}
			Buff.affect(hero, BlessAWP.WeaponGetReady.class);
			Buff.affect(hero, BlessAWP.ArmorGetReady.class);
			h.check(blade.buffedLvl() == 10 && armor.buffedLvl() == 10, "武器与护甲祝福额外加一级");
			h.check(blade.level() == 0 && armor.level() == 0, "没有写回实际等级");
			Buff.detach(hero, Bless.class);
			hero.talents.get(2).remove(Talent.GIFT);
			glass.level(0);
			h.require(wand.buffedLvl() == 1, "玻璃提升法杖");
			Buff.affect(hero, WildMagic.WildMagicTracker.class);
			h.check(wand.buffedLvl() == 3, "狂野魔法提升至3，实际 " + wand.buffedLvl());
			glass.level(3);
			h.check(wand.buffedLvl() == 3, "狂野魔法有等级上限");
			Buff.detach(hero, WildMagic.WildMagicTracker.class);
			WandOfMagicMissile source = new WandOfMagicMissile();
			source.level(8);
			Buff.affect(hero, WandOfMagicMissile.MagicCharge.class, 5f).setup(source);
			h.check(wand.buffedLvl() == 8, "魔力强化取较高等级，实际 " + wand.buffedLvl());
			Buff.detach(hero, WandOfMagicMissile.MagicCharge.class);

			Berserk rage = Buff.affect(hero, Berserk.class);
			for (int rank : new int[]{2, 3}) {
				hero.talents.get(2).put(Talent.FANATICISM_MAGIC, rank);
				float threshold = rank == 2 ? 0.75f : 0.5f;
				Reflect.set(rage, "power", threshold - 0.001f);
				h.check(wand.buffedLvl() == 2, "未达门槛不升级");
				Reflect.set(rage, "power", threshold);
				h.check(rage.WandBuffedLvl() == 1 && wand.buffedLvl() == 3, "刚好达到门槛 " + threshold);
			}
			Reflect.set(rage, "power", 1f);
			h.check(wand.buffedLvl() == 4, "满怒气和玻璃各加两级，实际 " + wand.buffedLvl());
			for (int i = 0; i < 4; i++) {
				glass.level(i);
				int expected = Integer.MAX_VALUE;
				Random.pushGenerator(7500 + i);
				try {
					for (int j = 0; j < glass.judgeTimes(); j++) expected = Math.min(expected, Char.combatRoll(wand.min(10), wand.max(10)));
				} finally {
					Random.popGenerator();
				}
				Reflect.set(rage, "power", 0f);
				Random.pushGenerator(7500 + i);
				try {
					int damage = wand.damageRoll(10);
					h.check(damage == expected, "使用规定次数内最低掷值 " + expected + " 实际 " + damage);
					h.check(Math.abs(rage.getPower() - (damage / 2) / (float)hero.HT / 3f) < 0.00001f,
							"怒气来自选中的伤害 " + damage + " 实际 " + rage.getPower());
				} finally {
					Random.popGenerator();
				}
			}
		});
	}
}
