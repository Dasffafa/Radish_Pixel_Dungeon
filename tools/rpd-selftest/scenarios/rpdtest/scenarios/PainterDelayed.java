package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DamageOverTime;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.MagicPaper;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Tomahawk;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.PoisonDart;
import rpdtest.H;
import rpdtest.Scenario;

public class PainterDelayed implements Scenario {
	public String describe() { return "跨读档的烈焰、毒镖、飞斧与环境持续伤害归属"; }

	private static int papers(int cell) {
		Heap heap = Dungeon.level.heaps.get(cell);
		if (heap != null) {
			for (Item item : heap.items) if (item instanceof MagicPaper) return item.quantity();
		}
		return 0;
	}

	private static void tick(H h, int row, Class<? extends DamageOverTime> type, int expected) {
		int cell = Arena.c(13, row);
		Rat enemy = (Rat)Actor.findChar(cell);
		h.require(enemy != null, "目标仍在场");
		DamageOverTime status = enemy.buff(type);
		h.require(status != null, "状态已读取");
		h.check(status.getCauseChain().contains(Dungeon.hero) == (expected > 0), type.getSimpleName() + " 的来源正确");
		enemy.HP = 1;
		status.act();
		h.check(!enemy.isAlive() && papers(cell) == expected, type.getSimpleName() + " 击杀后掉落 " + expected + " 张");
	}

	public void run(H h) {
		PainterDrawing.start(h);
		Rat fire = Arena.dummy(h, Arena.c(13, 6));
		Rat poisoned = Arena.dummy(h, Arena.c(13, 7));
		Rat cut = Arena.dummy(h, Arena.c(13, 8));
		Rat neutral = Arena.dummy(h, Arena.c(13, 9));
		Rat other = Arena.dummy(h, Arena.c(13, 10));
		Rat stronger = Arena.dummy(h, Arena.c(13, 11));
		h.world("分别由画师和其他来源施加状态", () -> {
			Hero hero = Dungeon.hero;
			Buff.affect(fire, Burning.class).reignite(fire, 8f, java.util.Collections.singletonList(hero));
			new PoisonDart().proc(hero, poisoned, 3);
			new Tomahawk().proc(hero, cut, 10);
			Buff.affect(neutral, Burning.class).reignite(neutral, 7f);
			Buff.affect(other, Poison.class).set(7f, neutral);
			Buff.affect(stronger, Bleeding.class).inflict(4f, null, hero);
			Buff.affect(stronger, Bleeding.class).inflict(10f, null, neutral);
		});
		h.saveAndReload();
		h.world("结算持续伤害最后一跳", () -> {
			tick(h, 6, Burning.class, 1);
			tick(h, 7, Poison.class, 1);
			tick(h, 8, Bleeding.class, 1);
			tick(h, 10, Poison.class, 0);
			tick(h, 11, Bleeding.class, 0);
			tick(h, 9, Burning.class, 0);
		});
	}
}
