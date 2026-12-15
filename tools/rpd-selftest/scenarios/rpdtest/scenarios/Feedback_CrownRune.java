package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deviloon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.RatKing;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.PathFinder;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class Feedback_CrownRune implements Scenario {
	public String describe() { return "火印射空避开英雄，恶魔之力无护甲也能售冠"; }

	public void run(H h) {
		Arena.start(h);
		Deviloon devil = h.spawn(new Deviloon(), Arena.c(15, 10));
		h.world("火印落在英雄旁一格，只留下英雄与三个可用格", () -> {
			int impact = Arena.c(11, 10);
			devil.blastCharged = true;
			Reflect.set(devil, "blastRune", new Ballistica(devil.pos, impact, Ballistica.PROJECTILE));
			int count = 0;
			for (int offset : PathFinder.NEIGHBOURS8) {
				int c = impact + offset;
				if (c != Dungeon.hero.pos && ++count > 3) Dungeon.level.solid[c] = true;
			}
			devil.callOfRune();
			h.check(Dungeon.level.heaps.get(Dungeon.hero.pos) == null, "脚下没有火印");
			int runes = 0;
			for (int offset : PathFinder.NEIGHBOURS8) {
				int c = impact + offset;
				Dungeon.level.solid[c] = false;
				Heap heap = Dungeon.level.heaps.get(c);
				if (heap != null && heap.peek() instanceof Deviloon.BlastRune) runes++;
			}
			h.check(runes == 3, "其余三格各一枚火印");
		});
		RatKing king = h.spawn(new RatKing(), Arena.c(9, 10));
		KingsCrown crown = h.give(new KingsCrown());
		h.world("无护甲时向鼠王出示皇冠", () -> {
			Dungeon.hero.powerOfImp = true;
			Dungeon.hero.belongings.armor = null;
			king.state = king.PASSIVE;
			king.interact(Dungeon.hero);
		});
		h.frames(3);
		h.require(h.findWindow(WndOptions.class) != null, "显示出售选项");
		h.chooseOption(1);
		h.check(h.get(() -> Dungeon.hero.belongings.getItem(KingsCrown.class) == crown), "拒绝保留皇冠");
		h.world("再次选择出售", () -> king.interact(Dungeon.hero));
		h.frames(3);
		h.chooseOption(0);
		h.check(h.get(() -> Dungeon.hero.belongings.getItem(KingsCrown.class) == null), "收走皇冠");
		h.check(h.get(() -> {
			Heap heap = Dungeon.level.heaps.get(Dungeon.hero.pos);
			return heap != null && heap.peek() instanceof Gold && heap.peek().quantity() == 10000;
		}), "脚下掉落一万金币");
	}
}
