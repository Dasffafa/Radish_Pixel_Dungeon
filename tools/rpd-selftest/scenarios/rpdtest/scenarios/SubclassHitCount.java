package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import rpdtest.H;
import rpdtest.Scenario;

public class SubclassHitCount implements Scenario {
	@Override
	public String describe() {
		return "普通角斗士和杂散双转职每次命中均只积累一层连击";
	}

	private static int combo(Hero hero) {
		Combo tracker = hero.buff(Combo.class);
		return tracker == null ? 0 : rpdtest.Reflect.get(tracker, "count");
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.WARRIOR, "RPDTEST");
		Rat enemy = h.spawn(new Rat(), h.heroPos() + 1);
		h.world("对比同一命中处理", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.GLADIATOR;
			hero.attackProc(enemy, 5);
			h.check(combo(hero) == 1, "普通角斗士第一次命中只有一层连击");
			hero.attackProc(enemy, 5);
			h.check(combo(hero) == 2, "第二次命中增加一层");
			Buff.detach(hero, Combo.class);
			hero.heroClass = HeroClasses.JUMBLE;
			hero.subClass = HeroSubClasses.JUMBLE;
			hero.jumbleFirst = HeroSubClasses.HACKER;
			hero.jumbleSecond = HeroSubClasses.GLADIATOR;
			hero.attackProc(enemy, 5);
			h.check(combo(hero) == 1, "杂散的第二副职只触发一次");
		});
	}
}
