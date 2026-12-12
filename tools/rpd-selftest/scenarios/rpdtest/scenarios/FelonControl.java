package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LegendaryFelon;

import rpdtest.H;
import rpdtest.Scenario;

public class FelonControl implements Scenario {
	@Override
	public String describe() {
		return "传奇重犯怒吼、半血前移与缠绕中断大跳";
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.WARRIOR, "RPDTEST");
		int target = h.heroPos();
		LegendaryFelon boss = h.spawn(new LegendaryFelon(), target + 5);
		h.world("半血重犯发现玩家", () -> {
			boss.state = boss.HUNTING;
			boss.HP = boss.HT / 2;
		});
		h.rest(1);
		h.checkFatal(h.get(() -> Dungeon.hero.buff(Terror.class) != null
				&& Dungeon.hero.buff(Terror.class).object == boss.id()), "战吼施加来自重犯的恐惧");
		h.screenshot("roar");
		h.rest(1);
		int from = h.get(() -> boss.pos);
		h.check(h.get(() -> Dungeon.level.distance(from, target) == 4
				&& (int) rpdtest.Reflect.get(boss, "markedCell") == target), "半血时先走一步，再标记落点");
		h.affect(boss, Roots.class, 5f);
		int hp = h.get(() -> Dungeon.hero.HP);
		h.rest(2);
		h.frames(40);
		h.check(h.get(() -> boss.rooted && boss.pos == from && hp == Dungeon.hero.HP
				&& (int) rpdtest.Reflect.get(boss, "quakeRing") == 0
				&& (int) rpdtest.Reflect.get(boss, "markedCell") == -1), "缠绕打断起跳，不落地、不产生地裂波");
	}
}
