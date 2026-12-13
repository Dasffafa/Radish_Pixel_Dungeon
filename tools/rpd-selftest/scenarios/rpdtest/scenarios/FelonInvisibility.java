package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidBear;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LegendaryFelon;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class FelonInvisibility implements Scenario {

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
		DruidBear bear = new DruidBear();
		bear.HT = bear.HP = 100;
		bear.state = bear.PASSIVE;
		h.spawn(bear, Arena.c(12, 11));
		h.world("重犯发现可见的熊", () -> boss.aggro(bear));
		h.rest(1);
		h.check(h.get(() -> Dungeon.hero.invisible > 0 && mark(boss) == bear.pos), "能转而标记可见的召唤物");
		h.world("恢复可见", Invisibility::dispel);
		h.rest(1);
		h.check(h.get(() -> Dungeon.hero.HP == 300 && bear.HP < 100 && (int) Reflect.get(boss, "quakeRing") == 1),
				"英雄现身也不会把已锁定的落点从熊身上移走");
	}

	private int mark(LegendaryFelon boss) {
		return Reflect.get(boss, "markedCell");
	}
}
