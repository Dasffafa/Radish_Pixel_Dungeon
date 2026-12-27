package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Mastery;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfMastery;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_Mastery implements Scenario {
	public String describe() { return "多瓶掌握合剂的伤害与存档"; }

	private void checkBonus(H h, int doses) {
		Mastery mastery = Dungeon.hero.buff(Mastery.class);
		DamageInfo info = DamageInfo.physical(100, Dungeon.hero);
		mastery.modifyOutgoingAttackDamage(Dungeon.hero, null, info);
		h.check(Math.abs(info.getStackMultiplicatives().get(0).getValue() - (1 + doses * 0.09f)) < 0.0001f,
				"匕首每瓶增加9%伤害，瓶数 " + doses);
		h.check(mastery.desc().contains(String.valueOf(doses)) && mastery.desc().contains(doses * 9 + "%")
				&& !mastery.desc().contains("×"), "状态栏显示层数与当前匕首的伤害加成");
	}

	public void run(H h) {
		Arena.start(h);
		h.world("连续饮用两瓶掌握合剂", () -> {
			Dungeon.hero.belongings.weapon = new Dagger();
			new PotionOfMastery().apply(Dungeon.hero);
			checkBonus(h, 1);
			new PotionOfMastery().apply(Dungeon.hero);
			checkBonus(h, 2);
		});
		h.saveAndReload();
		h.world("读档保留层数", () -> checkBonus(h, 2));
	}
}
