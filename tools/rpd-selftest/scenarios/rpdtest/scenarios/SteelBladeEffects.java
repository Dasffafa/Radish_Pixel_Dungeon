package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Crab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.damage.WeaponMatchup;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SteelBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Mace;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Scenario;

import java.util.Arrays;

public class SteelBladeEffects implements Scenario {
	public String describe() { return "精钢锻刀两代饰品池、敌我双方四级增减伤和说明"; }

	private void hit(H h, Char target, DamageInfo damage, int expected) {
		damage.setType(DamageType.PHYSICAL_NO_ARMOR);
		int before = target.HP;
		target.damage(damage);
		int lost = before - target.HP;
		h.check(lost == expected, "预期 " + expected + " 实扣 " + lost);
	}

	public void run(H h) {
		Arena.start(h);
		Generator.Category cat = Generator.Category.TRINKET;
		h.world("保留两版旧档的抽取结果", () -> {
			int i = Arrays.asList(cat.classes).indexOf(SteelBlade.class);
			h.require(i == 22 && cat.defaultProbs[i] == 1 && Catalog.TRINKETS.items().contains(SteelBlade.class),
					"饰品池尾与图鉴有精钢锻刀");
			Bundle original = new Bundle();
			Generator.storeInBundle(original);
			try {
				for (int n : new int[]{21, 22}) {
					Bundle old = new Bundle();
					Generator.storeInBundle(old);
					old.put("trinket_branch_" + Branches.MAIN + "_probs", new float[n]);
					Generator.restoreFromBundle(old);
					h.check(cat.probs[0] == 0 && cat.probs[16] == 0 && cat.probs[21] == 22 - n && cat.probs[i] == 1,
							"池长 " + n + " 只补新饰品");
				}
				h.check(Generator.random(cat) instanceof SteelBlade, "旧档只剩锻刀时抽到锻刀");
			} finally {
				Generator.restoreFromBundle(original);
			}
		});
		Hero hero = Dungeon.hero;
		Crab crab = h.spawn(new Crab(), Arena.c(12,10));
		Rat rat = Arena.dummy(h, Arena.c(9,10));
		h.require(SteelBlade.matchupPercent() == 25, "未持有为25%");
		SteelBlade blade = h.give(new SteelBlade());
		h.world("双向适性", () -> {
			hero.HP = hero.HT = crab.HP = crab.HT = 3000;
			hero.belongings.armor = new LeatherArmor();
			blade.identify();
			int[] bonus = {31,36,42,50};
			for (int lvl = 0; lvl < 4; lvl++) {
				blade.level(lvl);
				int pct = bonus[lvl];
				String p = pct + "%";
				h.check(blade.info().contains(p) && WeaponMatchup.of(crab).description().contains("+" + p)
						&& hero.belongings.armor.info().contains("-" + p), "饰品、敌人和护甲说明同步 +" + lvl);
				hit(h, crab, DamageInfo.physical(100, hero, new Mace()), 100 + pct);
				hit(h, crab, DamageInfo.physical(100, hero, new Sword()), 100 - pct);
				hit(h, hero, AttackBundle.build(rat, hero, 100, false, 1, 1, 0), 100 + pct);
				hit(h, hero, AttackBundle.build(crab, hero, 100, false, 1, 1, 0), 100 - pct);
				hit(h, hero, DamageInfo.physicalNoArmor(100, this), 100);
			}
		});
		h.saveAndReload();
		h.world("读档和移除", () -> {
			h.check(SteelBlade.matchupPercent() == 50, "保存等级");
			Dungeon.hero.belongings.getItem(SteelBlade.class).detachAll(Dungeon.hero.belongings.backpack);
			h.check(SteelBlade.matchupPercent() == 25 && Dungeon.hero.belongings.armor.info().contains("25%"),
					"移除后面板和实效还原");
		});
	}
}
