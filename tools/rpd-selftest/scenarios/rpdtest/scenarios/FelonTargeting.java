package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bee;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LegendaryFelon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class FelonTargeting implements Scenario {

	@Override
	public String describe() {
		return "已预警的大跳不会因隐身或友军改变仇恨而重置";
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		int aimed = h.heroPos();
		LegendaryFelon charging = h.spawn(new LegendaryFelon(), aimed + 5);
		h.world("战吼冷却中", () -> {
			charging.state = charging.HUNTING;
			Reflect.set(charging, "roarCd", 30);
		});
		h.rest(1);
		h.require(h.get(() -> mark(charging) == aimed), "已标出原落点");
		MirrorImage mirror = new MirrorImage();
		PrismaticImage prism = new PrismaticImage();
		Bee bee = new Bee();
		h.world("准备三个友军", () -> {
			mirror.duplicate(Dungeon.hero);
			prism.duplicate(Dungeon.hero, 25);
			bee.spawn(8);
			bee.HP = bee.HT;
			bee.alignment = Char.Alignment.ALLY;
			bee.setPotInfo(aimed + 6, null);
			mirror.state = mirror.PASSIVE;
			prism.state = prism.PASSIVE;
			bee.state = bee.PASSIVE;
		});
		h.spawn(mirror, aimed + 6);
		h.spawn(prism, Arena.c(15, 9));
		h.spawn(bee, Arena.c(15, 11));
		for (Char ally : new Char[]{mirror, prism, bee}) {
			h.world("友军攻击蓄力中的重犯", () -> {
				h.require(ally.attack(charging, 1f, 1f, 1000f), "友军命中");
				h.check(charging.getEnemy() == ally && charging.state == Reflect.get(charging, "CHARGING")
						&& mark(charging) == aimed, ally.getClass().getSimpleName() + "改变仇恨但不重置蓄力");
			});
		}
		h.affect(bee, StoneOfAggression.Aggression.class, 5f);
		h.saveAndReload();
		LegendaryFelon restored = h.get(() -> (LegendaryFelon) Actor.findChar(aimed + 5));
		h.require(h.get(() -> restored != null && mark(restored) == aimed), "读档保留原落点");
		int hp = h.get(() -> Dungeon.hero.HP);
		h.drink(h.give(new PotionOfInvisibility()));
		h.check(h.get(() -> Dungeon.hero.invisible > 0 && Dungeon.hero.HP < hp
				&& Dungeon.level.distance(restored.pos, aimed) == 1 && (int) Reflect.get(restored, "quakeRing") == 1),
				"激怒和隐身不会让重犯重选目标，按时砸中原格并从实际落点预告第一圈");
	}

	private int mark(LegendaryFelon boss) {
		return Reflect.get(boss, "markedCell");
	}
}
