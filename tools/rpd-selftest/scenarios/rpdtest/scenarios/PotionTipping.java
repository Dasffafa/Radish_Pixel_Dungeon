package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfDragonsBlood;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.ChillingDart;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.HealingDart;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.BlandfruitBush;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.Reflection;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class PotionTipping implements Scenario {
	public String describe() { return "药水涂镖与种子涂药的入口、取消、数量、材料、回合和满包掉落"; }

	private int count(Class<? extends Item> kind) {
		int n = 0;
		for (Item item : Dungeon.hero.belongings) if (item.getClass() == kind) n += item.quantity();
		return n;
	}

	private WndOptions preview(H h, Dart darts, Item source) {
		boolean potion = source instanceof Potion;
		h.use(darts, potion ? "POTION" : "TIP");
		h.frames(4);
		WndBag bag = h.findWindow(WndBag.class);
		h.require(bag != null, "打开材料选择");
		h.world("选择涂药材料", () -> {
			WndBag.ItemSelector selector = Reflect.get(bag, "selector");
			h.require(selector.itemSelectable(source), "可选目标材料");
			if (potion) {
				Potion unknown = Reflection.newInstance(Potion.getUnknown().stream()
						.filter(Potion.SeedToPotion.types::containsValue).findFirst().orElseThrow());
				h.check(!selector.itemSelectable(unknown) && !unknown.isIdentified(), "未鉴定药剂不泄露药效");
				h.check(!selector.itemSelectable(new ElixirOfDragonsBlood().identify())
						&& !selector.itemSelectable(new Sungrass.Seed()), "无对应种子的药剂和种子不进入喷洒");
			} else {
				h.check(!selector.itemSelectable(new BlandfruitBush.Seed()), "没有涂药配方的种子不可选");
			}
			bag.hide();
			selector.onSelect(source);
		});
		h.frames(5);
		WndOptions confirm = h.findWindow(WndOptions.class);
		h.require(confirm != null, "显示涂药确认");
		h.world("核对材料标题和选项范围", () -> {
			List<?> children = Reflect.get(confirm, "members");
			Object title = children.stream().filter(IconTitle.class::isInstance).findFirst().orElseThrow();
			RenderedTextBlock label = Reflect.get(title, "tfLabel");
			h.check(Messages.titleCase(source.name()).equals(label.text()), "标题为实际选中的材料");
			h.check(confirm.camera.height <= PixelScene.uiCamera.height, "确认窗适合当前屏幕");
		});
		return confirm;
	}

	private void choose(H h, int index, int turns) {
		float time = h.now();
		h.chooseOption(index);
		h.waitReady();
		h.check(h.now() == time + turns, "操作耗时 " + turns + " 回合");
	}

	public void run(H h) {
		Arena.start(h);
		Hero hero = Dungeon.hero;
		h.give(new PotionBandolier());
		Dart darts = h.give(new Dart());
		PotionOfHealing potion = h.give(new PotionOfHealing());
		Sungrass.Seed seed = h.give(new Sungrass.Seed());
		h.world("没有天赋、旧天赋与新天赋", () -> {
			darts.quantity(11);
			potion.quantity(3);
			seed.quantity(3);
			hero.subClass = HeroSubClasses.WARDEN;
			h.check(!darts.actions(hero).contains("POTION") && darts.actions(hero).contains("TIP"), "无天赋只能用种子");
			hero.talents.get(3).put(Talent.MEDART_SPECIALIST, 1);
			h.check(darts.actions(hero).contains("POTION"), "旧药镖专家仍能喷洒");
			hero.talents.get(3).remove(Talent.MEDART_SPECIALIST);
			hero.talents.get(3).put(Talent.MORE_DARTS, 1);
			h.check(darts.actions(hero).contains("POTION"), "药水涂镖一级即可喷洒");
			Messages.setup(Languages.CHINESE);
		});
		preview(h, darts, potion);
		h.screenshot("potion");
		choose(h, 1, 0);
		h.check(h.get(() -> darts.quantity() == 11 && potion.quantity() == 3 && count(HealingDart.class) == 0), "取消不消耗");

		WndOptions first = preview(h, darts, potion);
		h.world("全局物品引用已改变", () -> Item.curItem = seed);
		choose(h, 0, 1);
		h.world("确认只结算一次", () -> {
			Reflect.call(first, "onSelect", new Class<?>[]{int.class}, 0);
			h.check(darts.quantity() == 7 && potion.quantity() == 2 && seed.quantity() == 3
					&& count(HealingDart.class) == 4, "一级只扣一瓶四枚，不消耗种子");
			hero.talents.get(3).put(Talent.MORE_DARTS, 2);
			Messages.setup(Languages.ENGLISH);
		});
		preview(h, darts, potion);
		h.screenshot("potion-en");
		choose(h, 0, 1);
		h.check(h.get(() -> count(HealingDart.class) == 10 && darts.quantity() == 1 && potion.quantity() == 1), "二级涂六枚");
		preview(h, darts, potion);
		choose(h, 0, 1);
		h.check(h.get(() -> count(HealingDart.class) == 11 && count(Dart.class) == 0
				&& !hero.belongings.contains(potion) && seed.quantity() == 3), "只有一枚时只产一枚");
		HealingDart tipped = h.get(() -> hero.belongings.getItem(HealingDart.class));
		h.check(h.get(() -> tipped.actions(hero).contains("CLEAN") && !tipped.actions(hero).contains("TIP")
				&& !tipped.actions(hero).contains("POTION")), "已涂药的飞镖只能清洗");
		h.use(tipped, "POTION");
		h.frames(3);
		h.check(h.findWindow(WndBag.class) == null, "直接执行也不能重复喷洒");

		Dart plain = h.give(new Dart());
		h.world("无天赋仍可涂药", () -> {
			plain.quantity(5);
			hero.talents.get(3).remove(Talent.MORE_DARTS);
			Messages.setup(Languages.CHINESE);
		});
		preview(h, plain, seed);
		choose(h, 1, 1);
		h.check(h.get(() -> plain.quantity() == 3 && seed.quantity() == 2 && count(HealingDart.class) == 13), "只用一粒种子");
		preview(h, plain, seed);
		choose(h, 0, 1);
		h.check(h.get(() -> count(Dart.class) == 0 && count(HealingDart.class) == 16
				&& !hero.belongings.contains(seed)), "涂满三枚正好耗两粒种子");

		Dart last = h.give(new Dart());
		PotionOfFrost frost = h.give(new PotionOfFrost());
		h.world("满背包", () -> {
			hero.talents.get(3).put(Talent.MORE_DARTS, 2);
			last.quantity(7);
			frost.quantity(2);
			Bag bag = hero.belongings.backpack;
			while (bag.items.size() < bag.capacity()) bag.items.add(new Dagger());
		});
		preview(h, last, frost);
		h.world("所选药剂已离开背包", () -> frost.detachAll(hero.belongings.backpack));
		choose(h, 0, 0);
		h.check(h.get(() -> last.quantity() == 7 && count(ChillingDart.class) == 0), "材料失效不扣飞镖");
		h.world("放回药剂", () -> h.require(frost.collect(), "药剂放回药带"));
		preview(h, last, frost);
		choose(h, 0, 1);
		h.check(h.get(() -> {
			Heap heap = Dungeon.level.heaps.get(hero.pos);
			return last.quantity() == 1 && frost.quantity() == 1 && heap != null && heap.items.stream()
					.anyMatch(i -> i instanceof ChillingDart && i.quantity() == 6);
		}), "满包时六枚寒霜飞镖落地");
	}
}
