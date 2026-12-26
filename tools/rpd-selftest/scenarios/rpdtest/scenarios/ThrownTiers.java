package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.TestMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTransmutation;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BreakBall;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.FishingSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Senbon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Shuriken;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingClub;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Trident;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ShopRoom;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.Arrays;

public class ThrownTiers implements Scenario {
	public String describe() { return "千本和破坏球的生成、嬗变、商店与分支旧档"; }

	private static class Shop extends ShopRoom {
		static boolean offers(Class<?> type) {
			for (Item item : generateItems()) if (type.isInstance(item)) return true;
			return false;
		}
	}

	private void checkPool(H h, MissileWeapon sample, int tier, MissileWeapon other) {
		String name = sample.name();
		h.check(sample.tier == tier && sample.min(0) <= sample.max(0)
				&& sample.min(3) <= sample.max(3), name + " 阶数与备用伤害范围");
		for (Category cat : Generator.misTiers) {
			boolean here = cat == Generator.misTiers[tier - 1];
			int index = Arrays.asList(cat.classes).indexOf(sample.getClass());
			h.check(here ? index >= 0 && cat.defaultProbs[index] == 3 : index < 0, name + " " + cat);
		}
		Generator.fullReset();
		int draws = 0;
		Category pool = Generator.misTiers[tier - 1];
		for (int i = 0; i < 12; i++) if (Generator.random(pool).getClass() == sample.getClass()) draws++;
		h.check(draws == 3, name + " 每轮与同阶等权 " + draws);
		for (boolean defaults : new boolean[]{false, true}) {
			boolean found = false;
			for (int i = 0; i < 120; i++) {
				if (Generator.randomMissile(tier == 2 ? 0 : 4, defaults).getClass() == sample.getClass()) {
					found = true;
					break;
				}
			}
			h.check(found, name + " 楼层掉落，默认权重 " + defaults);
		}
		boolean inbound = false;
		for (int i = 0; i < 40 && !inbound; i++) inbound = ScrollOfTransmutation.changeItem(other).getClass() == sample.getClass();
		h.check(inbound && ((MissileWeapon)ScrollOfTransmutation.changeItem(sample)).tier == tier, name + " 同阶双向嬗变");
		int index = Arrays.asList(pool.classes).indexOf(sample.getClass());
		if (index < 0) return;
		for (FloorLayout layout : FloorLayout.values()) {
			Dungeon.layout = layout;
			Dungeon.depth = layout.at(tier == 2 ? 6 : 21);
			Arrays.fill(pool.probs, 0);
			pool.probs[index] = 1;
			h.check(Shop.offers(sample.getClass()), name + " 商店 " + layout);
		}
	}

	private void transmutation(H h) {
		MissileWeapon[] otherStacks = {new FishingSpear(), new Shuriken(), new Senbon()};
		for (MissileWeapon stack : otherStacks) {
			stack.level(1);
			stack.quantity(1);
			h.require(stack.collect(), "保留背包里原有的 +1 投武");
		}
		ThrowingClub club = new ThrowingClub();
		club.level(2);
		club.quantity(3);
		h.require(club.collect(), "准备 +2 投棒");
		boolean[] seen = new boolean[otherStacks.length];
		for (int i = 0; i < 40; i++) {
			MissileWeapon replacement = (MissileWeapon) ScrollOfTransmutation.changeItem(club);
			h.require(replacement != null, "获取同阶嬗变结果");
			for (int n = 0; n < otherStacks.length; n++) {
				if (replacement.getClass() == otherStacks[n].getClass() && !seen[n]) {
					seen[n] = true;
					h.check(replacement.trueLevel() == 2 && replacement.quantity() == 1
							&& otherStacks[n].trueLevel() == 1 && otherStacks[n].quantity() == 1,
							"嬗变不与中途的 +1 投武提前合堆 " + replacement.getClass().getSimpleName());
				}
			}
			if (seen[0] && seen[1] && seen[2]) break;
		}
		h.check(seen[0] && seen[1] && seen[2] && club.quantity() == 3,
				"覆盖全部二阶结果，生成候选物不更改原堆");
	}

	private void oldDecks(H h) {
		Generator.fullReset();
		Generator.ensureBranchState(Branches.MOSS);
		Bundle old = new Bundle();
		Generator.storeInBundle(old);
		old.put("mis_t1_branch_main_probs", new float[]{2, 1, 0, 1, 0});
		old.put("mis_t2_branch_main_probs", new float[]{0, 2, 1});
		old.put("mis_t5_branch_main_probs", new float[]{1, 0, 3});
		old.put("mis_t2_branch_moss_probs", new float[]{3, 0, 2});
		old.put("mis_t5_branch_moss_probs", new float[]{0, 0, 0});
		Generator.restoreFromBundle(old);
		h.check(Arrays.equals(Category.MIS_T1.probs, new float[]{2, 1, 0}), "旧一阶只保留原三项");
		h.check(Arrays.equals(Category.MIS_T2.probs, new float[]{0, 2, 1, 3}), "主线二阶保留消耗记录");
		h.check(Arrays.equals(Category.MIS_T5.probs, new float[]{1, 0, 3, 3}), "主线五阶只补破坏球");
		Generator.ensureBranchState(Branches.MOSS);
		h.check(Arrays.equals(Category.MIS_T2.probs, new float[]{3, 0, 2, 3}), "支线独立补千本");
		h.check(Generator.random(Category.MIS_T5) instanceof BreakBall, "支线原五阶已抽空");
		Bundle updated = new Bundle();
		Generator.storeInBundle(updated);
		Generator.restoreFromBundle(updated);
		Generator.ensureBranchState(Branches.MOSS);
		h.check(Arrays.equals(Category.MIS_T5.probs, new float[]{0, 0, 0, 2}), "再读档不补回已抽取的球");
	}

	public void run(H h) {
		Arena.start(h);
		h.world("掉落池和旧档", () -> {
			Bundle saved = new Bundle();
			Generator.storeInBundle(saved);
			int depth = Dungeon.depth;
			FloorLayout layout = Dungeon.layout;
			Random.pushGenerator(7601);
			try {
				checkPool(h, new Senbon(), 2, new FishingSpear());
				checkPool(h, new BreakBall(), 5, new Trident());
				oldDecks(h);
				transmutation(h);
			} finally {
				Random.popGenerator();
				Generator.restoreFromBundle(saved);
				Dungeon.layout = layout;
				Dungeon.depth = depth;
			}
			TestMissile tool = new TestMissile();
			Reflect.call(tool, "buildList", new Class[0]);
			h.check(Reflect.call(tool, "idToMissile", new Class[]{int.class}, 15) == Senbon.class
					&& Reflect.call(tool, "idToMissile", new Class[]{int.class}, 17) == BreakBall.class, "保留测试投武序号并追加破坏球");
			Senbon needles = new Senbon();
			h.check(needles.STRReq(0) == 11 && !needles.stackable && needles.random().quantity() == 1, "千本单束生成，基础力量需求 11");
			BreakBall ball = new BreakBall();
			ball.repair(-31f);
			BreakBall copy = (BreakBall) ball.duplicate();
			h.check(copy.tier == 5 && copy.baseStrReq == ball.baseStrReq && copy.variant == ball.variant
					&& copy.durabilityLeft() == 69f, "破坏球读档保留质量、外观和耐久");
		});
	}
}
