package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.InventoryStone;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfIntuition;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfIntuition.IntuitionUseTracker;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.utils.Reflection;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class IntuitionTries implements Scenario {
	public String describe() { return "感知符石猜错、猜对、连续使用与重载"; }

	private static int stones() {
		StoneOfIntuition s = Dungeon.hero.belongings.getItem(StoneOfIntuition.class);
		return s == null ? 0 : s.quantity();
	}

	private static int left() {
		IntuitionUseTracker uses = Dungeon.hero.buff(IntuitionUseTracker.class);
		return uses == null ? -1 : uses.usesLeft;
	}

	private static Potion fresh(H h) {
		Potion p = h.get(() -> Reflection.newInstance(Potion.getUnknown().iterator().next()));
		h.world("取得未鉴定药剂", () -> h.require(p.collect() && !p.isKnown(), "未鉴定药剂"));
		return p;
	}

	private void guess(H h, Potion p, boolean correct, int expected) {
		StoneOfIntuition stone = h.get(() -> Dungeon.hero.belongings.getItem(StoneOfIntuition.class));
		h.require(stone != null, "仍有感知符石");
		float time = h.get(Actor::now);
		h.use(stone, InventoryStone.AC_USE);
		h.frames(4);
		WndBag bag = h.findWindow(WndBag.class);
		h.require(bag != null, "选物");
		WndBag.ItemSelector selector = h.get(() -> Reflect.get(bag, "selector"));
		h.require(h.get(() -> selector.itemSelectable(p)), "目标可选");
		PainterDrawing.select(h, selector, p);
		StoneOfIntuition.WndGuess wnd = h.findWindow(StoneOfIntuition.WndGuess.class);
		h.require(wnd != null, "猜测弹窗");
		if (expected > 0) {
			h.world("提示剩余次数", () -> {
				boolean found = false;
				for (Object b : Reflect.<List<?>>get(wnd, "members")) {
					if (b instanceof RenderedTextBlock && ((RenderedTextBlock)b).text().contains(String.valueOf(expected))) found = true;
				}
				h.check(found && stone.desc().contains(String.valueOf(expected)), "物品和猜测界面均显示剩余 " + expected);
			});
		}
		h.input("猜测", () -> {
			boolean found = false;
			RedButton confirm = null;
			for (Object b : Reflect.<List<?>>get(wnd, "members")) {
				if (b instanceof RedButton) confirm = (RedButton)b;
				if (b instanceof IconButton && !found) {
					Reflect.call(b, "onClick", new Class<?>[0]);
					found = (Reflect.getStatic(StoneOfIntuition.class, "curGuess") == p.getClass()) == correct;
				}
			}
			h.require(found && confirm != null, "找到猜测选项");
			Reflect.call(confirm, "onClick", new Class<?>[0]);
		});
		h.waitReady();
		h.check(h.get(() -> p.isKnown() == correct && Actor.now() == time + 1), "只在猜对时鉴定，每次猜测都花一回合");
	}

	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		h.world("关闭测试模式", () -> Dungeon.challenges &= ~Challenges.TEST_MODE);
		h.give(new StoneOfIntuition().quantity(4));
		Potion first = fresh(h);
		guess(h, first, false, 0);
		h.check(h.get(() -> stones() == 3 && left() == -1), "无天赋首次猜错直接消耗");
		guess(h, first, true, 0);
		h.check(h.get(() -> stones() == 3 && left() == 1), "无天赋首次猜对保留一次");
		Potion second = fresh(h);
		guess(h, second, false, 0);
		h.check(h.get(() -> stones() == 2 && left() == -1), "无天赋第二次猜错消耗");
		h.world("精密直觉 +1", () -> Dungeon.hero.upgradeTalent(Talent.FINE_INTUITION));
		guess(h, second, false, 3);
		h.check(h.get(() -> stones() == 2 && left() == 2), "第一次猜错还余两次");
		h.saveAndReload();
		Potion saved = h.get(() -> Dungeon.hero.belongings.getItem(second.getClass()));
		guess(h, saved, false, 2);
		h.check(h.get(() -> stones() == 2 && left() == 1), "重载后第二次猜错还余一次");
		guess(h, saved, false, 1);
		h.check(h.get(() -> stones() == 1 && left() == -1), "第三次猜错只消耗一颗");
		h.world("精密直觉 +2", () -> Dungeon.hero.upgradeTalent(Talent.FINE_INTUITION));
		guess(h, saved, true, 3);
		h.check(h.get(() -> stones() == 1 && left() == 2), "下一颗猜对后还余两次");
		Potion third = fresh(h);
		guess(h, third, false, 2);
		h.check(h.get(() -> stones() == 1 && left() == 1), "中间猜错还余一次");
		guess(h, third, true, 1);
		h.check(h.get(() -> stones() == 0 && left() == -1), "第三次猜对仍会消耗，计数清空");
	}
}
