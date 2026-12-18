package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.challenge.SnakeBiteChallengeManager;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Bulk;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Flow;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Annoying;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.InventorySlot;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.noosa.Image;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class EnchantSlots implements Scenario {
	public String describe() { return "装备和背包中的附魔刻印光晕，诅咒、挑战与格子复用"; }

	public void run(H h) {
		Arena.start(h);
		h.world("切换同一物品格", () -> {
			Sword sword = new Sword();
			InventorySlot slot = new InventorySlot(sword);
			slot.setRect(0, 0, 22, 22);
			Image halo = Reflect.get(slot, "halo");
			h.check(!halo.visible, "普通武器无光晕");
			Pickaxe pick = new Pickaxe();
			pick.bloodStained = true;
			slot.item(pick);
			h.check(!halo.visible, "染血矿镐无附魔光晕");
			slot.item(sword);
			sword.enchant(new Blazing());
			slot.item(sword);
			h.check(halo.visible && halo.ra == sword.glowing().red && halo.ga == sword.glowing().green
					&& halo.ba == sword.glowing().blue, "原地附魔显示对应颜色");
			h.check(halo.x >= 0 && halo.y >= 0 && halo.x + halo.width() <= 22
					&& halo.y + halo.height() <= 22, "光晕不越过格子");
			int challenges = Dungeon.challenges;
			boolean replace = SnakeBiteChallengeManager.isItemSpriteEnabled();
			try {
				Dungeon.challenges |= Challenges.SNAKE_BITE;
				SnakeBiteChallengeManager.setItemSpriteEnabled(true);
				slot.item(sword);
				h.check(!halo.visible, "贴图替换时隐藏光晕");
			} finally {
				Dungeon.challenges = challenges;
				SnakeBiteChallengeManager.setItemSpriteEnabled(replace);
			}
			sword.enchant(new Annoying());
			sword.cursedKnown = false;
			slot.item(sword);
			h.check(!halo.visible, "未知武器诅咒不泄露");
			sword.cursedKnown = true;
			slot.item(sword);
			h.check(halo.visible, "已知诅咒跟随物品现有颜色");
			LeatherArmor armor = new LeatherArmor();
			armor.inscribe(new Bulk());
			armor.cursedKnown = false;
			slot.item(armor);
			h.check(!halo.visible, "未识别护甲诅咒不泄露");
			armor.inscribe(new Flow());
			slot.item(armor);
			h.check(halo.visible && halo.ba == armor.glowing().blue && halo.ra == armor.glowing().red, "护甲改用刻印颜色");
			slot.item(null);
			h.check(!halo.visible, "空格子不保留上个物品的光晕");
			slot.destroy();
		});
		h.world("装备和背包", () -> {
			Sword main = new Sword();
			main.level(12);
			main.enchant(new Chilling()).identify();
			Dungeon.hero.belongings.weapon = main;
			LeatherArmor armor = new LeatherArmor();
			armor.level(5);
			armor.inscribe(new Flow()).identify();
			Dungeon.hero.belongings.armor = armor;
			new Sword().enchant(new Blazing()).identify().collect();
			new Sword().enchant(new Eclipse()).identify().collect();
			new Sword().enchant(new Blooming()).identify().collect();
			new Sword().identify().collect();
			GameScene.show(new WndBag(Dungeon.hero.belongings.backpack));
		});
		h.frames(40);
		h.screenshot("bag");
		h.closeWindows();
		h.world("骰子法师背包", () -> {
			Dungeon.hero.subClass = HeroSubClasses.DICE_MAGE;
			GameScene.show(new WndBag(Dungeon.hero.belongings.backpack));
		});
		h.frames(20);
		h.screenshot("dice-bag");
		h.closeWindows();
	}
}
