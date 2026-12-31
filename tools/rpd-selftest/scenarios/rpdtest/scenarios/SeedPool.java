package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SeedSluice;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SeedPoolRoom;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.plants.Rotberry;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class SeedPool implements Scenario {
	public String describe() { return "淘种池分流、取消、读档与领取"; }

	private SeedSluice gate() {
		for (Mob m : Dungeon.level.mobs) if (m instanceof SeedSluice) return (SeedSluice)m;
		return null;
	}

	private void fill(Bag bag) {
		for (Item item : bag.items) if (item instanceof Bag) fill((Bag)item);
		while (bag.items.size() < bag.capacity()) bag.items.add(new Dagger());
	}

	private void open(H h) {
		h.input("点击分流闸", () -> GameScene.handleCell(gate().pos));
		h.frames(12);
		h.require(h.findWindow(WndOptions.class) != null, "分流闸可以操作");
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, Arena.SEED);
		for (int d = 2; d < Dungeon.layout.stride; d++) {
			h.gotoLevel(d, null);
			if (h.get(() -> gate() != null)) break;
		}
		h.require(h.get(() -> gate() != null && ((RegularLevel)Dungeon.level).room(gate().pos) instanceof SeedPoolRoom),
				"下水道主线有淘种池");
		int pos = h.get(() -> gate().pos);
		h.placeHero(pos - 1);
		h.world("观察水道", Dungeon::observe);
		h.saveAndReload();
		h.frames(40);
		h.check(h.get(() -> gate().sprite.visible && gate().sprite.alive), "读档后闸门仍可见");
		h.screenshot("pool");
		Item a = h.get(() -> Reflect.get(gate(), "upper"));
		Item b = h.get(() -> Reflect.get(gate(), "lower"));
		h.check(a instanceof Plant.Seed && b instanceof Plant.Seed && a.getClass() != b.getClass()
				&& !(a instanceof Rotberry.Seed) && !(b instanceof Rotberry.Seed), "两种不同的非任务种子");
		float now = h.get(Actor::now);
		open(h);
		h.screenshot("choice");
		h.chooseOption(2);
		h.check(h.get(() -> gate() != null && Actor.now() == now), "取消不花回合");
		h.saveAndReload();
		h.check(h.get(() -> Reflect.get(gate(), "upper").getClass() == a.getClass()
				&& Reflect.get(gate(), "lower").getClass() == b.getClass()), "重载不重抽");
		h.world("占满背包和种子袋", () -> fill(Dungeon.hero.belongings.backpack));
		open(h);
		h.chooseOption(0);
		h.check(h.get(() -> gate() != null && Dungeon.hero.belongings.getItem(a.getClass()) == null), "背包已满时仍能重选");
		h.world("腾出空位", () -> Dungeon.hero.belongings.backpack.items.removeIf(i -> i instanceof Dagger));
		open(h);
		h.chooseOption(1);
		h.waitReady();
		h.screenshot("after");
		h.check(h.get(() -> gate() == null && Actor.findChar(pos) == null && Dungeon.hero.belongings.getItem(b.getClass()) != null
				&& Dungeon.hero.belongings.getItem(a.getClass()) == null), "只拿到第二颗，原地不阻挡");
		h.saveAndReload();
		h.check(h.get(() -> gate() == null && Dungeon.hero.belongings.getItem(b.getClass()) != null), "读档不重复");
	}
}
