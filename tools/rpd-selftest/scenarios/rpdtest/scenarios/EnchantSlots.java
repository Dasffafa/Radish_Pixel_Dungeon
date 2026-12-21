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

	private void checkBorder(H h, InventorySlot slot, int w, int height) {
		Image halo = Reflect.get(slot, "halo");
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
		RectF glow = Reflect.get(halo.texture, "glow");
		int gx = Math.round(glow.left * halo.texture.width);
		int gy = Math.round(glow.top * halo.texture.height);
		int center = halo.texture.getPixel(gx + w / 2, gy + height / 2) >>> 24;
		int mid = halo.texture.getPixel(gx + w / 4, gy + height / 2) >>> 24;
		boolean soft = center > mid && mid > 0 && halo.texture.getPixel(gx + 1, gy + 1) == 0;
		for (int y = 1; y < height - 1; y++) {
			for (int x = 1; x < w - 1; x++) {
				int pixel = halo.texture.getPixel(gx + x, gy + y);
				soft &= (pixel & 0xFFFFFF) == 0 && (pixel >>> 24) <= center
						&& pixel == halo.texture.getPixel(gx + w - 1 - x, gy + height - 1 - y);
			}
		}
		boolean follows = true;
		for (int step = 0; step < frames.length; step++) {
			int left = Math.round(frames[step].left * halo.texture.width);
			int top = Math.round(frames[step].top * halo.texture.height);
			soft &= halo.texture.getPixel(left + w / 2, top + height / 2) == 0;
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
		Class<?>[] args = {float.class, int.class, int.class};
		float period = length / 30f;
		float peak = Reflect.call(slot, "glowAlpha", args, period / 4, 0, frames.length);
		float valley = Reflect.call(slot, "glowAlpha", args, 3 * period / 4, 0, frames.length);
		h.check(soft && center >= 130 && center <= 156 && Math.abs(peak - 1) < 0.001f
				&& Math.abs(valley - 120f / 156) < 0.001f,
				"光晕居中向外渐淡，呼吸节奏与边缘动画独立 " + w + "×" + height);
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
			checkBorder(h, slot, 22, 22);
			Object texture = halo.texture;
			slot.setRect(4, 7, 19, 27);
			checkBorder(h, slot, 19, 27);
			h.check(halo.x == 4 && halo.y == 7, "换成长方形后边缘不偏移");
			slot.setMargins(0, 2, 2, 5);
			checkBorder(h, slot, 17, 20);
			h.check(halo.x == 4 && halo.y == 9, "按不对称边距贴合内框");
			slot.setMargins(0, 0, 0, 0);
			slot.setRect(0, 0, 22, 22);
			h.check(halo.texture == texture, "同尺寸格复用动画帧");
			int speed = Reflect.getStatic(InventorySlot.class, "PIXELS_PER_SECOND");
			h.check(speed == 16, "光点每秒移动十六个游戏像素");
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
