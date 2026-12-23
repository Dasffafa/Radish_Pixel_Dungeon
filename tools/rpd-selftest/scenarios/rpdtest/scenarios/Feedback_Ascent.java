package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Frog;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;

import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_Ascent implements Scenario {

	@Override
	public String describe() {
		return "返程强化青蛙，弱点洞悉在护甲后、护盾前对怪物物理伤害保底";
	}

	private int loss(Hero hero, DamageType type, int damage, Frog frog) {
		int before = hero.HP;
		hero.damage(DamageInfo.of(damage, type, frog, frog));
		return before - hero.HP;
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		Frog frog = new Frog();
		h.world("固定护甲减免为二十", () -> {
			Hero hero = Dungeon.hero;
			hero.belongings.armor = new ClothArmor() {
				@Override public int DRMin(int lvl) { return 20; }
				@Override public int DRMax(int lvl) { return 20; }
			};
			hero.belongings.weapon = null;
			h.check(loss(hero, DamageType.PHYSICAL, 1, frog) == 0, "关闭挑战时可以完全格挡");
			Dungeon.challenges |= Challenges.BAD_POINT;
			String branch = Dungeon.branchId;
			Dungeon.depth = 1;
			Dungeon.branchId = Branches.CONVICT;
			h.check(loss(hero, DamageType.PHYSICAL, 1, frog) == 3, "重犯支线按二区保底");
			Dungeon.branchId = Branches.MINING;
			h.check(loss(hero, DamageType.PHYSICAL, 1, frog) == 6, "矿洞支线按三区保底");
			Dungeon.branchId = branch;
			int[] floors = {1, 3, 6, 10, 15};
			for (int region = 0; region < floors.length; region++) {
				Dungeon.depth = 1 + region * 6;
				h.check(loss(hero, DamageType.PHYSICAL, 1, frog) == floors[region],
						"第 " + Dungeon.depth + " 层格挡后仍受到 " + floors[region] + " 点物理伤害");
			}
			h.check(loss(hero, DamageType.PHYSICAL, 42, frog) == 22, "高于保底值时仍按实际伤害");
			h.check(loss(hero, DamageType.MAGICAL, 2, frog) == 2 && loss(hero, DamageType.TRUE, 2, frog) == 2,
					"不抬高魔法与真实伤害");
			Dungeon.depth = 1;
			h.check(AscensionChallenge.statModifier(frog) == 1, "去程不强化青蛙");
			Buff.affect(hero, AscensionChallenge.class);
			h.check(loss(hero, DamageType.PHYSICAL, 1, frog) == 15, "返程一层仍有十五点保底");
			Buff.affect(hero, Barrier.class).setShield(11);
			h.check(loss(hero, DamageType.PHYSICAL, 1, frog) == 4 && hero.shielding() == 0,
					"护盾正常吸收保底伤害");
			hero.belongings.armor = null;
		});
		h.spawn(frog, Arena.c(14, 10));
		int expected = h.get(() -> Math.round(12 * AscensionChallenge.statModifier(new Gnoll())));
		h.check(h.get(() -> expected > 12 && frog.HP == expected && frog.HT == expected), "返程青蛙按同生命值的豺狼人强化");
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.level.mobs.stream().anyMatch(m -> m instanceof Frog && m.HT == expected)),
				"读档不重复强化");
	}
}
