package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.effects.Enchanting;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.InventoryStone;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RuneSlade;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.utils.Reflection;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class EnchantmentColor implements Scenario {
	public String describe() { return "附魔符石重复使用与附魔动画缺色处理"; }

	private void apply(H h, Weapon weapon) {
		StoneOfEnchantment stone = h.give(new StoneOfEnchantment());
		h.use(stone, InventoryStone.AC_USE);
		h.frames(3);
		WndBag bag = h.findWindow(WndBag.class);
		h.require(bag != null, "打开符石选择窗口");
		h.world("选中武器", () -> {
			WndBag.ItemSelector selector = Reflect.get(bag, "selector");
			h.require(selector.itemSelectable(weapon), "允许附魔");
			bag.hide();
			selector.onSelect(weapon);
		});
		h.waitReady();
		h.check(h.get(() -> weapon.enchantment != null && weapon.glowing() != null), "附魔可见");
	}

	public void run(H h) {
		Arena.start(h);
		RuneSlade blade = h.give(new RuneSlade());
		SpiritBow bow = h.give(new SpiritBow());
		apply(h, blade);
		apply(h, blade);
		apply(h, bow);
		h.check(h.get(() -> blade.level() == 2), "符文剃刀两次均得到强化");
		h.world("核对附魔、刻印与诅咒的发光颜色", () -> {
			for (Class<?>[] pool : new Class<?>[][]{Enchantment.common, Enchantment.uncommon, Enchantment.rare,
					Enchantment.curses, Glyph.common, Glyph.uncommon, Glyph.rare, Glyph.curses}) {
				for (Class<?> type : pool) {
					Object effect = Reflection.newInstance(type);
					h.check((effect instanceof Enchantment ? ((Enchantment)effect).glowing()
							: ((Glyph)effect).glowing()) != null, type.getSimpleName() + " 有发光颜色");
				}
			}
			Enchanting normal = new Enchanting(blade);
			h.check(Reflect.<Integer>get(normal, "color") == blade.glowing().color, "正常附魔沿用自身颜色");
			normal.destroy();
			RuneSlade hidden = new RuneSlade();
			hidden.enchant(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Annoying());
			hidden.cursedKnown = false;
			h.require(hidden.glowing() == null, "未知诅咒无可见发光");
			Enchanting neutral = new Enchanting(hidden);
			h.check(Reflect.<Integer>get(neutral, "color") == 0xFFFFFF && hidden.glowing() == null, "中性闪光不泄露隐藏诅咒");
			neutral.destroy();
		});
	}
}
