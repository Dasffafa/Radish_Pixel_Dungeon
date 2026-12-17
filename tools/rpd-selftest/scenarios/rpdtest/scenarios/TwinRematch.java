package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollShamanKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import rpdtest.H;
import rpdtest.Scenario;

public class TwinRematch implements Scenario {
	public String describe() { return "同档两次双王战、守卫退场和奖励"; }

	private int count(Class<? extends Item> type) {
		int total = 0;
		for (Heap heap : Dungeon.level.heaps.valueList()) {
			for (Item item : heap.items) if (type.isInstance(item)) total += item.quantity();
		}
		return total;
	}

	public void run(H h) {
		Arena.start(h);
		GnollGuard normal = h.spawn(new GnollGuard(), Arena.c(6, 8));
		h.world("普通守卫留在场内", () -> normal.state = normal.PASSIVE);
		for (int n = 0; n < 2; n++) {
			Mob king = h.spawn(new GnollKing(), Arena.c(8, 9));
			Mob priest = h.spawn(new GnollShamanKing(), Arena.c(12, 9));
			Mob first = n == 0 ? king : priest;
			Mob last = n == 0 ? priest : king;
			GnollKing.GnollGuardShadow shadow = h.spawn(new GnollKing.GnollGuardShadow(), Arena.c(10, 8));
			int score = h.get(() -> Statistics.bossScores[2]);
			h.world("双王暂缓行动", () -> {
				first.time += 10;
				last.time += 10;
				shadow.state = shadow.PASSIVE;
			});
			h.rest(1);
			h.world("逐个击败", () -> {
				h.check(shadow.isAlive() && shadow.HP == shadow.HT, "守卫没有因历史击杀自毁");
				int gold = count(Gold.class);
				int scrolls = count(ScrollOfUpgrade.class);
				first.die(Dungeon.hero);
				h.check(shadow.isAlive() && shadow.buff(Dread.class) == null && Statistics.gnoll_boss == 1
						&& Statistics.bossScores[2] == score && gold == count(Gold.class) && scrolls == count(ScrollOfUpgrade.class), "第一名倒下不结束战斗");
				last.die(Dungeon.hero);
				h.check(shadow.HP == shadow.HT && shadow.state == shadow.FLEEING
						&& shadow.buff(Dread.class).object == Dungeon.hero.id()
						&& normal.isAlive() && normal.buff(Dread.class) == null, "只有召唤守卫魂飞魄散，不造成伤害");
				h.check(count(Gold.class) == gold + 1500 && count(ScrollOfUpgrade.class) == scrolls + 1, "金币和升级卷各发一次");
				h.check(Statistics.bossScores[2] == score + 3000 && Statistics.gnoll_boss == 2,
						"双王只结算一次奖励");
			});
			h.frames(8);
			if (n == 1) h.screenshot("twin-dread");
			h.rest(2);
			h.world("逃离视野", () -> {
				h.check(Dungeon.level.distance(shadow.pos, Dungeon.hero.pos) > 2, "守卫远离英雄");
				shadow.pos = Arena.c(1, 1);
				Dungeon.level.heroFOV[shadow.pos] = false;
				shadow.buff(Dread.class).act();
				h.check(!Dungeon.level.mobs.contains(shadow), "远离且离开视野时消失");
			});
		}
		Mob solo = h.spawn(new GnollShamanKing(), Arena.c(12, 9));
		Mob leftover = h.spawn(new GnollKing.GnollGuardShadow(), Arena.c(8, 9));
		h.world("通关后单独生成祭司", () -> {
			int score = Statistics.bossScores[2];
			solo.die(Dungeon.hero);
			h.check(leftover.buff(Dread.class) != null && normal.isAlive() && score == Statistics.bossScores[2],
					"单独测试也吓退召唤守卫，不重复发放双王奖励");
		});
	}
}
