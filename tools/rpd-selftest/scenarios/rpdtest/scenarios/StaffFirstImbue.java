package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import rpdtest.H;
import rpdtest.Scenario;

public class StaffFirstImbue implements Scenario {
	public String describe() { return "空老魔杖首次灌注不应消耗回收次数或产生树脂"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.MAGE);
		MagesStaff staff = h.give(new MagesStaff());
		h.world("空杖灌注与换芯", () -> {
			Hero hero = Dungeon.hero;
			hero.talents.get(1).put(Talent.WAND_PRESERVATION, 2);
			WandOfFireblast first = new WandOfFireblast();
			first.level(3);
			staff.imbueWand(first, hero);
			h.check(staff.wand == first && staff.trueLevel() == 3, "首次灌注继承等级");
			h.check(hero.buff(Talent.WandPreservationCounter.class) == null, "首次不触发回收");
			staff.imbueWand(new WandOfMagicMissile(), hero);
			h.check(hero.belongings.contains(first) && first.trueLevel() == 0, "换芯返还零级旧杖");
			Wand normal = new WandOfFireblast();
			h.require(normal.collect(), "对照法杖收进背包");
			first.curCharges = normal.curCharges = 0;
			first.partialCharge = normal.partialCharge = 0;
			for (Wand.Charger charger : hero.buffs(Wand.Charger.class)) charger.act();
			h.check(first.partialCharge > 0 && first.partialCharge == normal.partialCharge, "返还后使用背包充能速度");
			Talent.WandPreservationCounter counter = hero.buff(Talent.WandPreservationCounter.class);
			h.check(counter.count() == 1, "只记一次");
			counter.countUp(4);
			h.require(hero.belongings.getItem(ArcaneResin.class) == null, "背包初始无树脂");
			MagesStaff empty = new MagesStaff();
			empty.imbueWand(new WandOfMagicMissile(), hero);
			h.check(hero.belongings.getItem(ArcaneResin.class) == null && counter.count() == 5, "次数耗尽时空杖也不产树脂");
			int before = hero.buffs(Wand.Charger.class).size();
			empty.imbueWand(new WandOfFireblast(), hero);
			h.check(hero.buffs(Wand.Charger.class).size() == before, "换成树脂的旧杖不再充能");
			h.check(hero.belongings.getItem(ArcaneResin.class).quantity() == 1, "次数耗尽后换芯仍返还树脂");
		});
	}
}
