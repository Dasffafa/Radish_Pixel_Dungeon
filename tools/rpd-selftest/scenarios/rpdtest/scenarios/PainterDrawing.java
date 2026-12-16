package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.MagicPaper;
import com.shatteredpixel.shatteredpixeldungeon.items.TengusMask;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlast;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChooseSubclass;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class PainterDrawing implements Scenario {
	public String describe() { return "面具转职、五类消耗品、画作分包、取消、读档与用后限次"; }

	static void start(H h) {
		Arena.start(h, HeroClasses.MOONLIGHT);
		h.world("画师天赋", () -> {
			Dungeon.hero.lvl = 15;
			Dungeon.hero.subClass = HeroSubClasses.PAINTER;
			Talent.initSubclassTalents(Dungeon.hero);
		});
	}

	static Item painting() {
		for (Item item : Dungeon.hero.belongings.backpack) {
			if (item.isPainting()) return item;
		}
		return null;
	}

	static MagicPaper paper(H h, int count) {
		MagicPaper paper = new MagicPaper();
		paper.quantity(count);
		return h.give(paper);
	}

	static WndBag.ItemSelector open(H h, MagicPaper paper) {
		h.use(paper, MagicPaper.AC_PAINT);
		h.frames(3);
		WndBag bag = h.findWindow(WndBag.class);
		h.require(bag != null, "打开绘画背包");
		return h.get(() -> Reflect.get(bag, "selector"));
	}

	static void select(H h, WndBag.ItemSelector selector, Item source) {
		WndBag bag = h.findWindow(WndBag.class);
		h.world("选定原件", () -> {
			bag.hide();
			selector.onSelect(source);
		});
		h.frames(3);
	}

	static void draw(H h, MagicPaper paper, Item item) {
		WndBag.ItemSelector selector = open(h, paper);
		h.require(h.get(() -> selector.itemSelectable(item)), "绘画列表允许选择原件");
		select(h, selector, item);
	}

	public void run(H h) {
		h.newGame(HeroClasses.MOONLIGHT, "RPDDRAW");
		h.world("面具前的月华", () -> Dungeon.hero.lvl = 15);
		TengusMask mask = h.give(new TengusMask());
		MagicPaper paper = paper(h, 60);
		h.give(new PotionBandolier());
		PotionOfHealing potion = h.give(new PotionOfHealing());
		h.give(new PotionOfHealing());
		Food food = h.give(new Food());
		ScrollOfIdentify scroll = h.give(new ScrollOfIdentify());
		StoneOfBlast stone = h.give(new StoneOfBlast());
		Sungrass.Seed seed = h.give(new Sungrass.Seed());
		h.saveAndReload();
		Hero hero = h.get(() -> Dungeon.hero);
		h.check(h.get(() -> HeroSubClasses.fromSaveName("JUTTE_CHAMPION") == HeroSubClasses.JUTTE_CHAMPION
				&& hero.heroClass.subClasses()[2] == HeroSubClasses.PAINTER), "十手冠军保留旧档，第三个可选位置为画师");
		h.check(h.get(() -> !paper.actions(hero).contains(MagicPaper.AC_PAINT)), "月华转职前不能画");
		TengusMask loadedMask = h.get(() -> hero.belongings.getItem(TengusMask.class));
		h.use(loadedMask, mask.defaultAction());
		h.frames(5);
		h.require(h.findWindow(WndChooseSubclass.class) != null, "天狗面具打开转职页面");
		h.screenshot("mask");
		h.closeWindows();
		h.check(h.get(() -> hero.subClass == HeroSubClasses.NONE), "关闭预览不提前转职");
		h.input("选择画师", () -> loadedMask.choose(HeroSubClasses.PAINTER));
		h.waitReady();
		h.check(h.get(() -> hero.talents.get(2).keySet().containsAll(java.util.Arrays.asList(
				Talent.MASTERSTROKE, Talent.PAINTED_FEAST, Talent.INK_EROSION))
				&& !hero.belongings.contains(loadedMask)), "面具消耗并开放三个天赋");

		MagicPaper supply = h.get(() -> hero.belongings.getItem(MagicPaper.class));
		PotionOfHealing original = h.get(() -> hero.belongings.getItem(PotionOfHealing.class));
		WndBag.ItemSelector options = open(h, supply);
		h.check(h.get(() -> options.itemSelectable(original) && options.itemSelectable(hero.belongings.getItem(food.getClass()))
				&& options.itemSelectable(hero.belongings.getItem(seed.getClass()))
				&& options.itemSelectable(hero.belongings.getItem(scroll.getClass()))
				&& options.itemSelectable(hero.belongings.getItem(stone.getClass()))
				&& !options.itemSelectable(supply) && !options.itemSelectable(potion)), "仅列出实际持有的五类消耗品");
		h.screenshot("choices");
		select(h, options, null);
		h.check(h.get(() -> supply.quantity() == 60 && hero.paintedItems.isEmpty()), "取消绘画不扣纸、不占次数");
		draw(h, supply, original);
		Item copy = h.get(PainterDrawing::painting);
		h.require(copy instanceof PotionOfHealing, "画出治疗药剂");
		h.check(h.get(() -> copy != original && copy.quantity() == 1 && original.quantity() == 2
				&& !copy.isSimilar(original) && !original.isSimilar(copy) && supply.quantity() == 50
				&& hero.belongings.getItem(PotionBandolier.class).contains(copy)), "扣十张纸，画作与原件同在药带但不堆叠");
		h.check(h.get(() -> copy.status() != null && copy.title().contains(copy.name())
				&& !copy.actions(hero).contains(Item.AC_DROP) && !Shopkeeper.canSell(copy)
				&& copy.actions(hero).contains(Item.AC_THROW)), "画作可区分，保留投掷用法且不能放下或变卖");
		h.input("检查药带中的画作标记", () -> GameScene.show(new WndBag(hero.belongings.getItem(PotionBandolier.class))));
		h.frames(4);
		h.screenshot("painted");
		h.closeWindows();
		h.use(supply, MagicPaper.AC_PAINT);
		h.check(h.findWindow(WndBag.class) == null && supply.quantity() == 50, "子包中的画作也会锁住下一次绘画");
		h.saveAndReload();
		MagicPaper saved = h.get(() -> Dungeon.hero.belongings.getItem(MagicPaper.class));
		Item restored = h.get(PainterDrawing::painting);
		h.check(h.get(() -> Dungeon.hero.hasSubClass(HeroSubClasses.PAINTER)
				&& Dungeon.hero.belongings.getAllItems(PotionOfHealing.class).size() == 2
				&& restored instanceof PotionOfHealing && Dungeon.hero.paintedItems.size() == 1), "读档恢复转职、画作、原件和次数");
		h.use(restored, Potion.AC_DRINK);
		h.waitReady();
		WndBag.ItemSelector after = open(h, saved);
		h.check(h.get(() -> painting() == null && Dungeon.hero.belongings.getItem(PotionOfHealing.class).quantity() == 2
				&& !after.itemSelectable(Dungeon.hero.belongings.getItem(PotionOfHealing.class))
				&& after.itemSelectable(Dungeon.hero.belongings.getItem(StoneOfBlast.class))), "喝掉画作后只禁用画过的种类");
		Item originalScroll = h.get(() -> Dungeon.hero.belongings.getItem(ScrollOfIdentify.class));
		select(h, after, originalScroll);
		Item paintedScroll = h.get(PainterDrawing::painting);
		h.use(paintedScroll, Scroll.AC_READ);
		h.frames(3);
		WndBag choose = h.findWindow(WndBag.class);
		h.require(choose != null, "画出的鉴定卷轴进入目标选择");
		select(h, h.get(() -> Reflect.get(choose, "selector")), null);
		h.check(h.get(() -> painting() == paintedScroll), "已知卷轴取消后仍持有画作");
		LeatherArmor unknown = new LeatherArmor();
		h.world("取得未鉴定护甲", () -> h.require(unknown.collect() && !unknown.isIdentified(), "未鉴定护甲"));
		h.use(paintedScroll, Scroll.AC_READ);
		h.frames(3);
		WndBag again = h.findWindow(WndBag.class);
		h.require(again != null, "可以再次使用");
		select(h, h.get(() -> Reflect.get(again, "selector")), unknown);
		h.waitReady();
		h.check(h.get(() -> painting() == null && unknown.isIdentified() && Dungeon.hero.belongings.contains(originalScroll)),
				"鉴定成功只消耗画作");
	}
}
