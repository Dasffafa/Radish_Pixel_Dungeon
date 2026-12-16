package com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;

public class Battlepreist extends HeroSubClass {

	public Battlepreist(){
		super("BATTLEPREIST", HeroIcon.BATTLE_PRIEST);
	}

	public static int ironSunBonus(Hero hero) {
		if (!hero.hasTalent(Talent.IRON_SUN)) return 0;
		int bonus = 0;
		for (Buff buff : hero.buffs(Buff.class)) {
			if (!BuffIndicator.NONE.equals(buff.icon())) bonus += 3;
		}
		return bonus;
	}

	@Override public Talent[] subclassT3() {
		return new Talent[]{ Talent.IRON_SUN, Talent.PHARCIS_BLESS, Talent.BEN_WORK };
	}
	@Override public Talent[] subclassT4() {
		return new Talent[]{ Talent.ADRENAL_COMBAT, Talent.GIFT };
	}
}
