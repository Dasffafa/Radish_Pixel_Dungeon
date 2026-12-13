package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidBear;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LegendaryFelon;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class FelonInvisibility implements Scenario {

	// 熊的护甲能完全挡下较低的落地伤害，需在减伤前记录命中。
	public static class MarkedBear extends DruidBear {
		int hits;
		DamageInfo impact;

		@Override
		public void damage(DamageInfo info) {
			hits++;
			impact = info;
			super.damage(info);
		}
	}

	@Override
	public String describe() {
		return "重犯怒吼后不能新锁定隐身玩家，能继续锁定可见目标";
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		int aimed = h.heroPos();
		LegendaryFelon boss = h.spawn(new LegendaryFelon(), aimed + 5);
		h.world("重犯发现英雄", () -> boss.state = boss.HUNTING);
		h.rest(1);
		h.require(h.get(() -> Dungeon.hero.buff(Terror.class) != null && mark(boss) == -1), "战吼已生效且尚未瞄准");
		h.drink(h.give(new PotionOfInvisibility()));
		h.check(h.get(() -> Dungeon.hero.invisible > 0 && mark(boss) == -1), "喝下隐形药剂后没有被新锁定");
		h.rest(1);
		h.check(h.get(() -> Dungeon.hero.invisible > 0 && mark(boss) == -1), "仍在隐身期间不跟踪玩家");
		MarkedBear bear = new MarkedBear();
		bear.HT = bear.HP = 100;
		bear.state = bear.PASSIVE;
		h.spawn(bear, Arena.c(12, 11));
		h.world("重犯发现可见的熊", () -> boss.aggro(bear));
		h.rest(1);
		h.check(h.get(() -> Dungeon.hero.invisible > 0 && mark(boss) == bear.pos), "能转而标记可见的召唤物");
		h.world("恢复可见", Invisibility::dispel);
		h.rest(1);
		h.check(h.get(() -> bear.hits == 1 && bear.impact.getSource() == boss
				&& bear.impact.getType() == DamageType.PHYSICAL && bear.impact.getBaseDamage() > 0),
				"英雄现身后，重犯仍对原格的熊结算一次落地伤害");
		h.check(h.get(() -> Dungeon.hero.HP == 300 && Dungeon.level.distance(boss.pos, bear.pos) == 1
				&& mark(boss) == boss.pos && (int) Reflect.get(boss, "quakeRing") == 1),
				"英雄未被砸中，重犯落在熊旁边并从实际落点预警第一圈");
	}

	private int mark(LegendaryFelon boss) {
		return Reflect.get(boss, "markedCell");
	}
}
