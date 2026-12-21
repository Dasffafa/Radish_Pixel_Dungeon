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

	private void checkBorder(H h, Image halo, int w, int height) {
		RectF[] frames = Reflect.get(halo.texture, "frames");
		int length = 2 * (w + height - 2);
		int steps = Reflect.getStatic(InventorySlot.class, "STEPS");
		h.check(steps >= 6 && frames.length * 3 == length * steps && Math.round(halo.width()) == w && Math.round(halo.height()) == height,
				"按格子实际周长生成光点轨迹 " + w + "×" + height);
		int[] rim = new int[length];
		int i = 0;
		for (int x = 0; x < w; x++) rim[i++] = x;
		for (int y = 1; y < height; y++) rim[i++] = (y + 1) * w - 1;
		for (int x = w - 2; x >= 0; x--) rim[i++] = (height - 1) * w + x;
		for (int y = height - 2; y > 0; y--) rim[i++] = y * w;
		boolean soft = true, follows = true;
		int minLight = 255, maxLight = 0;
		for (int step = 0; step < frames.length; step++) {
			int left = Math.round(frames[step].left * halo.texture.width);
			int top = Math.round(frames[step].top * halo.texture.height);
			int center = halo.texture.getPixel(left + w / 2, top + height / 2) >>> 24;
			int mid = halo.texture.getPixel(left + w / 4, top + height / 2) >>> 24;
			minLight = Math.min(minLight, center);
			maxLight = Math.max(maxLight, center);
			soft &= center > mid && mid > 0 && halo.texture.getPixel(left + 1, top + 1) == 0;
			for (int y = 1; y < height - 1; y++) {
				for (int x = 1; x < w - 1; x++) {
					int pixel = halo.texture.getPixel(left + x, top + y);
					soft &= (pixel & 0xFFFFFF) == 0 && (pixel >>> 24) <= center
							&& pixel == halo.texture.getPixel(left + w - 1 - x, top + height - 1 - y);
				}
			}
			for (int point = 0; point < 3; point++) {
				int phase = step + point * frames.length;
				int weight = 0, moment = 0;
				for (int offset = -2; offset <= 1; offset++) {
					int pos = rim[(phase / steps + offset + length) % length];
					int alpha = (halo.texture.getPixel(left + pos % w, top + pos / w) >>> 24) - 89;
					weight += alpha;
					moment += alpha * offset;
				}
				// 按相对边框的亮度重心测量，过角和首尾交接也不能停顿。
				follows &= Math.abs(weight - 310) <= 2
						&& Math.abs((moment + 188) / 310f - (phase % steps) / (float)steps) < 0.012f;
			}
		}
		h.check(soft && minLight >= 90 && maxLight <= 170 && minLight < maxLight,
				"各帧均有居中、向外渐淡的呼吸光晕 " + w + "×" + height);
		h.check(follows, "三个亮点逐帧匀速过角、总亮度稳定 " + w + "×" + height);
	}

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
			pick.enchant(new Annoying());
			pick.cursedKnown = false;
			slot.item(pick);
			h.check(pick.glowing() != null && !halo.visible, "染血本色不暴露未知诅咒");
			slot.item(sword);
			sword.enchant(new Blazing());
			slot.item(sword);
			h.check(halo.visible && halo.ra == sword.glowing().red && halo.ga == sword.glowing().green
					&& halo.ba == sword.glowing().blue, "原地附魔显示对应颜色");
			h.check(halo.x >= 0 && halo.y >= 0 && halo.x + halo.width() <= 22
					&& halo.y + halo.height() <= 22, "光晕不越过格子");
			checkBorder(h, halo, 22, 22);
			Object texture = halo.texture;
			slot.setRect(4, 7, 19, 27);
			checkBorder(h, halo, 19, 27);
			h.check(halo.x == 4 && halo.y == 7, "换成长方形后边缘不偏移");
			slot.setMargins(0, 2, 2, 5);
			checkBorder(h, halo, 17, 20);
			h.check(halo.x == 4 && halo.y == 9, "按不对称边距贴合内框");
			slot.setMargins(0, 0, 0, 0);
			slot.setRect(0, 0, 22, 22);
			h.check(halo.texture == texture, "同尺寸格复用动画帧");
			int speed = Reflect.getStatic(InventorySlot.class, "PIXELS_PER_SECOND");
			h.check(speed == 10, "光点每秒移动十个游戏像素");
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
