package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TormentedSpirit;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.SoulEmber;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CorpseDust;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CorpseDust.DustWraith;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class WraithLoot implements Scenario {
	public String describe() { return "尸尘与诅咒玫瑰召唤的怨灵重载后不掉灵魂余烬"; }

	private int embers() {
		int total = 0;
		for (Heap heap : Dungeon.level.heaps.valueList()) {
			for (Item item : heap.items) if (item instanceof SoulEmber) total += item.quantity();
		}
		return total;
	}

	private long roll(float lower, float upper, int count) {
		for (long seed = 0; seed < 10000; seed++) {
			Random.pushGenerator(seed);
			try {
				float value = Random.Float();
				if (value >= lower && value < upper && Random.IntRange(1, 3) == count) return seed;
			} finally {
				Random.popGenerator();
			}
		}
		throw new AssertionError("缺少固定随机流");
	}

	private void kill(H h, Wraith mob, long seed, int expected, String name) {
		int before = embers();
		Random.pushGenerator(seed);
		try {
			mob.die(Dungeon.hero);
		} finally {
			Random.popGenerator();
		}
		h.check(embers() - before == expected, name + " 实掉 " + (embers() - before) + "，应为 " + expected);
	}

	public void run(H h) {
		Arena.start(h);
		h.world("放置尸尘", () -> Dungeon.level.drop(new CorpseDust(), Dungeon.hero.pos));
		h.tap(h.heroPos());
		for (int i = 0; i < 3 && h.get(() -> Dungeon.level.mobs.isEmpty()); i++) h.rest(1);
		int dust = h.get(() -> Dungeon.level.mobs.stream().filter(DustWraith.class::isInstance)
				.findFirst().get().id());
		h.world("诅咒玫瑰召唤", () -> {
			DriedRose rose = new DriedRose();
			Dungeon.hero.belongings.artifact = rose;
			rose.cursed = true;
			rose.activate(Dungeon.hero);
			DriedRose.roseRecharge recharge = Dungeon.hero.buff(DriedRose.roseRecharge.class);
			Random.pushGenerator(832);
			try {
				for (int i = 0; i < 2000 && Dungeon.level.mobs.size() == 1; i++) recharge.act();
			} finally {
				Random.popGenerator();
			}
			h.require(Dungeon.level.mobs.size() == 2, "两种来源各一只");
		});
		int rose = h.get(() -> Dungeon.level.mobs.stream().filter(m -> m.id() != dust).findFirst().get().id());
		h.require(h.get(() -> ((Wraith) Actor.findById(dust)).noSoulDrop
				&& ((Wraith) Actor.findById(rose)).noSoulDrop), "存档前两种召唤均不掉落");
		h.saveAndReload();
		h.world("同一命中随机流对照两种召唤", () -> {
			Wraith a = (Wraith) Actor.findById(dust);
			Wraith b = (Wraith) Actor.findById(rose);
			h.check(a.noSoulDrop && b.noSoulDrop, "读档保留两种来源");
			long success = roll(0, 0.35f, 3);
			kill(h, a, success, 0, "尸尘怨灵");
			kill(h, b, success, 0, "玫瑰怨灵");

			Bundle old = new Bundle();
			new Wraith().storeInBundle(old);
			DustWraith legacy = new DustWraith();
			legacy.restoreFromBundle(old);
			h.check(legacy.noSoulDrop, "旧档根据尸尘子类补回限制");
			Wraith plain = new Wraith();
			plain.restoreFromBundle(old);
			h.check(!plain.noSoulDrop, "普通旧档不误禁掉落");
		});
		Wraith plain = h.spawn(new Wraith(), Arena.c(5, 5));
		Wraith rare = h.spawn(new TormentedSpirit(), Arena.c(6, 5));
		Wraith miss = h.spawn(new Wraith(), Arena.c(7, 5));
		h.world("普通和稀有怨灵仍按各自概率", () -> {
			kill(h, plain, roll(0, 0.35f, 3), 3, "普通怨灵上限");
			long middle = roll(0.35f, 0.7f, 1);
			kill(h, rare, middle, 1, "咒缚灵");
			kill(h, miss, middle, 0, "普通怨灵未命中");
		});
	}
}
