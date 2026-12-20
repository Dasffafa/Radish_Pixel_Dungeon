package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfMindVision;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShielding;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfDivination;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.GoldRadish;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.CrystalPathRoom;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import java.util.ArrayList;
import java.util.Arrays;
import rpdtest.H;
import rpdtest.Scenario;

public class RewardReroll implements Scenario {
	public String describe() { return "重抽未采用的奖励归还权重，水晶房按对应普通物品的稀有度排序"; }

	private static class Rewards extends CrystalPathRoom {
		int potions, scrolls;

		@Override
		public void addRewardItem(Category cat, ArrayList<Item> items, ArrayList<Item> dupes) {
			if (cat == Category.POTION) {
				int i = potions++;
				items.add(i == 0 ? new PotionOfShielding() : i == 1 ? new PotionOfMindVision() : new PotionOfFrost());
			} else {
				int i = scrolls++;
				items.add(i == 0 ? new ScrollOfDivination() : i == 1 ? new ScrollOfRemoveCurse() : new ScrollOfMirrorImage());
			}
		}
	}

	private static class Capture extends CavesLevel {
		final ArrayList<Class<?>> rewards = new ArrayList<>();

		@Override
		public Heap drop(Item item, int cell) {
			rewards.add(item.getClass());
			return new Heap();
		}
	}

	private void refund(H h, Category cat, int index) {
		Arrays.fill(cat.probs, 0);
		cat.probs[index] = cat.defaultProbs[index];
		float[] before = cat.probs.clone();
		Item item = Generator.random(cat);
		h.require(item.getClass() == cat.classes[index] && cat.probs[index] < before[index], cat + " 实际抽走候选");
		int drawn = cat.dropped;
		if (cat == Category.SCROLL) Generator.undoDrop(item.getClass());
		else Generator.undoDrop(item);
		h.check(Arrays.equals(cat.probs, before), cat + " 只归还被重抽的那一项，实际 " + cat.probs[index]);
		h.check(cat.dropped == drawn, cat + " 不倒退种子序列");
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		h.world("归还被舍弃的抽取结果", () -> {
			Bundle original = new Bundle();
			Generator.storeInBundle(original);
			try {
				refund(h, Category.WAND, 0);
				refund(h, Category.POTION, 1);
				refund(h, Category.SCROLL, 1);
				refund(h, Category.TRINKET, Arrays.asList(Category.TRINKET.classes).indexOf(GoldRadish.class));
				float[] weights = Category.WEP_T3.probs.clone();
				Generator.undoDrop(Category.WEP_T3.classes[0]);
				h.check(Arrays.equals(weights, Category.WEP_T3.probs), "静态权重不增加");
			} finally {
				Generator.restoreFromBundle(original);
			}
		});
		h.world("绘制水晶房，核对实际掉落顺序", () -> {
			Random.pushGenerator(359L);
			try {
				for (int i = 0; i < 8; i++) {
					Capture map = new Capture();
					map.setSize(Arena.W, Arena.W);
					Rewards room = new Rewards();
					room.set(2, 2, 10, 10);
					room.connected.put(new CrystalPathRoom(), new Room.Door(2, 6));
					room.paint(map);
					h.require(map.rewards.size() == 6, "六个格子各一件奖励");
					h.check(map.rewards.get(0) == PotionOfShielding.class
							&& map.rewards.get(1) == ScrollOfDivination.class,
							"合剂与秘卷按普通物品权重排序，先放体质合剂与预知秘卷 " + i
							+ " 实际 " + map.rewards.get(0).getSimpleName() + " / " + map.rewards.get(1).getSimpleName());
				}
			} finally {
				Random.popGenerator();
			}
		});
	}
}
