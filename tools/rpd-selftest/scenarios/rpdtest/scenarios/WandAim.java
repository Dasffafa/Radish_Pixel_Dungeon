package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfTransfusion;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Signal;
import java.util.ArrayList;
import java.util.List;

import rpdtest.H;
import rpdtest.Scenario;

public class WandAim implements Scenario {
	public String describe() { return "贴墙施法和主动点自己提示不同，只有主动自瞄才能触发储能护盾"; }

	private final List<String> log = new ArrayList<>();

	private void rejected(H h, Wand wand, int cell, String reason) {
		float time = h.now();
		int charges = wand.curCharges;
		h.use(wand, Wand.AC_ZAP);
		log.clear();
		h.input("选格", () -> GameScene.handleCell(cell));
		String message = Messages.get(Wand.class, reason);
		h.check(log.stream().anyMatch(s -> s.contains(message)), "显示" + message + "，实际 " + log);
		h.check(h.now() == time && wand.curCharges == charges && h.get(() -> Dungeon.hero.ready
				&& Dungeon.hero.buff(Barrier.class) == null), "未施法时不耗时、不消耗充能、不加盾");
	}

	@Override
	public void run(H h) {
		Arena.start(h, HeroClasses.MAGE);
		Wand wand = h.give(new WandOfTransfusion());
		Signal.Listener<String> listener = text -> { log.add(text); return false; };
		h.world("墙角", () -> {
			Level.set(Arena.c(9,11), Terrain.WALL);
			GameScene.updateMap(Arena.c(9,11));
			Dungeon.observe();
			GLog.update.add(listener);
		});
		try {
			rejected(h, wand, h.heroPos(), "self_target");
			rejected(h, wand, Arena.c(8,11), "blocked");
			h.world("点出天赋", () -> Dungeon.hero.talents.get(1).put(Talent.SHIELD_BATTERY, 2));
			rejected(h, wand, Arena.c(8,11), "blocked");
			h.frames(5);
			h.screenshot("blocked");
			float start = h.now();
			h.zap(wand, h.heroPos());
			h.check(h.now() == start + 1 && h.get(() -> Dungeon.hero.buff(Barrier.class) != null)
					&& wand.curCharges == 0, "点自己时仍能耗尽充能转化为护盾");
		} finally {
			GLog.update.remove(listener);
		}
	}
}
