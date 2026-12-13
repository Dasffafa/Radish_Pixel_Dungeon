package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Noisemaker;
import rpdtest.Reflect;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerNoisemaker implements Scenario {

	@Override
	public String describe() {
		return "鞭炮附着、随目标移动、引敌、读档与接触引爆";
	}

	private static void place(Rat rat, int cell) {
		rat.pos = cell;
		rat.sprite.place(cell);
		Dungeon.level.occupyCell(rat);
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		int pos = h.heroPos(), cell = pos + 3, width = h.get(() -> Dungeon.level.width());
		Rat carrier = h.spawn(new Rat(), cell);
		Rat second = h.spawn(new Rat(), cell + 4);
		Rat friend = h.spawn(new Rat(), cell + width);
		for (Rat rat : new Rat[]{carrier, second, friend}) h.affect(rat, Paralysis.class, 80);
		h.world("准备升级鞭炮与目标", () -> {
			Dungeon.hero.subClass = HeroSubClasses.GRENADIER;
			for (Rat rat : new Rat[]{carrier, second, friend}) rat.HP = rat.HT = 500;
			friend.alignment = Char.Alignment.ALLY;
		});
		Noisemaker stack = h.give(new Noisemaker());
		h.world("两枚鞭炮", () -> {
			stack.quantity(2);
			stack.level(1);
		});
		h.useOn(stack, Bomb.AC_LIGHTTHROW, cell);
		h.check(h.get(() -> carrier.HP == 500 && friend.HP == 500 && stack.quantity() == 1
				&& Dungeon.level.heaps.get(cell) == null), "投中后附着，不被旁边的友方引爆");
		h.check(h.get(() -> Reflect.<Integer>get(second, "target") == cell), "发出声音吸引其他敌人");
		int moved = cell + 2 * width;
		h.world("携带者移动", () -> {
			place(friend, pos - 3);
			place(carrier, moved);
		});
		h.rest(2);
		h.saveAndReload();
		h.rest(5);
		Rat restored = h.get(() -> (Rat) Dungeon.level.findMob(moved));
		Rat enemy = h.get(() -> (Rat) Dungeon.level.findMob(cell + 4));
		h.check(h.get(() -> restored.HP == 500 && Reflect.<Integer>get(enemy, "target") == moved),
				"读档后继续从携带者的新位置引敌");
		Rat edge = h.spawn(new Rat(), moved + 2);
		h.affect(edge, Paralysis.class, 50);
		h.world("另一名敌人接触", () -> {
			edge.HP = edge.HT = 500;
			place(enemy, moved + width + 1);
			h.check(restored.HP < 500 && enemy.HP < 500 && edge.HP < 500,
					"接触后在新位置引爆，保留强化范围");
		});
		int hp = h.get(() -> restored.HP);
		h.rest(2);
		h.check(h.get(() -> restored.HP == hp), "接触后只引爆一次");
		Noisemaker last = h.get(() -> Dungeon.hero.belongings.getItem(Noisemaker.class));
		h.useOn(last, Item.AC_THROW, pos - 2);
		h.check(h.get(() -> Dungeon.level.heaps.get(pos - 2).peek() instanceof Noisemaker
				&& ((Noisemaker) Dungeon.level.heaps.get(pos - 2).peek()).fuse == null),
				"同一堆剩下的鞭炮仍可未点燃投掷");
	}
}
