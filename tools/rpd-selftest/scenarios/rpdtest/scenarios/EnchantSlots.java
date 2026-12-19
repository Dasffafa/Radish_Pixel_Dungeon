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
import com.watabou.utils.RectF;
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
			RectF[] frames = Reflect.getStatic(InventorySlot.class, "FRAMES");
			boolean onEdge = true;
			int lastPoint = -1;
			for (RectF frame : frames) {
				int left = Math.round(frame.left * halo.texture.width);
				int top = Math.round(frame.top * halo.texture.height);
				int points = 0, firstPoint = -1;
				for (int x = 0; x < halo.width; x++) {
					for (int y = 0; y < halo.height; y++) {
						int alpha = halo.texture.getPixel(left + x, top + y) >>> 24;
						boolean edge = x == 0 || y == 0 || x == halo.width - 1 || y == halo.height - 1;
						onEdge &= edge ? alpha >= 64 : alpha <= 110;
						if (x == 11 && y == 11) onEdge &= alpha > 90;
						if (alpha == 255 && points++ == 0) firstPoint = x + y * (int)halo.width;
					}
				}
				onEdge &= points == 3 && firstPoint != lastPoint;
				lastPoint = firstPoint;
			}
			h.check(onEdge, "全部帧的三个亮点沿一像素内边移动，中央保留半透明柔光");
			slot.setRect(4, 7, 19, 27);
			h.check(halo.x == 4 && halo.y == 7 && Math.abs(halo.width() - 19) < 0.01f
					&& Math.abs(halo.height() - 27) < 0.01f, "窄长格按实际宽高对齐");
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
