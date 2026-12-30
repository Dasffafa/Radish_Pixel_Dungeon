package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.damage.WeaponMatchup;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.*;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Showdarker;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Starlight;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Sunless;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Turtleir;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Wastelandew;
import com.watabou.utils.Bundle;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class CrownForms implements Scenario {
	public String describe() { return "加冕及存读档前后对照原甲格挡、抗性、强化和穿戴效果"; }

	private void check(H h, Armor item) {
		Hero hero = Dungeon.hero;
		String kind = item.getClass().getSimpleName();
		item.level(3);
		item.levelKnown = item.cursedKnown = true;
		item.augment = Armor.Augment.DEFENSE;
		hero.belongings.armor = item;
		item.activate(hero);
		Buff original = Reflect.get(item, "buff");
		int max = item.DRMax(), min = item.DRMin(), req = item.STRReq();
		String stats = item.statsInfo();
		item.removeFromWearer(hero);
		ClassArmor suit = ClassArmor.upgrade(hero, item);
		Bundle data = new Bundle();
		data.put("suit", suit);
		for (ClassArmor check : new ClassArmor[]{suit, (ClassArmor)data.get("suit")}) {
			String label = kind + (check == suit ? " 加冕" : " 读档");
			hero.belongings.armor = check;
			check.activate(hero);
			h.check(check.charge == 50 && check.tier == item.tier && check.trueLevel() == 3
					&& check.STRReq() == req && check.augment == Armor.Augment.DEFENSE, label + " 等级、阶数、力量与充能");
			h.check(check.DRMin() == min && check.DRMax() == max, label + " 格挡 " + min + "-" + max);
			h.check(WeaponMatchup.armor(check) == WeaponMatchup.armor(item), label + " 抗性");
			Buff effect = Reflect.get(check, "buff");
			h.check(original == null ? effect == null : effect != null && effect.target == hero
					&& effect.getClass() == original.getClass(), label + " 生效的原甲状态");
			if (!stats.isEmpty()) h.check(check.statsInfo().contains(stats), label + " 特性说明");
			check.augment = Armor.Augment.EVASION;
			item.augment = Armor.Augment.EVASION;
			h.check(check.DRMax(6) == item.DRMax(6) && check.DRMin(6) == item.DRMin(6),
					label + " 更换强化后仍用原公式");
			item.augment = Armor.Augment.DEFENSE;
			check.removeFromWearer(hero);
			h.check(hero.buffs(Armor.ArmorBuff.class).isEmpty() && hero.buff(ClassArmor.Charger.class) == null,
					label + " 脱下移除能力与充能状态");
		}
	}

	public void run(H h) {
		Arena.start(h);
		h.world("逐一穿戴", () -> {
			Hero hero = Dungeon.hero;
			if (hero.belongings.armor != null) hero.belongings.armor.removeFromWearer(hero);
			for (Armor item : new Armor[]{new ClothArmor(), new LeatherArmor(), new MailArmor(), new ScaleArmor(),
					new PlateArmor(), new AfterGlow(), new AfterImage(), new BlueWhiteBowl(), new CloakofGreyFeather(),
					new ColdIronCoat(), new CountessDress(), new CrabArmor(), new DarkCoat(), new EnergyArmor(),
					new PrismArmor(), new PrisonArmor(), new RatArmor(), new SilverScaleArmor(), new SoulMix(),
					new Showdarker(), new Starlight(), new Sunless(), new Turtleir(), new Wastelandew()}) {
				check(h, item);
			}
		});
	}
}
