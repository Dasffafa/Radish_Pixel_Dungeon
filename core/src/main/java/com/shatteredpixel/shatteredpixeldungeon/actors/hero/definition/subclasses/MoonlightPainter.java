package com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;

public class MoonlightPainter extends HeroSubClass {

	public MoonlightPainter() {
		super("PAINTER", HeroIcon.PAINTER);
	}

	@Override public Talent[] subclassT3() {
		return new Talent[]{ Talent.MASTERSTROKE, Talent.PAINTED_FEAST, Talent.INK_EROSION };
	}

	@Override public Talent[] subclassT4() {
		return new Talent[0];
	}
}
