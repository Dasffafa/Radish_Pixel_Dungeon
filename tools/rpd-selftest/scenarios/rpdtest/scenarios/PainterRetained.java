package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TormentedSpirit;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.MagicPaper;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTransmutation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.InventoryStone;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfIntuition;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUpgrade;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.List;

import static rpdtest.scenarios.Arena.c;
import static rpdtest.scenarios.PainterDrawing.*;

public class PainterRetained implements Scenario {
	public String describe() { return "直觉符石保留、嬗变失败退卷、连续升级与净化亡魂"; }

	private void pick(H h, Item painting, String action, Item target) {
		h.use(painting, action);
		h.frames(4);
		WndBag win = h.findWindow(WndBag.class);
		h.require(win != null, "打开选物界面");
		WndBag.ItemSelector selector = h.get(() -> Reflect.get(win, "selector"));
		h.require(h.get(() -> selector.itemSelectable(target)), "目标可选 " + target.getClass().getSimpleName());
		select(h, selector, target);
	}

	private void guess(H h, Item stone, Item target) {
		h.world("拾取未鉴定药剂", () -> h.require(target.collect() && !target.isIdentified(), "未鉴定药剂"));
		pick(h, stone, InventoryStone.AC_USE, target);
		StoneOfIntuition.WndGuess wnd = h.findWindow(StoneOfIntuition.WndGuess.class);
		h.require(wnd != null, "直觉选择");
		h.input("猜对药剂", () -> {
			RedButton confirm = null;
			boolean matched = false;
			for (Object b : Reflect.<List<?>>get(wnd, "members")) {
				if (b instanceof RedButton) confirm = (RedButton) b;
				if (b instanceof IconButton && !matched) {
					Reflect.call(b, "onClick", new Class<?>[0]);
					matched = Reflect.getStatic(StoneOfIntuition.class, "curGuess") == target.getClass();
				}
			}
			h.require(matched && confirm != null, "找到正确选项");
			Reflect.call(confirm, "onClick", new Class<?>[0]);
		});
		h.waitReady();
	}

	public void run(H h) {
		PainterImp.begin(h);
		Rat observer = Arena.dummy(h, c(13, 10));
		MagicPaper supply = paper(h, 40);
		ScrollOfTransmutation change = h.give(new ScrollOfTransmutation());
		MagesStaff empty = h.give(new MagesStaff());
		draw(h, supply, change);
		Item returned = h.get(PainterDrawing::painting);
		pick(h, returned, Scroll.AC_READ, empty);
		h.waitReady();
		h.check(h.get(() -> painting() == returned && returned.actions(Dungeon.hero).contains(MagicPaper.AC_ERASE)
				&& observer.buff(Blindness.class) == null), "嬗变空杖退卷能洗稿，不泼墨");
		h.useAndWait(returned, MagicPaper.AC_ERASE);
		h.world("清除失明", () -> Buff.detach(observer, Blindness.class));

		Shortsword sword = h.give(new Shortsword());
		ScrollOfUpgrade upgrade = h.give(new ScrollOfUpgrade());
		draw(h, supply, upgrade);
		pick(h, h.get(PainterDrawing::painting), Scroll.AC_READ, sword);
		WndUpgrade window = h.findWindow(WndUpgrade.class);
		h.require(window != null, "画出的升级卷轴进入确认界面");
		h.input("确认升级", () -> Reflect.call(Reflect.get(window, "btnUpgrade"), "onClick", new Class<?>[0]));
		h.frames(5);
		h.closeWindows();
		h.waitReady();
		h.check(h.get(() -> painting() == null && sword.trueLevel() == 1 && Dungeon.hero.belongings.contains(upgrade)
				&& observer.buff(Blindness.class) != null), "画出的升级卷轴生效并泼墨，原件保留");
		h.world("清除失明", () -> Buff.detach(observer, Blindness.class));

		ScrollOfRemoveCurse purge = h.give(new ScrollOfRemoveCurse());
		h.give(new ScrollOfRemoveCurse());
		int originals = h.get(purge::quantity);
		draw(h, supply, purge);
		h.spawn(new TormentedSpirit(), c(11, 10));
		h.useAndWait(h.get(PainterDrawing::painting), Scroll.AC_READ);
		h.check(h.get(() -> painting() == null && Dungeon.hero.belongings.contains(purge) && purge.quantity() == originals
				&& Actor.findChar(c(11, 10)) == null && observer.buff(Blindness.class) != null),
				"祛邪净化亡魂只消耗画作，泼墨选仍活着的目标");
		h.world("清除失明", () -> Buff.detach(observer, Blindness.class));
		h.spawn(new TormentedSpirit(), c(9, 10));
		h.useAndWait(purge, Scroll.AC_READ);
		h.check(h.get(() -> Actor.findChar(c(9, 10)) == null && observer.buff(Blindness.class) == null
				&& purge.quantity() == originals - 1), "普通祛邪卷轴净化亡魂只扣一张，不泼墨");

		StoneOfIntuition intuition = h.give(new StoneOfIntuition());
		draw(h, supply, intuition);
		Item stone = h.get(PainterDrawing::painting);
		guess(h, stone, new PotionOfFrost());
		h.check(h.get(() -> painting() == stone && !stone.actions(Dungeon.hero).contains(MagicPaper.AC_ERASE)
				&& observer.buff(Blindness.class) == null), "首次猜对保留符石，不返纸，不泼墨");
		h.saveAndReload();
		Item saved = h.get(PainterDrawing::painting);
		h.check(h.get(() -> !saved.actions(Dungeon.hero).contains(MagicPaper.AC_ERASE)), "保存后仍不能洗去用过的符石");
		Rat restored = h.get(() -> (Rat) Actor.findChar(c(13, 10)));
		h.world("尝试洗去猜过的直觉符石", () -> {
			int count = Dungeon.hero.belongings.getItem(MagicPaper.class).quantity();
			saved.execute(Dungeon.hero, MagicPaper.AC_ERASE);
			h.check(painting() == saved && Dungeon.hero.belongings.getItem(MagicPaper.class).quantity() == count,
					"用过的画作不会因重复回调被洗去");
		});
		guess(h, saved, new PotionOfInvisibility());
		h.check(h.get(() -> painting() == null && restored.buff(Blindness.class) != null
				&& Dungeon.hero.belongings.getItem(StoneOfIntuition.class) != null), "第二次消耗画作才触发泼墨");
	}
}
