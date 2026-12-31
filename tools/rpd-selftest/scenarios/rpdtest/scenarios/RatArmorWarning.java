package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ConfusionGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.RatArmor;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;
import com.watabou.utils.Signal;
import java.util.ArrayList;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class RatArmorWarning implements Scenario {
	public String describe() { return "鼠甲、气体与眩晕提示"; }

	private static void trigger(RatArmor armor, RatArmor.Plague plague) {
		Reflect.set(armor, "debuffCount", 29);
		Random.pushGenerator(6);
		try {
			plague.act();
		} finally {
			Random.popGenerator();
		}
	}

	private static long warnings(ArrayList<String> logs) {
		return logs.stream().filter(s -> s.contains("眩晕")).count();
	}

	public void run(H h) {
		Arena.start(h);
		h.world("固定鼠甲眩晕分支", () -> {
			RatArmor armor = new RatArmor();
			RatArmor.Plague plague = armor.new Plague();
			plague.attachTo(Dungeon.hero);
			ArrayList<String> logs = new ArrayList<>();
			Signal.Listener<String> monitor = s -> { logs.add(s); return false; };
			GLog.update.add(monitor);
			try {
				trigger(armor, plague);
				h.require(Dungeon.hero.buff(Vertigo.class) != null, "确实触发眩晕");
				h.check(warnings(logs) == 1 && logs.contains(GLog.WARNING + "你眩晕了！"), "鼠甲只用通用提示");
				Buff.detach(Dungeon.hero, Vertigo.class);
				logs.clear();
				ConfusionGas gas = Blob.seed(Dungeon.hero.pos, 120, ConfusionGas.class);
				gas.act();
				h.require(Dungeon.hero.buff(Vertigo.class) != null, "气体确实触发眩晕");
				gas.act();
				Buff.prolong(Dungeon.hero, Vertigo.class, 5);
				h.check(warnings(logs) == 1, "持续处在气体里和其他来源续时均不重复");
				gas.fullyClear();
				Buff.detach(Dungeon.hero, Vertigo.class);
				Buff.affect(Dungeon.hero, Vertigo.class, 2);
				h.check(warnings(logs) == 2, "消退后再次生效另报一次");
				Buff.detach(Dungeon.hero, Vertigo.class);
				logs.clear();
				Buff.affect(new Rat(), Vertigo.class, 2);
				Buff.beginRestore();
				try {
					new Vertigo().attachTo(Dungeon.hero);
				} finally {
					Buff.endRestore();
				}
				h.check(warnings(logs) == 0, "怪物眩晕和恢复存档不提示");
				Buff.detach(Dungeon.hero, Vertigo.class);
				new Buff() {{ immunities.add(Vertigo.class); }}.attachTo(Dungeon.hero);
				logs.clear();
				trigger(armor, plague);
				h.check(Dungeon.hero.buff(Vertigo.class) == null && warnings(logs) == 0, "免疫不提示");
			} finally {
				GLog.update.remove(monitor);
			}
		});
		h.frames(8);
		h.screenshot("warnings");
	}
}
