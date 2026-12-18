package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.effects.EnchantmentEffect;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class EnchantedShots implements Scenario {
	public String describe() { return "灵能弓真实射击只结算一次，命中时出现散点，未命中不残留"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		SpiritBow bow = h.get(() -> Dungeon.hero.belongings.getItem(SpiritBow.class));
		HuntressHits.Target rat = h.spawn(new HuntressHits.Target(), Arena.c(12,10));
		h.world("延展灵能弓", () -> {
			rat.HP = rat.HT = 1000;
			rat.state = rat.PASSIVE;
			bow.enchant(new Projecting());
			Reflect.set(Dungeon.hero, "attackSkill", Char.INFINITE_ACCURACY);
		});
		float before = h.now();
		h.timeScale(0.25f);
		h.world("真实命中结算", () -> h.check(Dungeon.hero.shoot(rat, bow.knockArrow()), "第一箭命中"));
		h.frames(5);
		EnchantmentEffect impact = h.get(EnchantVisuals::active);
		h.check(impact != null && !Reflect.<Boolean>get(impact, "melee") && Reflect.<Boolean>get(impact, "landed"),
				"远程命中使用散点，不画近战弧光");
		h.screenshot("bow-impact");
		h.timeScale(2);
		h.frames(35);
		h.check(h.get(() -> rat.main == 1 && rat.procs == 1 && rat.HP < rat.HT), "一次判定和一次主伤害");
		h.world("必定闪避", () -> {
			rat.evasion = Char.INFINITE_EVASION;
			h.check(!Dungeon.hero.shoot(rat, bow.knockArrow()), "第二箭被闪避");
		});
		h.frames(3);
		h.check(h.get(() -> EnchantVisuals.active() == null && rat.main == 1 && rat.procs == 1), "闪避无附魔命中散点或伤害");
		h.check(h.now() == before && h.get(() -> Dungeon.hero.belongings.thrownWeapon == null), "没有额外行动或滞留箭矢");
	}
}
