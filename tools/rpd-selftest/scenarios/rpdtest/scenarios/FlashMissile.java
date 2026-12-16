package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.TestMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.FlashCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class FlashMissile implements Scenario {
	public String describe() { return "测试模式生成投武与闪晶筛选"; }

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
		});
	}
}
