package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfGnollKing;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfGnollKing.MirrorGnoll;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TrapHack;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Scenario;

public class GnollWandTrap implements Scenario {
	public String describe() { return "豺狼法杖可指定陷阱，落地只触发一次，保留友方陷阱和地形限制"; }

	public static class Counter extends AlarmTrap {
		int hits;
		boolean occupied;

		@Override
		public void activate() {
			hits++;
			occupied = Actor.findChar(pos) instanceof MirrorGnoll;
		}
	}

	private Counter place(H h, int cell, boolean visible, boolean reusable) {
		Counter trap = new Counter();
		h.world("放置陷阱", () -> {
			trap.disarmedByActivation = !reusable;
			Dungeon.level.setTrap(visible ? trap.reveal() : trap.hide(), cell);
			Level.set(cell, visible ? Terrain.TRAP : Terrain.SECRET_TRAP);
			GameScene.updateMap(cell);
		});
		return trap;
	}

	private int count() {
		int n = 0;
		for (Char ch : Actor.chars()) if (ch instanceof MirrorGnoll) n++;
		return n;
	}

	public void run(H h) {
		Arena.start(h);
		WandOfGnollKing wand = h.give(new WandOfGnollKing());
		h.world("准备多次召唤", () -> {
			wand.level(12);
			wand.curCharges = wand.maxCharges;
		});
		int visible = Arena.c(12, 10), hidden = Arena.c(8, 10);
		int hacked = Arena.c(10, 8), once = Arena.c(10, 12);
		// 先布置地形，避免把已经走到测试格的幻影困进墙或悬崖，误测成攻击友军。
		int pit = Arena.c(12, 12), wall = Arena.c(8, 8);
		h.world("布置悬崖与实墙", () -> {
			Level.set(pit, Terrain.CHASM);
			Level.set(wall, Terrain.WALL);
			GameScene.updateMap(pit);
			GameScene.updateMap(wall);
		});
		Counter repeat = place(h, visible, true, true);
		int charges = wand.curCharges;
		h.zap(wand, visible);
		h.check(h.get(() -> repeat.hits == 1 && repeat.occupied && repeat.active), "可重复陷阱只在幻影落地时触发一次");
		h.check(h.get(() -> wand.curCharges == charges - 1), "一次召唤只耗一点充能");
		Counter secret = place(h, hidden, false, false);
		h.zap(wand, hidden);
		h.check(h.get(() -> secret.hits == 1 && secret.occupied && !secret.active), "暗陷阱仍会触发");
		Counter friend = place(h, hacked, true, false);
		h.world("将陷阱改为友方", () -> TrapHack.hack(friend));
		h.zap(wand, hacked);
		h.check(h.get(() -> friend.hits == 0 && TrapHack.isHacked(friend) && Actor.findChar(hacked) instanceof MirrorGnoll),
				"已入侵陷阱允许友军落地，不会触发");
		Counter single = place(h, once, true, false);
		h.zap(wand, once);
		h.check(h.get(() -> single.hits == 1 && single.occupied && !single.active), "显形的一次性陷阱正常触发");
		int before = h.get(this::count);
		h.require(h.get(() -> Actor.findChar(pit) == null && Actor.findChar(wall) == null), "测试落点无人占用");
		h.zap(wand, pit);
		h.check(h.get(() -> count() == before && Actor.findChar(pit) == null), "不能在悬崖上召唤");
		h.zap(wand, wall);
		h.check(h.get(() -> count() == before && Actor.findChar(wall) == null),
				"不能在墙上召唤");
	}
}
