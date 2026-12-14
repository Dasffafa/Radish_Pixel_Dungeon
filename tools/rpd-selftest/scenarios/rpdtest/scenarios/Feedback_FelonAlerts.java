package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LegendaryFelon;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Signal;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.ArrayList;

public class Feedback_FelonAlerts implements Scenario {

	public String describe() { return "传奇重犯大跳期间受击不重复警觉，进入半血阶段只提示一次"; }

	public void run(H h) {
		Arena.start(h);
		LegendaryFelon boss = h.spawn(new LegendaryFelon(), Arena.c(15, 10));
		h.world("先验证初次受击警觉", () -> {
			boss.state = boss.SLEEPING;
			boss.damage(DamageInfo.trueDamage(1, Dungeon.hero));
			h.check((boolean) Reflect.get(boss, "alerted"), "睡眠受击仍会警觉");
			boss.state = boss.HUNTING;
			Reflect.set(boss, "alerted", false);
			Reflect.set(boss, "roarCd", 30);
		});
		h.rest(1);
		h.require(h.get(() -> boss.state == Reflect.get(boss, "CHARGING")), "进入大跳蓄力");
		h.world("蓄力中受击并进入半血", () -> {
			ArrayList<String> logs = new ArrayList<>();
			Signal.Listener<String> monitor = line -> {
				if (line.equals(GLog.WARNING + Messages.get(boss, "half_health"))) logs.add(line);
				return false;
			};
			GLog.update.add(monitor);
			try {
				boss.HP = boss.HT / 2 + 2;
				boss.damage(DamageInfo.trueDamage(1, Dungeon.hero));
				h.check(logs.isEmpty(), "半血前不提示");
				boss.damage(DamageInfo.trueDamage(1, Dungeon.hero));
				h.check(logs.size() == 1, "恰好半血时提示");
				boss.damage(DamageInfo.trueDamage(1, Dungeon.hero));
				h.check(logs.size() == 1, "后续受击不重复提示");
				h.check(!(boolean) Reflect.get(boss, "alerted"), "蓄力受击不重复警觉");
			} finally {
				GLog.update.remove(monitor);
			}
		});
		h.rest(1);
		h.require(h.get(() -> (int) Reflect.get(boss, "quakeRing") == 1), "落地开始地裂波");
		h.world("地裂波中受击", () -> {
			boss.damage(DamageInfo.trueDamage(1, Dungeon.hero));
			h.check(!(boolean) Reflect.get(boss, "alerted"), "地裂波期间不积压警觉提示");
		});
	}
}
