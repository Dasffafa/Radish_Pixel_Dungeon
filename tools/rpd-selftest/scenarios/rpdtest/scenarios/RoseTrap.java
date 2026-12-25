package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.SoulEmber;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TrapHack;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class RoseTrap implements Scenario {
	public String describe() { return "诅咒玫瑰召出的怨灵落地即被骇入的爆炸陷阱击杀时不掉余烬"; }

	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		h.world("玫瑰只能向右召唤", () -> {
			int hero = Dungeon.hero.pos;
			Dungeon.hero.subClass = HeroSubClasses.HACKER;
			DriedRose rose = new DriedRose();
			Dungeon.hero.belongings.artifact = rose;
			rose.cursed = true;
			rose.activate(Dungeon.hero);
			DriedRose.roseRecharge charge = Dungeon.hero.buff(DriedRose.roseRecharge.class);
			for (int offset : PathFinder.NEIGHBOURS8) {
				if (offset != 1) Level.set(hero + offset, Terrain.WALL);
			}
			int position = hero + 2;
			int activated = 0;
			for (long seed = 510; seed < 519; seed++) {
				Level.set(position, Terrain.TRAP);
				ExplosiveTrap trap = new ExplosiveTrap();
				Dungeon.level.setTrap(trap.reveal(), position);
				TrapHack.hack(trap);
				Random.pushGenerator(seed);
				try {
					for (int i = 0; i < 2000 && trap.active; i++) charge.act();
				} finally {
					Random.popGenerator();
				}
				if (!trap.active && Dungeon.level.mobs.isEmpty()) activated++;
				int embers = 0;
				for (Heap heap : Dungeon.level.heaps.valueList()) {
					for (Item item : heap.items) if (item instanceof SoulEmber) embers += item.quantity();
				}
				h.check(embers == 0, "落地致死无余烬 " + seed + " 掉落 " + embers);
			}
			h.check(activated == 9, "实际触发并击杀 " + activated + "/9");
		});
	}
}
