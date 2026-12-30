package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.moonlight.FatedDraw.FatedDrawTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlast;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisintegrationTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap;
import rpdtest.H;
import rpdtest.Scenario;

public class BombBlast implements Scenario {

	public String describe() { return "普通炸弹的命中格、范围伤害、连爆和爆炸陷阱的装备保护"; }

	private static class Probe extends Bomb {
		int cell, center, edge, hits;

		@Override
		public void explode(int cell) {
			this.cell = cell;
			super.explode(cell);
		}

		@Override
		protected void hit(Char ch, int damage, DamageType type, Object source, boolean block) {
			if (ch.pos == cell) center = damage;
			else edge = damage;
			hits++;
		}
	}

	private static boolean landed(int cell, Bomb bomb) {
		Heap heap = Dungeon.level.heaps.get(cell);
		return heap != null && heap.items.contains(bomb);
	}

	public void run(H h) {
		Arena.start(h);
		int cell = h.heroPos() + 4, other = h.heroPos() - 4;
		Rat target = Arena.dummy(h, cell);
		Arena.dummy(h, cell + Arena.W + 1);
		Arena.dummy(h, other);
		h.world("固定掷骰，分开检查爆心与对角格的原始伤害", () -> {
			FatedDrawTracker max = Buff.affect(Dungeon.hero, FatedDrawTracker.class);
			max.activate(Dungeon.hero);
			int damage = 3 * (5 + Dungeon.scalingDepth());
			Probe blast = new Probe();
			blast.explode(cell);
			h.check(blast.hits == 2 && blast.center == damage, "保留爆心上限 " + blast.center);
			h.check(blast.edge == damage, "对角格同伤 " + blast.edge);
			blast.fromPrimedBomb = true;
			blast.explode(cell);
			h.check(blast.center == damage && blast.edge == Math.round(damage * 0.67f), "机甲预热炸弹原有衰减");
			max.detach();
			int min = (int) ((5 + Dungeon.scalingDepth()) * 1.5f);
			String range = min + "~" + damage;
			h.check(new Bomb().desc().contains(range) && new StoneOfBlast().desc().contains(range),
					"炸弹与爆炸符石预览 " + range);
		});
		h.world("爆炸陷阱与二次引爆", () -> {
			int floor = Dungeon.hero.pos - 4 * Arena.W;
			Item[] equipment = {new Sword(), new LeatherArmor(), new RingOfForce(),
					new WandOfMagicMissile(), new ThrowingKnife()};
			equipment[0].level(-1);
			for (Item item : equipment) Dungeon.level.drop(item, floor);
			Heap heap = Dungeon.level.heaps.get(floor);
			Food food = new Food();
			Dungeon.level.drop(food, floor);
			Probe chain = new Probe();
			Dungeon.level.drop(chain, floor);
			new ExplosiveTrap().set(floor).activate();
			h.check(chain.cell == floor && !heap.items.contains(chain), "地上的炸弹仍能连爆");
			h.check(!heap.items.contains(food), "普通食物仍会炸毁");
			for (Item item : equipment) {
				h.check(heap.items.contains(item), "地上保留 " + item.getClass().getSimpleName());
			}
		});
		h.world("解离陷阱共用物品堆的爆炸规则", () -> {
			int floor = Dungeon.hero.pos + 4 * Arena.W;
			Item sword = new Sword(), food = new Food();
			Heap heap = Dungeon.level.drop(sword, floor);
			Dungeon.level.drop(food, floor);
			new DisintegrationTrap().set(floor).activate();
			h.check(heap.items.contains(sword) && !heap.items.contains(food),
					"解离也不能用未强化装备是否被毁来鉴定等级");
		});
		Bomb unlit = h.give(new Bomb());
		h.throwAt(unlit, other);
		h.check(h.get(() -> landed(other, unlit) && unlit.fuse == null), "未点燃时停在目标脚下");
		Bomb lit = h.give(new Bomb());
		h.useOn(lit, Bomb.AC_LIGHTTHROW, cell);
		h.check(h.get(() -> landed(cell, lit) && lit.fuse != null), "点燃时停在目标脚下，引信正常");
		h.rest(2);
		h.check(h.get(() -> target.HP < target.HT && !landed(cell, lit) && lit.fuse == null),
				"引信烧完后在原地引爆");
	}
}
