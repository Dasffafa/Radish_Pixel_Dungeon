package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.DM175;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class DM175Shield implements Scenario {
	public String describe() { return "DM-175 发现目标后在追猎中开盾，破盾和读档不刷新"; }

	private static void hunt(DM175 dm) {
		dm.state = dm.HUNTING;
		Reflect.set(dm, "target", Dungeon.hero.pos);
		Reflect.set(dm, "enemy", Dungeon.hero);
	}

	public void run(H h) {
		Arena.start(h);
		DM175 dm = h.spawn(new DM175(), Arena.c(16, 10));
		int id = h.get(dm::id);
		h.world("玩家单向看见待机的机械", () -> {
			dm.state = dm.PASSIVE;
			h.require(Dungeon.level.heroFOV[dm.pos], "在英雄视野内");
		});
		h.rest(2);
		h.check(h.get(() -> dm.shielding() == 0), "玩家先看见它不会触发护盾");
		h.world("追猎但被致盲", () -> {
			hunt(dm);
			Buff.affect(dm, Blindness.class, 8f);
		});
		h.rest(1);
		h.check(h.get(() -> dm.shielding() == 0), "看不见远处目标时不起盾");
		h.world("目标隐身", () -> {
			Buff.detach(dm, Blindness.class);
			Dungeon.hero.invisible++;
			hunt(dm);
		});
		h.rest(1);
		h.check(h.get(() -> dm.shielding() == 0), "看不见隐身目标时不起盾");
		h.world("追猎目标现身", () -> {
			Dungeon.hero.invisible--;
			hunt(dm);
		});
		h.rest(1);
		h.check(h.get(() -> dm.shielding() >= 59 && dm.shielding() <= 60), "追猎中看见目标获得一次 60 点护盾");
		h.world("破盾", () -> Buff.detach(dm, Barrier.class));
		h.saveAndReload();
		DM175 loaded = h.get(() -> (DM175) Actor.findById(id));
		h.world("重新追猎", () -> hunt(loaded));
		h.rest(2);
		h.check(h.get(() -> loaded.shielding() == 0), "破盾后读档重新追猎也不会刷新");
	}
}
