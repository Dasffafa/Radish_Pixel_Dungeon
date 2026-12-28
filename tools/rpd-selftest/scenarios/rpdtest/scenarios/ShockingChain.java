package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;

import rpdtest.H;
import rpdtest.Scenario;

public class ShockingChain implements Scenario {
	public String describe() { return "电击的两侧分支、友军导电、水面、阻挡和电击元素近战"; }

	public static class Target extends Rat {
		int hits, amount;

		@Override
		public void damage(DamageInfo info) {
			if (info.getType() == DamageType.LIGHTNING) {
				hits++;
				amount += info.getDamage();
			}
		}
	}

	public static class Shock extends Elemental.ShockElemental {
		void strike(Char victim) {
			meleeProc(victim, 100);
		}
	}

	private Target target(H h, int x, int y) {
		Target t = new Target();
		t.state = t.PASSIVE;
		return h.spawn(t, Arena.c(x, y));
	}

	public void run(H h) {
		Arena.start(h);
		Target main = target(h, 11, 10);
		Target north = target(h, 11, 8);
		Target south = target(h, 11, 12);
		Hero hero = Dungeon.hero;
		Sword sword = new Sword();
		Shocking shock = new Shocking();
		h.world("两侧都在第一跳范围内", () -> {
			RingOfArcana ring = new RingOfArcana();
			ring.level(4);
			hero.belongings.ring = ring;
			ring.activate(hero);
			hero.belongings.weapon = sword;
			sword.identify();
			sword.level(3);
			sword.enchant(shock);
			int damage = sword.proc(hero, main, 100);
			h.check(damage == 100 && main.hits == 0, "普通伤害不变，主目标不再挨电");
			h.check(north.hits == 1 && north.amount == 51, "上方两格只吃一段");
			h.check(south.hits == 1 && south.amount == 51, "下方两格不会因上方已经传电而漏掉");
		});
		h.frames(4);
		h.screenshot("branches");

		Target ally = target(h, 13, 10);
		Target far = target(h, 15, 10);
		Target across = target(h, 11, 14);
		Target joined = target(h, 12, 11);
		h.setTerrain(main.pos, Terrain.WATER);
		h.setTerrain(south.pos, Terrain.WATER);
		h.fillTerrain(10, 13, 12, 13, Terrain.WALL);
		h.world("闭环与墙壁", () -> {
			ally.alignment = Char.Alignment.ALLY;
			sword.proc(hero, main, 100);
			h.check(main.hits == 0 && ally.hits == 0, "水中的主目标和友军仍免于附魔传电");
			h.check(south.hits == 2 && joined.hits == 1, "多条路径抵达同一目标只结算一次");
			h.check(far.hits == 0 && across.hits == 0, "干地后续只传一格，水面也不能穿墙");
		});
		h.setTerrain(ally.pos, Terrain.WATER);
		h.world("水中友军传电", () -> {
			sword.proc(hero, main, 100);
			h.check(far.hits == 1 && ally.hits == 0, "友军能在水中向外传两格");
			ally.flying = true;
			sword.proc(hero, main, 100);
			h.check(far.hits == 1, "飞行单位不延长传播距离");
		});

		Shock elemental = h.spawn(new Shock(), Arena.c(11, 9));
		h.world("电击元素的近战规则独立", () -> {
			elemental.strike(main);
			h.check(main.hits == 1 && main.amount == 40, "电击元素近战会额外电击水中的主目标");
		});
		h.setTerrain(main.pos, Terrain.EMPTY);
		h.world("主目标上岸", () -> {
			elemental.strike(main);
			h.check(main.hits == 1, "电击元素近战不额外电击陆地上的主目标");
		});
	}
}
