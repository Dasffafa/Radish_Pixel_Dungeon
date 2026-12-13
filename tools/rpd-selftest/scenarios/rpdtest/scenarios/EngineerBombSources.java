package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import rpdtest.Reflect;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerBombSources implements Scenario {

	@Override
	public String describe() {
		return "爆破手天赋爆炸、直接投掷与无归属来源的增伤及击退边界";
	}

	private static class FixedBlast extends Bomb {
		@Override
		public void explode(int cell) {
			hit(Actor.findChar(cell), 40, DamageType.PHYSICAL_NO_ARMOR, this, false);
		}

		void detonateFor(Hero hero, int cell, boolean thrown) {
			Reflect.call(this, "detonate", new Class<?>[]{Hero.class, int.class, boolean.class}, hero, cell, thrown);
		}
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		int cell = h.heroPos() + 2;
		Rat rat = h.spawn(new Rat(), cell);
		h.world("比较同等基础伤害的引爆来源", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.GRENADIER;
			Talent.initSubclassTalents(hero);
			hero.talents.get(2).put(Talent.SHOCKWAVE, 2);
			rat.HT = rat.HP = 500;
			rat.state = rat.PASSIVE;
			FixedBlast blast = new FixedBlast();
			blast.detonateFor(hero, cell, false);
			h.check(rat.HP == 440, "临界作业的自有爆炸也获得五成增伤");
			rat.HP = 500;
			Reflect.call(blast, "setStrength", new Class<?>[]{int.class}, 1);
			blast.detonateFor(hero, cell, false);
			h.check(rat.HP == 425, "天赋爆炸的一级强化与五成增伤相乘");
			rat.HP = 500;
			blast.explode(cell);
			h.check(rat.HP == 450, "无归属爆炸只计物品强化，不沿用上次归属");
			rat.HP = 500;
			new FixedBlast().explode(cell);
			h.check(rat.HP == 460, "护甲技能和环境基础爆炸不受职业增伤");
		});
		h.rest(1);
		h.check(h.get(() -> rat.pos == cell), "非投掷来源不会将中心目标击退");
	}
}
