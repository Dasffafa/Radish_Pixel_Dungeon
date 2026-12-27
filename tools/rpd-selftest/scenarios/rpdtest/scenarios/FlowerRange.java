package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Scenario;

public class FlowerRange implements Scenario {
	@Override public String describe() { return "火晶花回击受墙体、射程与水面影响"; }

	private void check(H h, FireCrystalFlower flower, boolean shot, boolean burning, String name) {
		Hero hero = Dungeon.hero;
		Buff.detach(hero, Burning.class);
		int before = hero.HP;
		flower.damage(DamageInfo.physical(1, hero, new Dart()));
		int loss = before - hero.HP;
		h.check((shot ? loss >= 3 && loss <= 6 : loss == 0)
				&& (hero.buff(Burning.class) != null) == burning, name + " 受伤 " + loss);
	}

	@Override public void run(H h) {
		Arena.start(h);
		FireCrystalFlower flower = h.spawn(new FireCrystalFlower(), Arena.c(18, 10));
		h.world("八格边界与水面", () -> {
			Hero hero = Dungeon.hero;
			check(h, flower, true, true, "射程内");
			Buff.affect(flower, Paralysis.class, 5f);
			h.require(flower.paralysed > 0, "麻痹已生效");
			check(h, flower, false, false, "麻痹时不反击");
			Buff.detach(flower, Paralysis.class);
			check(h, flower, true, true, "麻痹解除后恢复反击");
			int cell = Arena.c(13, 10);
			Level.set(cell, Terrain.WALL);
			check(h, flower, false, false, "墙后无反击");
			Level.set(cell, Terrain.HIGH_GRASS);
			check(h, flower, true, true, "高草不挡火球");
			Level.set(cell, Terrain.EMPTY);
			Level.set(hero.pos, Terrain.WATER);
			check(h, flower, true, false, "站水中仍受火球直伤但不会被点燃");
			hero.flying = true;
			check(h, flower, true, true, "飞过水面无法避火");
			hero.flying = false;
			Level.set(hero.pos, Terrain.ENTRANCE);
		});
		h.placeHero(Arena.c(9, 10));
		h.world("九格外", () -> check(h, flower, false, false, "超出八格射程不能反击"));
		h.placeHero(Arena.c(10, 10));
		Arena.dummy(h, Arena.c(14, 10));
		h.world("生物截断弹道", () -> check(h, flower, false, false, "穿不过沿途怪物"));
	}
}
