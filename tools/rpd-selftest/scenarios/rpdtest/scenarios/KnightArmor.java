package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PlateArmor;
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
			PlateArmor other = new PlateArmor();
			rat.mobEquipment.armor = other;
			h.check(other.DRMin() == 0, "敌人不能享受英雄的护甲天赋");
			rat.mobEquipment.armor = null;
			blade.identify();
			hero.belongings.weapon = blade;
			hero.STR = blade.STRReq();
			h.check(plate.DRMin() == 8 && plate.DRMax() == 15, "轮刃下限不包含护甲自身");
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
