package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import rpdtest.H;
import rpdtest.Scenario;

public class ImpVaultFullPack implements Scenario {
	public String describe() { return "带回雕像后暂存奖励、满包交还与防重复掉落"; }

	private int countAt(int pos) {
		Heap heap = Dungeon.level.heaps.get(pos);
		int count = 0;
		if (heap != null) {
			for (Item item : heap.items) if (item instanceof PotionOfHealing) count += item.quantity();
		}
		return count;
	}

	public void run(H h) {
		ImpVault.enter(h, "RPDTEST");
		ImpVault.takeStatue(h);
		ImpVault.leave(h);
		h.frames(15);
		h.screenshot("reward-held");
		h.check(h.get(() -> Imp.Quest.pendingStatue && Imp.Quest.reward instanceof PotionOfHealing
				&& Dungeon.hero.belongings.getItem(PotionOfHealing.class) == null), "交还之前奖励由小恶魔保管");
		ImpVault.decide(h, 2);
		h.saveAndReload();
		h.require(h.get(() -> Imp.Quest.pendingStatue && Imp.Quest.reward instanceof PotionOfHealing
				&& !Imp.Quest.earnedShop() && ImpVault.imp() != null), "暂缓后读档保留奖励且不开店");
		int pos = h.get(() -> ImpVault.imp().pos);
		h.world("填满背包后交还雕像", () -> {
			Bag pack = Dungeon.hero.belongings.backpack;
			int free = pack.capacity() - pack.items.size();
			for (int i = 0; i < free; i++) h.require(new ClothArmor().collect(), "填充装备");
			h.require(!pack.canHold(Imp.Quest.reward) && countAt(pos) == 0, "背包已满，小恶魔脚下没有药剂");
		});
		ImpVault.decide(h, 0);
		h.frames(40);
		h.screenshot("reward-dropped");
		h.check(h.get(() -> !Imp.Quest.pendingStatue && Imp.Quest.reward == null
				&& Imp.Quest.earnedShop() && ImpVault.imp() == null && countAt(pos) == 1), "满包时只掉落一瓶并开店");
		h.saveAndReload();
		h.check(h.get(() -> countAt(pos) == 1 && !Imp.Quest.resolveStatue(false)
				&& !Imp.Quest.resolveStatue(true)), "读档后不重复掉落或结算");
	}
}
