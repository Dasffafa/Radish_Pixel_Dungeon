package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.MagicPaper;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfDestruction;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class PainterPaper implements Scenario {
	public String describe() { return "魔法纸掉落、饥饿小数边界、来源链和他人击杀"; }

	private static void kill(H h, int y, DamageInfo hit, int expected) {
		int cell = Arena.c(13, y);
		Rat enemy = Arena.dummy(h, cell);
		h.world("击杀并清点纸张", () -> {
			enemy.damage(hit);
			h.require(!enemy.isAlive(), "击杀生效");
			Heap loot = Dungeon.level.heaps.get(cell);
			int count = 0;
			if (loot != null) {
				for (Item item : loot.items) {
					if (item instanceof MagicPaper) count += item.quantity();
				}
			}
			h.check(count == expected, "第" + y + "行掉落纸张 " + count + "，期望 " + expected);
		});
	}

	private static DamageInfo hit(Char attacker, Object source) {
		return DamageInfo.of(1000, DamageType.PHYSICAL_NO_ARMOR, attacker, source);
	}

	public void run(H h) {
		PainterDrawing.start(h);
		Hero hero = h.get(() -> Dungeon.hero);
		Hunger hunger = h.get(() -> hero.buff(Hunger.class));
		kill(h, 4, hit(hero, hero), 1);
		h.world("接近饥饿阈值", () -> {
			hero.talents.get(2).put(Talent.PAINTED_FEAST, 2);
			Reflect.set(hunger, "level", Hunger.HUNGRY - 0.25f);
		});
		kill(h, 5, hit(hero, hero), 1);
		h.world("正好饥饿", () -> Reflect.set(hunger, "level", Hunger.HUNGRY));
		kill(h, 6, hit(hero, hero), 2);
		kill(h, 7, hit(null, new WandOfMagicMissile()), 2);
		kill(h, 8, hit(hero, new Object()), 2);
		kill(h, 9, hit(null, new Object()).setCauseChain(java.util.Collections.singletonList(hero)), 2);
		Rat other = Arena.dummy(h, Arena.c(15, 9));
		kill(h, 10, hit(other, new WandOfMagicMissile()), 0);
		kill(h, 11, hit(other, other), 0);
		kill(h, 12, hit(null, Chasm.class), 0);
		h.world("进入饥饿末期", () -> Reflect.set(hunger, "level", hunger.getMaxHunger()));
		kill(h, 13, hit(hero, hero), 2);
		Rat rat = Arena.dummy(h, Arena.c(9, 10));
		h.world("破灭灼烧", () -> {
			RingOfDestruction ring = new RingOfDestruction();
			hero.belongings.ring = ring;
			ring.activate(hero);
			Dungeon.observe();
			rat.HP = 1;
			for (int n = 0; n < 34 && rat.isAlive(); n++) hero.buff(RingOfDestruction.Destruction.class).act();
			Heap heap = Dungeon.level.heaps.get(rat.pos);
			int papers = 0;
			if (heap != null) {
				for (Item item : heap.items) if (item instanceof MagicPaper) papers += item.quantity();
			}
			h.check(!rat.isAlive() && papers == 2, "戒指击杀也获得饥饿加成");
		});
		h.world("移除画师转职", () -> hero.subClass = HeroSubClasses.NONE);
		kill(h, 14, hit(hero, hero), 0);
	}
}
