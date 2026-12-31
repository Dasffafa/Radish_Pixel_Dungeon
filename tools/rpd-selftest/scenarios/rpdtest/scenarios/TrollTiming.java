package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Levitation;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual.Cast;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual.Skill;
import com.watabou.utils.Bundle;
import java.util.Arrays;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class TrollTiming implements Scenario {

	public String describe() { return "巨魔神各招冷却、残骸施法与旧预警"; }

	private static int[] timers() { return Reflect.get(TrollArena.clock(), "cooldown"); }

	private static Cast read(int slot) {
		for (Cast cast : TrollArena.pending()) if (cast.slot == slot) return cast;
		return null;
	}

	private static boolean hand(Cast c) {
		return c != null && ((c.skill == Skill.PUNCH && c.turns == 2) || (c.skill == Skill.SLAM && c.turns == 3));
	}

	// 这里量的是施法时刻。先避开已经亮起的范围，以免被飞拳麻痹时一次等待推进两回合。
	private static void dodge(H h) {
		int safe = h.get(() -> {
			TrollGodLevel a = TrollArena.arena();
			java.util.HashSet<Integer> warning = new java.util.HashSet<>();
			for (Cast cast : TrollArena.pending()) warning.addAll(TrollRitual.area(a,cast));
			for (int p = a.length()-1; p > 0; p--) {
				if (a.passable[p] && !a.pit[p] && !warning.contains(p) && Actor.findChar(p) == null) return p;
			}
			return -1;
		});
		h.require(safe > 0, "有避开预警的空地");
		h.placeHero(safe);
	}

	@Override
	public void run(H h) {
		TrollArena.start(h);
		h.examine(TrollArena.arena().anchor(0));
		h.frames(10);
		h.screenshot("body");
		h.closeWindows();
		h.world("开战和旧版存档", () -> {
			Statistics.spawnersAlive = 0;
			// 固定观察完整二十回合，排除妖风反复摔落导致的提前死亡。
			Buff.affect(Dungeon.hero, Levitation.class, 22f);
			h.require(timers().length == 5, "双手各用一个时钟，身躯三招分别计时");
			h.check(timers()[0] == 5 && timers()[3] == 8, "污卵第五回合，唤风第八回合");
			h.check(timers()[1] == 10 && timers()[2] == 15 && timers()[4] == 20, "双手和激光的起手与各自冷却相同");
			TrollRitual legacy = new TrollRitual();
			Bundle b = new Bundle();
			b.put("cooldown", new int[]{3, 6, 9});
			b.put("last", new int[]{2, 1, 0});
			b.put("pending", new java.util.ArrayList<Cast>());
			legacy.restoreFromBundle(b);
			int[] old = Reflect.get(legacy, "cooldown");
			h.check(old.length == 5 && old[1] == 6 && old[2] == 9
					&& Math.min(old[0],Math.min(old[3],old[4])) == 3, "旧档保留双手和身躯距下次出招的时间");
			TrollArena.clock().time = Actor.now();
		});
		h.rest(4);
		h.check(h.get(() -> TrollArena.pending().isEmpty()), "前四回合不出招");
		h.rest(1);
		h.check(h.get(() -> read(0) != null && read(0).skill == Skill.EGGS && timers()[0] == 24),
				"污卵第五回合起手，循环二十四回合");
		h.rest(3);
		h.check(h.get(() -> read(0) != null && read(0).skill == Skill.WIND && timers()[3] == 18),
				"唤风第八回合起手，循环十八回合");
		dodge(h);
		h.rest(2);
		h.require(h.get(() -> hand(read(1)) && timers()[1] == 10), "左手第十回合起手，循环十回合");
		int[] before = h.get(() -> timers().clone());
		Skill left = h.get(() -> read(1).skill);
		h.saveAndReload();
		h.check(h.get(() -> Arrays.equals(before, timers()) && read(1).skill == left), "读档不改时钟和已预告的招式");
		dodge(h);
		h.rest(5);
		h.check(h.get(() -> hand(read(2)) && timers()[2] == 15), "右手第十五回合起手，循环十五回合 " + h.get(() -> Arrays.toString(timers())));
		dodge(h);
		h.rest(5);
		h.check(h.get(() -> read(0) != null && read(0).skill == Skill.BEAM && timers()[4] == 20 && hand(read(1))),
				"第二十回合激光和左手同时蓄力，激光循环二十回合");

		h.gotoLevel(30, TrollGodLevel.class);
		h.world("先断右手", () -> {
			TrollGodLevel a = TrollArena.arena();
			a.seal();
			TrollArena.hold();
			timers()[1] = 10;
			TrollBrood.hit(a.part(2), 2000);
			h.check(timers()[1] == 8, "身躯尚在，左手加快两成");
			timers()[2] = 1;
			TrollArena.clock().time = Actor.now();
		});
		h.rest(1);
		h.check(h.get(() -> hand(read(2)) && !TrollArena.arena().intact(2) && timers()[2] == 25), "右手残骸出招后，十五回合延缓到二十五回合");
		h.world("再击破身躯", () -> {
			TrollGodLevel a = TrollArena.arena();
			timers()[1] = 8;
			TrollBrood.hit(a.part(0), 2000);
			h.check(timers()[1] == 10, "仅余左手，取消它的加速");
			h.check(hand(read(2)), "击破另一部位不抹去右手的预警");
			timers()[1] = 1;
		});
		h.rest(1);
		h.check(h.get(() -> hand(read(1)) && timers()[1] == 10), "最后一只手按初始周期继续施法");
	}
}
