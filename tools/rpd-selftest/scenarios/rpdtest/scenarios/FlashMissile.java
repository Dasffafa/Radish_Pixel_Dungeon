package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.TestMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.FlashCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class FlashMissile implements Scenario {
	public String describe() { return "测试模式生成投武与闪晶筛选"; }

	private void lower(Item item) {
		Reflect.setStatic(Item.class, "curUser", Dungeon.hero);
		Reflect.call(new FlashCrystal(), "downgrade", new Class[]{Item.class}, item);
	}

	public void run(H h) {
		Arena.start(h);
		h.world("新生成与合入旧叠", () -> {
			TestMissile generator = new TestMissile();
			Reflect.call(generator, "buildList", new Class[0]);
			Reflect.set(generator, "selected", 2);
			Reflect.call(generator, "createMissiles", new Class[0]);
			ThrowingKnife knife = Dungeon.hero.belongings.getItem(ThrowingKnife.class);
			WndBag.ItemSelector selector = Reflect.get(new FlashCrystal(), "itemSelector");
			h.check(knife.quantity() == 1 && selector.itemSelectable(knife), "新生成飞刀可用闪晶");
			knife.cursedKnown = false;
			h.check(!selector.itemSelectable(knife), "未知诅咒仍不可选");
			Reflect.call(generator, "createMissiles", new Class[0]);
			h.check(knife.quantity() == 2 && selector.itemSelectable(knife), "合入旧叠后可用闪晶");
			knife.level(3);
			h.check(!selector.itemSelectable(knife), "三级仍不可选");
			knife.level(0);
			Reflect.set(knife, "durability", 42f);
			lower(knife);
			h.check(knife.quantity() == 1 && knife.durabilityLeft() == 42f
					&& Dungeon.hero.belongings.contains(knife), "零级只销毁一支，原叠耐久保留");
			lower(knife);
			h.check(!Dungeon.hero.belongings.contains(knife), "最后一支销毁");
			ThrowingKnife stack = new ThrowingKnife();
			stack.identify().quantity(4);
			stack.level(2);
			h.require(stack.collect(), "放入二级飞刀");
			lower(stack);
			ThrowingKnife other = new ThrowingKnife();
			other.level(1);
			ThrowingKnife one = (ThrowingKnife) Dungeon.hero.belongings.getSimilar(other);
			h.require(one != null && one.quantity() == 1 && stack.quantity() == 3, "二级只降一支");
			h.check(one.buffedLvl() == 1 && stack.trueLevel() == 2 && Reflect.get(one, "parent") == null,
					"拆出的一支不继承原叠等级");
			lower(stack);
			h.check(one.quantity() == 2 && stack.quantity() == 2, "降级后合入同级叠");
			Bag pack = Dungeon.hero.belongings.backpack;
			int free = pack.capacity() - pack.items.size();
			for (int i = 0; i < free; i++) h.require(new ClothArmor().collect(), "填充背包");
			lower(one);
			h.check(one.quantity() == 1 && Dungeon.level.heaps.get(Dungeon.hero.pos) != null
					&& Dungeon.level.heaps.get(Dungeon.hero.pos).peek() instanceof ThrowingKnife
					&& Dungeon.level.heaps.get(Dungeon.hero.pos).peek().trueLevel() == 0, "满包降级掉脚下");
		});
	}
}
