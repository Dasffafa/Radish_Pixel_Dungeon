package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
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
	public String describe() { return "鼠甲眩晕提示与免疫"; }

	private static void trigger(RatArmor armor, RatArmor.Plague plague) {
		Reflect.set(armor, "debuffCount", 29);
		Random.pushGenerator(6);
		try {
			plague.act();
		} finally {
			Random.popGenerator();
		}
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
				h.check(logs.stream().filter(s -> s.contains("鼠甲") && s.contains("眩晕")).count() == 1, "日志提示一次");
				Buff.detach(Dungeon.hero, Vertigo.class);
				new Buff() {{ immunities.add(Vertigo.class); }}.attachTo(Dungeon.hero);
				logs.clear();
				trigger(armor, plague);
				h.check(Dungeon.hero.buff(Vertigo.class) == null && logs.stream().noneMatch(s -> s.contains("鼠甲")), "免疫不提示");
			} finally {
				GLog.update.remove(monitor);
			}
		});
	}
}
