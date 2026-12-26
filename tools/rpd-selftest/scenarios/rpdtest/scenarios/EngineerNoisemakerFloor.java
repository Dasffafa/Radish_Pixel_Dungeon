package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Noisemaker;
import com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerNoisemakerFloor implements Scenario {

	@Override
	public String describe() {
		return "鞭炮落空、携带者死亡、地面状态读档和同堆引信冻结";
	}

	private static Noisemaker grounded(int cell) {
		Heap heap = Dungeon.level.heaps.get(cell);
		if (heap != null) {
			for (Object item : heap.items) if (item instanceof Noisemaker) return (Noisemaker) item;
		}
		return null;
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		int pos = h.heroPos(), cell = pos + 4, other = pos - 4;
		Noisemaker stack = h.give(new Noisemaker());
		h.world("爆破手投掷", () -> {
			Dungeon.hero.subClass = HeroSubClasses.GRENADIER;
			stack.quantity(3);
		});
		h.useOn(stack, Bomb.AC_LIGHTTHROW, cell);
		h.check(h.get(() -> grounded(cell) != null && grounded(cell).fuse != null), "落空后仍在地面等待");
		Rat carrier = h.spawn(new Rat(), other);
		h.affect(carrier, Paralysis.class, 30);
		h.useOn(stack, Bomb.AC_LIGHTTHROW, other);
		h.world("携带者提前死亡", () -> {
			Noisemaker.Attached effect = carrier.buff(Noisemaker.Attached.class);
			h.checkFatal(effect != null && !effect.desc().contains("!!!"), "携带者获得可查看的附着效果");
			carrier.die(Dungeon.hero);
			h.check(grounded(other) != null && grounded(other).fuse != null, "携带者死亡后仅落下一枚已点燃鞭炮");
		});
		h.saveAndReload();
		h.check(h.get(() -> grounded(cell) != null && grounded(cell).fuse != null
				&& !grounded(cell).doPickUp(Dungeon.hero, cell)
				&& grounded(other) != null && grounded(other).fuse != null),
				"读档后已开始引敌的鞭炮仍在运作，不能被捡起");
		h.check(h.get(() -> {
			String armed = Messages.get(Noisemaker.class, "desc_armed");
			return !armed.contains("!!!") && grounded(cell) != null && grounded(cell).displayInfo().contains(armed);
		}), "读档后地面鞭炮提示已无法掐灭");
		Rat passing = h.spawn(new Rat(), cell);
		h.affect(passing, Paralysis.class, 60);
		h.world("经过地面鞭炮", () -> passing.HP = passing.HT = 300);
		h.rest(2);
		h.check(h.get(() -> passing.HP < 300 && grounded(cell) == null && grounded(other) != null),
				"踩到后引爆，不影响另一侧的鞭炮");
		int empty = pos + 3 * h.get(() -> Dungeon.level.width());
		h.world("普通职业引信", () -> Dungeon.hero.subClass = HeroSubClasses.HACKER);
		h.useOn(h.get(() -> Dungeon.hero.belongings.getItem(Noisemaker.class)), Bomb.AC_LIGHTTHROW, empty);
		h.world("冻住压在生肉下的两根引信", () -> {
			Noisemaker delayed = grounded(empty);
			h.checkFatal(delayed != null && delayed.fuse != null, "普通职业仍按原有引信延时启动");
			String burning = Messages.get(Noisemaker.class, "desc_burning");
			h.check(!burning.contains("!!!") && delayed.displayInfo().contains(burning), "引信燃尽前提示可以掐灭");
			Bomb bomb = new Bomb();
			bomb.fuse = new Bomb.Fuse().ignite(bomb);
			Actor.addDelayed(bomb.fuse, 2f);
			Dungeon.level.drop(bomb, empty);
			Heap heap = Dungeon.level.drop(new MysteryMeat(), empty);
			h.checkFatal(heap.peek() instanceof MysteryMeat, "先处理生肉，再处理两枚炸弹");
			Freezing.freeze(empty);
			h.check(heap.peek() instanceof FrozenCarpaccio && bomb.fuse == null && delayed.fuse == null,
					"得到冷冻生肉片，普通炸弹和未启动的鞭炮都熄灭");
			h.check(!delayed.displayInfo().contains(burning), "熄灭后不再显示燃烧提示");
			Bomb.detonateLit(empty);
			h.check(heap.items.contains(bomb) && heap.items.contains(delayed), "击退弹不会引爆已熄灭的炸弹和鞭炮");
			Freezing.freeze(other);
			Noisemaker active = grounded(other);
			h.checkFatal(active != null && active.fuse != null, "已开始引敌的鞭炮不被冻灭");
			Bomb.detonateLit(other);
			h.check(grounded(other) == null && active.fuse == null, "击退弹仍能引爆已开始引敌的鞭炮");
		});
	}
}
