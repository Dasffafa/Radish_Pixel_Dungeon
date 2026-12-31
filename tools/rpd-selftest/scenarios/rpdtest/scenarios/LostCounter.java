package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.LostProperty;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier;
import com.watabou.utils.Reflection;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class LostCounter implements Scenario {
	public String describe() { return "失物窗口选项、确认、满包、限次与存档"; }

	private LostProperty counter() {
		for (Mob m : Dungeon.level.mobs) if (m instanceof LostProperty) return (LostProperty)m;
		return null;
	}

	private WndBag open(H h, int index) {
		h.input("点击失物窗口", () -> GameScene.handleCell(counter().pos));
		h.frames(10);
		h.require(h.findWindow(WndOptions.class) != null, "可选择药剂或卷轴");
		h.screenshot("display");
		h.chooseOption(index);
		h.frames(4);
		WndBag bag = h.findWindow(WndBag.class);
		h.require(bag != null, "可选择物品");
		return bag;
	}

	private void choose(H h, WndBag bag, Item item) {
		h.world("选取物品", () -> {
			WndBag.ItemSelector selector = Reflect.get(bag, "selector");
			h.require(selector.itemSelectable(item), "可支付");
			bag.hide();
			selector.onSelect(item);
		});
		h.frames(5);
		h.require(h.findWindow(WndOptions.class) != null, "确认交换");
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, Arena.SEED);
		h.setHeroHP(400, 400);
		for (int i = 2; i < Dungeon.layout.stride; i++) {
			h.gotoLevel(Dungeon.layout.stride + i, null);
			if (h.get(() -> counter() != null)) break;
		}
		h.require(h.get(() -> counter() != null), "生成失物窗口");
		int pos = h.get(() -> counter().pos);
		h.placeHero(pos - 1);
		h.world("观察", Dungeon::observe);
		Item original = h.get(() -> Reflect.get(counter(), "potion"));
		h.saveAndReload();
		h.frames(35);
		h.screenshot("room");
		Item offer = h.get(() -> Reflect.get(counter(), "potion"));
		h.check(offer.getClass() == original.getClass() && !(offer instanceof PotionOfStrength), "重载不重抽");
		Item payment = offer instanceof PotionOfFrost ? new PotionOfHaste() : new PotionOfFrost();
		PotionBandolier belt = new PotionBandolier();
		Item strength = new PotionOfStrength();
		Item scroll = new ScrollOfMagicMapping();
		h.world("加入支付物", () -> {
			h.require(belt.collect() && payment.quantity(2).collect() && belt.contains(payment) && strength.identify().collect() && scroll.identify().collect(), "测试物资");
		});
		WndBag bag = open(h, 0);
		h.world("筛选支付物", () -> {
			WndBag.ItemSelector selector = Reflect.get(bag, "selector");
			h.check(!selector.itemSelectable(strength) && !selector.itemSelectable(scroll)
					&& !selector.itemSelectable(payment), "排除力量、异类和未鉴定物品");
			Item same = Reflection.newInstance(offer.getClass()).identify();
			h.require(same.collect(), "同款药剂入包");
			h.check(!selector.itemSelectable(same), "不接受同款药剂");
			same.detachAll(Dungeon.hero.belongings.backpack);
			payment.identify();
			Reflect.set(payment, "painted", true);
			h.check(!selector.itemSelectable(payment), "不收绘画");
			Reflect.set(payment, "painted", false);
		});
		choose(h, bag, payment);
		h.screenshot("confirm");
		h.chooseOption(1);
		h.check(h.get(() -> counter() != null && payment.quantity() == 2), "取消未扣除");
		choose(h, open(h, 0), payment);
		h.chooseOption(0);
		h.waitReady();
		h.check(h.get(() -> counter() == null && payment.quantity() == 1 && offer.isIdentified()
				&& belt.contains(offer)), "只扣一件并获得对应药剂");
		h.saveAndReload();
		h.check(h.get(() -> counter() == null), "读档不再出现");
		LostProperty full = new LostProperty();
		h.world("满包卷轴交易", () -> {
			full.fill();
			Reflect.set(full, "scroll", new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRage());
			Bag pack = Dungeon.hero.belongings.backpack;
			Dungeon.hero.belongings.getItem(ScrollOfMagicMapping.class).quantity(2);
			while (pack.items.size() < pack.capacity()) pack.items.add(new Dagger());
		});
		h.spawn(full, pos);
		Item old = h.get(() -> Dungeon.hero.belongings.getItem(ScrollOfMagicMapping.class));
		choose(h, open(h, 1), old);
		h.chooseOption(0);
		h.waitReady();
		h.check(h.get(() -> counter() == null && old.quantity() == 1 && Dungeon.level.heaps.get(pos) != null
				&& Dungeon.level.heaps.get(pos).peek() == Reflect.get(full, "scroll")), "满包时奖励留在柜台");
	}
}
