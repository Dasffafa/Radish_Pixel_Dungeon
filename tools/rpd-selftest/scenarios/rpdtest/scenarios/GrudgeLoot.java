package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Grudge;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class GrudgeLoot implements Scenario {
	public String describe() { return "缠怨灵只诅咒实际产出的武器，掉落次数只记一次"; }

	public static class Guaranteed extends Grudge {
		@Override public float lootChance() { return 1f; }
	}

	public void run(H h) {
		Arena.start(h);
		int cell = Arena.c(7, 7);
		Grudge mob = h.spawn(new Guaranteed(), cell);
		h.world("击杀后检查地上实际物品", () -> {
			Random.pushGenerator(924);
			try {
				mob.die(Dungeon.hero);
			} finally {
				Random.popGenerator();
			}
			Heap heap = Dungeon.level.heaps.get(cell);
			h.check(heap != null && heap.items.stream().anyMatch(item ->
					item instanceof Weapon && item.cursed && item.cursedKnown), "地面实际掉落的武器标有诅咒");
			h.check(Dungeon.LimitedDrops.GRUDGE_WEP.count == 1, "击杀后只增加一次计数");
			h.require(heap != null && heap.peek() instanceof Weapon, "可查看地上武器");
			h.check(heap.peek().info().contains(Messages.get(Weapon.class, "cursed")), "拾取前说明显示诅咒");
			GameScene.show(new WndInfoItem(heap));
		});
		h.frames(5);
		h.screenshot("cursed-drop");
		h.closeWindows();
		h.world("多次产出均检查实际返回对象", () -> {
			Random.pushGenerator(791);
			try {
				Grudge ghost = new Grudge();
				int count = Dungeon.LimitedDrops.GRUDGE_WEP.count;
				int cursed = 0;
				int marked = 0;
				for (int i = 0; i < 24; i++) {
					Item item = ghost.createLoot();
					h.require(item instanceof Weapon, "武器奖励");
					if (item.cursed) cursed++;
					if (item.cursedKnown) marked++;
				}
				h.check(cursed == 24, "实际返回的武器带诅咒 " + cursed + "/24");
				h.check(marked == 24, "诅咒已标明 " + marked + "/24");
				h.check(Dungeon.LimitedDrops.GRUDGE_WEP.count == count + 24, "每件仅计一次");
			} finally {
				Random.popGenerator();
			}
		});
	}
}
