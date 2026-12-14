package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.GnollZealot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.StoneSpirit;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Signal;
import rpdtest.H;
import rpdtest.Scenario;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Feedback_MobNotices implements Scenario {

	public String describe() { return "狂信徒与土石灵各提示一次，读档后不重复，新个体仍能提示"; }

	private void spawnPair(H h, int offset) {
		GnollZealot zealot = new GnollZealot();
		zealot.state = zealot.PASSIVE;
		h.spawn(zealot, Arena.c(10 + offset, 11));
		StoneSpirit spirit = new StoneSpirit();
		spirit.state = spirit.PASSIVE;
		h.spawn(spirit, Arena.c(10, 10 + offset));
	}

	public void run(H h) {
		Arena.start(h);
		List<String> logs = Collections.synchronizedList(new ArrayList<>());
		Signal.Listener<String> monitor = line -> {
			logs.add(line);
			return false;
		};
		GLog.update.add(monitor);
		try {
			spawnPair(h, 3);
			h.rest(3);
			String rage = GLog.NEGATIVE + "\n" + Messages.get(GnollZealot.class, "rage", Messages.get(GnollZealot.class, "name"));
			String boost = GLog.NEGATIVE + "\n" + Messages.get(StoneSpirit.class, "boost");
			h.check(Collections.frequency(logs, rage) == 1, "狂信徒首次提示一次");
			h.check(Collections.frequency(logs, boost) == 1, "土石灵首次提示一次");
			logs.clear();
			h.saveAndReload();
			// 重建 GameLog 时会替换日志监听器。
			GLog.update.add(monitor);
			h.rest(3);
			h.check(!logs.contains(rage), "狂信徒读档不重复提示");
			h.check(!logs.contains(boost), "土石灵读档不重复提示");
			logs.clear();
			spawnPair(h, -3);
			h.rest(3);
			h.check(Collections.frequency(logs, rage) == 1, "新狂信徒不受之前个体影响");
			h.check(Collections.frequency(logs, boost) == 1, "新土石灵不受之前个体影响");
		} finally {
			GLog.update.remove(monitor);
		}
	}
}
