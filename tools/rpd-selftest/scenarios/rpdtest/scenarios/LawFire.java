package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HalomethaneBurning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HolyLowBurinng;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.LawFragment;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.ScrollHolder;
import com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class LawFire implements Scenario {
	public String describe() { return "残页在地面、背包、卷轴筒和小偷身上遇火"; }

	static void burn(Char ch, int type) {
		Buff fire;
		if (type == 0) {
			fire = Buff.affect(ch, Burning.class);
			((Burning) fire).reignite(ch);
		} else if (type == 1) {
			fire = Buff.affect(ch, HalomethaneBurning.class);
			((HalomethaneBurning) fire).reignite(ch);
		} else {
			fire = Buff.affect(ch, HolyLowBurinng.class);
			((HolyLowBurinng) fire).reignite(ch);
		}
		Reflect.set(fire, "burnIncrement", 5);
		Reflect.call(fire, "act", new Class<?>[0]);
		fire.detach();
	}

	public void run(H h) {
		Arena.start(h);
		Thief thief = h.spawn(new Thief(), Arena.c(14, 10));
		h.world("地面和小偷手中的残页", () -> {
			int cell = Arena.c(9, 10);
			ScrollOfUpgrade upgrade = new ScrollOfUpgrade();
			Heap heap = Dungeon.level.drop(upgrade, cell);
			Dungeon.level.drop(new LawFragment().quantity(2), cell);
			heap.burn();
			h.check(heap.items.size() == 1 && heap.items.contains(upgrade), "地上整叠残页会烧毁，升级卷轴保留");
			thief.HT = thief.HP = 100;
			for (int i = 0; i < 3; i++) {
				thief.item = new LawFragment();
				burn(thief, i);
				h.check(thief.item == null, "小偷手中的残页烧毁，火焰 " + i);
			}
			for (Item item : Dungeon.hero.belongings.backpack.items.toArray(new Item[0])) {
				if (!item.unique && (item instanceof Scroll || item instanceof MysteryMeat || item instanceof FrozenCarpaccio)) {
					item.detachAll(Dungeon.hero.belongings.backpack);
				}
			}
		});
		LawFragment paper = h.give(new LawFragment());
		h.world("背包只烧掉一张", () -> {
			paper.quantity(7);
			h.require(Dungeon.hero.belongings.backpack.items.contains(paper), "残页未装入容器");
			for (int i = 0; i < 3; i++) {
				int count = paper.quantity();
				burn(Dungeon.hero, i);
				h.check(paper.quantity() == count - 1, "主背包只烧一页，火焰 " + i);
			}
		});
		ScrollHolder holder = h.give(new ScrollHolder());
		h.world("卷轴筒内的残页受到保护", () -> {
			h.require(holder.items.contains(paper), "残页已收入卷轴筒");
			int count = paper.quantity();
			for (int i = 0; i < 3; i++) burn(Dungeon.hero, i);
			h.check(paper.quantity() == count, "三种火焰均不烧卷轴筒内的残页");
		});
	}
}
