package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfEnchantment;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.InventoryStone;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAugmentation;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CompositeCrossbow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.HeavyBoomerang;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Perfidy;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Senbon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.utils.Reflection;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ThrownEnchantment implements Scenario {
	public String describe() { return "投武使用附魔符石和秘卷，整叠保留附魔，独立弹药与特殊投射物分开"; }

	private WndBag bag(H h) {
		h.frames(4);
		WndBag bag = h.findWindow(WndBag.class);
		h.require(bag != null, "打开选物窗口");
		return bag;
	}

	public void run(H h) {
		Arena.start(h);
		HeavyBoomerang boom = new HeavyBoomerang();
		boom.quantity(3);
		h.give(boom);
		Senbon needles = h.give(new Senbon());
		StoneOfEnchantment stone = h.give(new StoneOfEnchantment());
		h.use(stone, InventoryStone.AC_USE);
		WndBag items = bag(h);
		h.world("检查投武池和不参与附魔的弹药", () -> {
			WndBag.ItemSelector selector = Reflect.get(items, "selector");
			for (Generator.Category tier : new Generator.Category[]{Generator.Category.MIS_T1,
					Generator.Category.MIS_T2, Generator.Category.MIS_T3, Generator.Category.MIS_T4,
					Generator.Category.MIS_T5}) {
				for (Class<?> type : tier.classes) {
					MissileWeapon weapon = (MissileWeapon) Reflection.newInstance(type);
					h.check(selector.itemSelectable(weapon) == (type != Senbon.class), type.getSimpleName());
				}
			}
			SpiritBow bow = new SpiritBow();
			for (Item item : new Item[]{new Dart(), bow.knockArrow(), bow.altknockArrow(),
					new CompositeCrossbow().combinedArrow(), new Perfidy(), new MissileWeapon.PlaceHolder()}) {
				h.check(!selector.itemSelectable(item), "排除 " + item.getClass().getSimpleName());
			}
			WndBag.ItemSelector augment = Reflect.get(new StoneOfAugmentation(), "itemSelector");
			h.check(!augment.itemSelectable(boom) && augment.itemSelectable(bow), "强化符石的范围不变");
		});
		h.screenshot("stone-select");
		Feedback_ChallengeTouch.tap(h, Feedback_BagTouch.itemCenter(h, items, needles));
		h.check(h.get(() -> Dungeon.hero.belongings.contains(stone)) && h.findWindow(WndBag.class) == items,
				"点千本不消耗符石");
		Feedback_ChallengeTouch.tap(h, Feedback_BagTouch.itemCenter(h, items, boom));
		h.waitReady();
		h.world("符石作用于选中的一叠", () -> {
			h.check(!Dungeon.hero.belongings.contains(stone) && boom.quantity() == 3, "只消耗符石");
			h.require(boom.enchantment != null, "获得附魔");
			h.check(boom.enchantment.canEnchant(boom) && !boom.enchantment.curse(), "普通、合法投武附魔");
			h.check(!boom.isSimilar(new HeavyBoomerang()), "不与普通同级武器混堆");
		});
		Class<?> old = h.get(() -> boom.enchantment.getClass());
		ScrollOfEnchantment scroll = h.give(new ScrollOfEnchantment());
		h.use(scroll, Scroll.AC_READ);
		WndBag scrollBag = bag(h);
		Feedback_ChallengeTouch.tap(h, Feedback_BagTouch.itemCenter(h, scrollBag, boom));
		h.frames(5);
		h.require(h.findWindow(ScrollOfEnchantment.WndEnchantSelect.class) != null, "打开三选一");
		h.screenshot("options");
		h.chooseOption(1);
		h.waitReady();
		Class<?> result = h.get(() -> boom.enchantment.getClass());
		h.check(h.get(() -> old != result && boom.enchantment.canEnchant(boom) && !boom.enchantment.curse()
				&& !Dungeon.hero.belongings.contains(scroll) && boom.quantity() == 3), "秘卷重选且消耗一张");
		h.saveAndReload();
		h.world("重新装载后拆出一枚", () -> {
			HeavyBoomerang stack = Dungeon.hero.belongings.getItem(HeavyBoomerang.class);
			h.require(stack != null && stack.enchantment != null, "保留附魔");
			Weapon own = (Weapon) stack.split(1);
			h.check(stack.quantity() == 2 && own.quantity() == 1 && own.enchantment.getClass() == result
					&& stack.enchantment.getClass() == result && own.enchantment != stack.enchantment,
					"拆出的投武带相同附魔，各自持有独立状态");
		});
	}
}
