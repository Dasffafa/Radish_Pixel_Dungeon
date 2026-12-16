package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.MagicPaper;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.IncendiaryDart;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class PainterIgnition implements Scenario {
	public String describe() { return "燃烧飞镖与火焰法杖实投、地火刷新和读档后击杀"; }

	private static boolean fromHero(Char ch) {
		Burning fire = ch.buff(Burning.class);
		return fire != null && fire.getCauseChain().contains(Dungeon.hero);
	}

	private static void finish(H h, int cell, String label) {
		Char enemy = Actor.findChar(cell);
		h.require(enemy != null && fromHero(enemy), label + "读档后归属保留");
		enemy.HP = 1;
		enemy.buff(Burning.class).act();
		Heap heap = Dungeon.level.heaps.get(cell);
		int count = 0;
		if (heap != null) {
			for (Item item : heap.items) if (item instanceof MagicPaper) count += item.quantity();
		}
		h.check(!enemy.isAlive() && count == 1, label + "后续燃烧击杀只掉一张纸");
	}

	public void run(H h) {
		PainterDrawing.start(h);
		Rat first = Arena.dummy(h, Arena.c(12, 10));
		Rat second = Arena.dummy(h, Arena.c(7, 10));
		WandOfFireblast wand = h.give(new WandOfFireblast());
		IncendiaryDart dart = h.give(new IncendiaryDart());
		h.world("固定目标与命中", () -> {
			Reflect.set(Dungeon.hero, "attackSkill", Char.INFINITE_ACCURACY);
			wand.curCharges = wand.maxCharges;
			Buff.prolong(first, Roots.class, 20);
			Buff.prolong(second, Roots.class, 20);
		});
		h.zap(wand, first.pos);
		h.waitReady();
		h.check(h.get(() -> fromHero(first)), "法杖实际施放后点燃目标并记录来源");
		h.throwAt(dart, second.pos);
		h.waitReady();
		h.check(h.get(() -> fromHero(second)), "投掷命中后点燃目标并记录来源");
		h.world("地火刷新", () -> {
			Buff.affect(first, Burning.class).reignite(first);
			h.check(fromHero(first), "地火不会抹去先前的施加者");
		});
		h.saveAndReload();
		h.world("实际入口跨存档结算", () -> {
			finish(h, Arena.c(12, 10), "火焰法杖");
			finish(h, Arena.c(7, 10), "燃烧飞镖");
		});
	}
}
