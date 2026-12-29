package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.MagicPaper;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.food.HalfFood;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUseItem;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.List;

import static rpdtest.scenarios.PainterDrawing.*;

public class PainterImp implements Scenario {
	public String describe() { return "画师洗稿、合纸、用光后收回、重复口粮与子包满包"; }

	static void begin(H h) {
		start(h);
		h.world("画师获得恶魔之力", () -> {
			Hero hero = Dungeon.hero;
			hero.lvl = 30;
			hero.powerOfImp = true;
			Talent.initT4Talents(hero);
			h.check(hero.talentPointsAvailable(4) == 12 && hero.talents.get(3).containsKey(Talent.PAPER_RECOVERY)
					&& hero.talents.get(3).containsKey(Talent.INK_SPLASH), "画师满级可点12点");
			hero.talents.get(2).put(Talent.MASTERSTROKE, 3);
			hero.talents.get(2).put(Talent.PAINTED_FEAST, 3);
			hero.talents.get(3).put(Talent.PAPER_RECOVERY, 4);
			hero.talents.get(3).put(Talent.INK_SPLASH, 4);
		});
	}

	private static int sheets() {
		MagicPaper paper = Dungeon.hero.belongings.getItem(MagicPaper.class);
		return paper == null ? 0 : paper.quantity();
	}

	public void run(H h) {
		begin(h);
		h.give(new PotionBandolier());
		PotionOfHealing potion = h.give(new PotionOfHealing());
		h.give(new Sungrass.Seed());
		draw(h, paper(h, 8), potion);
		h.check(h.get(() -> sheets() == 0 && !potion.actions(Dungeon.hero).contains(MagicPaper.AC_ERASE)
				&& Dungeon.hero.belongings.getItem(PotionBandolier.class).contains(painting())), "原件无洗稿，纸用尽，画作收在药带");
		h.saveAndReload();
		Hero hero = h.get(() -> Dungeon.hero);
		Rat target = Arena.dummy(h, Arena.c(12, 10));
		Item copy = h.get(PainterDrawing::painting);
		h.world("未学洗稿", () -> {
			hero.talents.get(3).put(Talent.PAPER_RECOVERY, 0);
			h.check(!copy.actions(hero).contains(MagicPaper.AC_ERASE), "没学洗稿的旧画不显示按钮");
			hero.talents.get(3).put(Talent.PAPER_RECOVERY, 4);
		});
		h.input("检查实物详情", () -> GameScene.show(new WndUseItem(null, copy)));
		h.frames(5);
		WndUseItem info = h.findWindow(WndUseItem.class);
		h.screenshot("erase");
		RedButton erase = h.get(() -> {
			for (Object b : Reflect.<List<?>>get(info, "members")) {
				if (b instanceof RedButton && ((RedButton) b).text().equals("洗稿")) return (RedButton) b;
			}
			return null;
		});
		h.require(erase != null, "画作上显示洗稿");
		float t = h.now();
		h.input("从按钮洗稿", () -> Reflect.call(erase, "onClick", new Class<?>[0]));
		h.waitReady();
		h.check(h.now() == t + 1 && h.get(() -> sheets() == 4 && painting() == null
				&& hero.belongings.getItem(PotionOfHealing.class).quantity() == 1 && target.buff(Blindness.class) == null),
				"实际洗稿花1回合，返4张纸，保留原件，不泼墨");
		h.world("重复回调", () -> {
			copy.execute(hero, MagicPaper.AC_ERASE);
			h.check(sheets() == 4 && painting() == null, "不重复返还纸张");
		});
		paper(h, 40);
		MagicPaper supply = h.get(() -> hero.belongings.getItem(MagicPaper.class));
		WndBag.ItemSelector sel = open(h, supply);
		h.check(h.get(() -> !sel.itemSelectable(hero.belongings.getItem(PotionOfHealing.class))
				&& sel.itemSelectable(hero.belongings.getItem(Sungrass.Seed.class))), "原种类仍画过，可以改画种子");
		select(h, sel, null);
		for (int n = 1; n <= 4; n++) {
			int rank = n;
			h.world("调整洗稿等级", () -> hero.talents.get(3).put(Talent.PAPER_RECOVERY, rank));
			int before = h.get(PainterImp::sheets);
			h.use(supply, MagicPaper.AC_RATION);
			Item food = h.get(PainterDrawing::painting);
			h.useAndWait(food, MagicPaper.AC_ERASE);
			h.check(h.get(() -> sheets() == before - 8 + rank && painting() == null
					&& target.buff(Blindness.class) == null), "口粮反复画，洗稿 +" + rank + " 只合回相应纸张");
		}
		Food half = h.give(new HalfFood(new SmallRation()));
		draw(h, supply, half);
		Item fresh = h.get(PainterDrawing::painting);
		h.check(h.get(() -> fresh.actions(hero).contains(MagicPaper.AC_ERASE)), "直接临摹的半份小包口粮也能洗稿");
		h.useAndWait(fresh, MagicPaper.AC_ERASE);

		PotionOfFrost frost = h.give(new PotionOfFrost());
		h.world("满背包且只剩8张纸", () -> {
			supply.quantity(8);
			PainterMaterials.fillPack(h);
		});
		Sungrass.Seed seed = h.get(() -> hero.belongings.getItem(Sungrass.Seed.class));
		draw(h, supply, seed);
		Item painted = h.get(PainterDrawing::painting);
		h.check(h.get(() -> painted.actionName(MagicPaper.AC_ERASE, hero).equals("洗稿")), "种子按钮用相同本地化名称");
		h.useAndWait(painted, MagicPaper.AC_ERASE);
		h.check(h.get(() -> sheets() == 4 && painting() == null && hero.belongings.contains(seed)), "洗稿能利用空出来的格子");
		MagicPaper last = paper(h, 4);
		draw(h, last, frost);
		h.world("收进药带后重新填满背包", () -> PainterMaterials.fillPack(h));
		h.useAndWait(h.get(PainterDrawing::painting), MagicPaper.AC_ERASE);
		h.check(h.get(() -> sheets() == 0 && painting() == null && Dungeon.level.heaps.get(hero.pos) != null
				&& Dungeon.level.heaps.get(hero.pos).peek() instanceof MagicPaper
				&& Dungeon.level.heaps.get(hero.pos).peek().quantity() == 4), "药带画作洗掉后背包仍满，四张纸落在脚下");
	}
}
