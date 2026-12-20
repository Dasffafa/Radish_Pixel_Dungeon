package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ScrollEmpower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.*;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.*;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CircleSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import rpdtest.H;
import rpdtest.Scenario;

public class KnightArmor implements Scenario {
	public String describe() { return "月华的剑盾骑士与轮刃只转化一次防御，不影响敌人护甲"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.MOONLIGHT);
		CircleSword blade = new CircleSword();
		PlateArmor plate = new PlateArmor();
		Rat rat = Arena.dummy(h, Arena.c(11, 10));
		h.world("护甲下限只计算自己的主手", () -> {
			Messages.setup(Languages.CHINESE);
			Hero hero = Dungeon.hero;
			hero.lvl = 18;
			hero.talents.get(2).put(Talent.SWORD_SHIELD_KNIGHT, 1);
			Greatsword sword = new Greatsword();
			sword.identify();
			plate.identify();
			plate.level(1);
			hero.belongings.weapon = sword;
			hero.belongings.armor = plate;
			h.check(plate.DRMin() == 5, "普通巨剑按五点下限计算");
			sword.levelKnown = false;
			String original = plate.info();
			sword.level(4);
			h.check(plate.DRMin() == 9 && original.equals(plate.info()) && plate.displayBlock(false) == 5,
					"未鉴定巨剑按可见等级预览，真实防御仍用实际等级");
			sword.levelKnown = true;
			h.check(plate.displayBlock(false) == 9, "鉴定后显示实际下限");
			Armor[] custom = {new AfterGlow(), new AfterImage(), new CloakofGreyFeather(), new ColdIronCoat(),
					new CountessDress(), new CrabArmor(), new DarkCoat(), new EnergyArmor(), new PrismArmor(),
					new PrisonArmor(), new RatArmor(), new SoulMix(), new Showdarker(), new Starlight(), new Sunless(),
					new Turtleir(), new Wastelandew()};
			blade.identify();
			int[] expected = {4, 4, 0, 3, 3, 4, 4, 7, 4, 5, 3, 3, 7, 8, 4, 10, 4};
			for (int i = 0; i < custom.length; i++) {
				Armor armor = custom[i];
				hero.belongings.armor = armor;
				armor.levelKnown = true;
				armor.level(2);
				h.check(armor.DRMin(2) == expected[i] && armor.DRMin(2, sword, 0) == expected[i]
						&& armor.displayBlock(2, false) == expected[i], "特殊护甲保留原下限 " + armor.getClass().getSimpleName());
				h.check(sword.info().contains("防御下限为_" + expected[i] + "_")
						&& blade.info().contains("防御下限为_" + expected[i] + "_"),
						"主手与背包武器按护甲实际公式预览 " + armor.getClass().getSimpleName());
			}
			CountessDress dress = new CountessDress();
			dress.identify();
			hero.belongings.armor = dress;
			hero.belongings.weapon = blade;
			hero.talents.get(2).put(Talent.SWORD_SHIELD_KNIGHT, 3);
			h.check(blade.info().contains("防御下限为_1_") && blade.info().contains("9~24")
					&& blade.info().contains("1~4") && dress.DRMin() == 1 && dress.displayBlock(false) == 0,
					"伯爵礼服按自身下限转化，与轮刃提示一致");
			hero.talents.get(2).put(Talent.SWORD_SHIELD_KNIGHT, 1);
			hero.belongings.weapon = sword;
			hero.belongings.armor = plate;
			h.check(sword.info().contains("防御下限为_9_") && blade.info().contains("防御下限为_8_")
					&& plate.DRMin() == 9, "背包预览按待选主手计算且不改动实际装备");
			PlateArmor other = new PlateArmor();
			rat.mobEquipment.armor = other;
			h.check(other.DRMin() == 0, "敌人不能享受英雄的护甲天赋");
			rat.mobEquipment.armor = null;
			hero.belongings.secondWep = blade;
			h.check(blade.min() == 17 && blade.info().contains("17~35"), "副手轮刃按主手巨剑实际下限转化");
			sword.levelKnown = false;
			h.check(blade.min() == 17 && blade.info().contains("13~35") && blade.info().contains("5~15"),
					"副手轮刃不会泄露主手等级");
			hero.belongings.secondWep = null;
			MagesStaff staff = new MagesStaff(new WandOfFrost());
			staff.identify();
			hero.belongings.weapon = staff;
			staff.activate(hero);
			Buff.affect(hero, ScrollEmpower.class);
			h.check(staff.buffedVisiblyUpgraded() == 3 && staff.buffedLvl() == 0
					&& staff.info().contains("防御下限为_1_") && plate.DRMin() == 1, "杖芯赋能不计入近战下限");
			Buff.detach(hero, ScrollEmpower.class);
			hero.belongings.weapon = blade;
			hero.STR = blade.STRReq();
			h.check(plate.DRMin() == 8 && plate.DRMax() == 15, "轮刃下限不包含护甲自身");
			blade.augment = Weapon.Augment.DAMAGE;
			h.check(blade.info().contains("20~45"), "伤害增幅只乘武器本体");
			h.check(blade.augmentedDamage(1, false) == 23 && blade.augmentedDamage(1, true) == 53,
					"轮刃升级预览使用升级后九点防御下限");
			blade.augment = Weapon.Augment.SPEED;
			h.check(blade.info().contains("14~29"), "速度增幅不折损护甲转化");
			blade.augment = Weapon.Augment.NONE;
			for (int i = 1; i <= 3; i++) {
				hero.talents.get(2).put(Talent.SWORD_SHIELD_KNIGHT, i);
				int floor = 6 + 2 * i;
				h.check(plate.DRMin() == floor && blade.min() == 8 + floor && blade.max() == 35,
						"一级至三级分别转化八、十、十二点下限 " + i);
				h.check(blade.info().contains((8 + floor) + "~35") && blade.info().contains("防御下限为_" + floor + "_")
						&& plate.info().contains("0~0"),
						"轮刃与护甲面板 " + i);
				for (int r = 0; r < 16; r++) {
					int roll = blade.damageRoll(hero);
					h.check(roll >= 8 + floor && roll <= 35, "实际掷点 " + roll);
				}
			}
			blade.level(4);
			h.check(plate.DRMin() == 15 && blade.min() == 27, "天赋不超过护甲上限");
			blade.level(0);
			GameScene.show(new WndInfoItem(blade));
		});
		h.frames(8);
		h.screenshot("circle");
		h.closeWindows();
		h.world("隐去未鉴定的联动信息", () -> {
			Hero hero = Dungeon.hero;
			plate.levelKnown = false;
			String before = blade.info();
			plate.level(3);
			h.check(before.equals(blade.info()), "武器不暴露未知护甲等级");
			plate.levelKnown = true;
			blade.levelKnown = false;
			before = blade.info();
			blade.level(4);
			h.check(before.equals(blade.info()), "未鉴定轮刃不借天赋暴露等级");
			blade.levelKnown = true;
			int hp = rat.HP;
			h.check(hero.attack(rat, 1, 0, Char.INFINITE_ACCURACY) && rat.HP < hp, "实际攻击可以结算");
		});
	}
}
