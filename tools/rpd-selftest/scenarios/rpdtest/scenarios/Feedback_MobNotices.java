package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.GnollZealot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.StoneSpirit;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Signal;
import rpdtest.H;
import rpdtest.Scenario;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Feedback_MobNotices implements Scenario {

	public String describe() { return "狂信徒首次锁定可见英雄才喊，土石灵各提示一次，读档后不重复，新个体仍能提示"; }

	private void spawnSpirit(H h, int offset) {
		StoneSpirit spirit = new StoneSpirit();
		spirit.state = spirit.PASSIVE;
		h.spawn(spirit, Arena.c(10, 10 + offset));
	}

	private int cries(List<String> logs) {
		int count = 0;
		for (int n = 1; n <= 5; n++) {
			String line = Messages.get(GnollZealot.class, "rage_" + n);
			count += Collections.frequency(logs, GLog.NEGATIVE + "\n" + line);
		}
		return count;
	}

	public void run(H h) {
		Arena.start(h);
		GnollZealot mob = new GnollZealot();
		mob.state = mob.PASSIVE;
		h.spawn(mob, Arena.c(14, 10));
		Rat decoy = new Rat();
		decoy.alignment = Char.Alignment.ALLY;
		decoy.state = decoy.PASSIVE;
		h.spawn(decoy, Arena.c(18, 10));
		spawnSpirit(h, 3);
		List<String> logs = Collections.synchronizedList(new ArrayList<>());
		Signal.Listener<String> monitor = line -> {
			logs.add(line);
			return false;
		};
		GLog.update.add(monitor);
		try {
			h.rest(2);
			h.world("光在视野里不算锁定", () -> {
				h.check(cries(logs) == 0, "被动时不喊");
				mob.state = mob.HUNTING;
				mob.aggro(decoy);
			});
			h.rest(1);
			h.world("追击另一名目标", () -> {
				h.require(mob.isTargeting(decoy), "仍在追诱饵");
				h.check(cries(logs) == 0, "追击别人时不喊");
				Buff.affect(Dungeon.hero, Invisibility.class, 8f);
				mob.aggro(Dungeon.hero);
			});
			h.rest(1);
			h.world("仇恨指向隐身英雄", () -> {
				h.check(cries(logs) == 0, "看不见英雄时不喊");
				Buff.detach(Dungeon.hero, Invisibility.class);
				mob.aggro(Dungeon.hero);
			});
			h.rest(1);
			h.world("首次看清并追击英雄", () -> {
				h.require(mob.isTargeting(Dungeon.hero) && mob.state == mob.HUNTING, "已锁定英雄");
				h.check(cries(logs) == 1, "本次行动已喊一次");
			});
			String boost = GLog.NEGATIVE + "\n" + Messages.get(StoneSpirit.class, "boost");
			h.check(Collections.frequency(logs, boost) == 1, "土石灵首次提示一次");
			logs.clear();
			h.saveAndReload();
			// 重建 GameLog 时会替换日志监听器。
			GLog.update.add(monitor);
			h.rest(3);
			h.check(cries(logs) == 0, "狂信徒读档不重复提示");
			h.check(!logs.contains(boost), "土石灵读档不重复提示");
			logs.clear();
			spawnSpirit(h, -3);
			GnollZealot other = h.spawn(new GnollZealot(), Arena.c(7, 11));
			h.world("新个体锁定英雄", () -> other.aggro(Dungeon.hero));
			h.rest(3);
			h.check(cries(logs) == 1, "新狂信徒不受之前个体影响");
			h.check(Collections.frequency(logs, boost) == 1, "新土石灵不受之前个体影响");
		} finally {
			GLog.update.remove(monitor);
		}
	}
}
