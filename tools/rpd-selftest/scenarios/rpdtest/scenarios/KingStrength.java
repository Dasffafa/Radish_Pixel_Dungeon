package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfKing;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Scenario;

public class KingStrength implements Scenario {

	public String describe() { return "国王之戒的力量需求不受最近操作的诅咒物品影响"; }

	private void check(H h, String stage, Sword sword, ClothArmor armor, int bonus) {
		int w = sword.STRReq(sword.buffedLvl()) + bonus;
		int a = armor.STRReq(armor.buffedLvl()) + bonus;
		h.check(sword.STRReq() == w, stage + " 武器需要 " + w + " 力量，实际 " + sword.STRReq());
		h.check(armor.STRReq() == a, stage + " 护甲需要 " + a + " 力量，实际 " + armor.STRReq());
	}

	public void run(H h) {
		Arena.start(h);
		Wand wand = h.give(new WandOfMagicMissile());
		h.world("同一套装备，切换最近使用的物品", () -> {
			Hero hero = Dungeon.hero;
			Sword sword = new Sword();
			ClothArmor armor = new ClothArmor();
			hero.belongings.weapon = sword;
			hero.belongings.armor = armor;
			RingOfKing king = new RingOfKing();
			king.level(2);
			hero.belongings.ring = king;
			king.activate(hero);
			h.check(RingOfKing.updateMultiplier(hero) == 3, "+2国王之戒提供3级加成");
			check(h, "原始", sword, armor, 3);

			wand.cursed = true;
			wand.execute(hero, Wand.AC_ZAP);
			GameScene.cancelCellSelector();
			h.check(Item.curItem == wand && wand.cursed, "已瞄准并取消诅咒法杖");
			check(h, "取消瞄准后", sword, armor, 3);
			check(h, "未穿戴装备", new Sword(), new ClothArmor(), 0);
			Buff.affect(hero, MagicImmune.class, 3f);
			check(h, "魔法免疫", sword, armor, 0);
			Buff.detach(hero, MagicImmune.class);

			king.cursed = true;
			king.level(0);
			hero.belongings.ring = null;
			hero.belongings.misc = king;
			h.check(RingOfKing.updateMultiplier(hero) == -2, "杂项栏中诅咒国王之戒的实际修正为-2");
			check(h, "诅咒国王之戒", sword, armor, -2);
			wand.cursed = false;
			check(h, "法杖解除诅咒后", sword, armor, -2);
			king.onLoss(hero);
			hero.belongings.misc = null;
			check(h, "卸下", sword, armor, 0);
		});
	}
}
