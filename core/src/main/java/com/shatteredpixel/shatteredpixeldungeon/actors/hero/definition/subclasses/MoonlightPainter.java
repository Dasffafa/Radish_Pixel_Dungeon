package com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.watabou.utils.Random;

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

	private static int inkRank(Char target) {
		if (target.alignment != Char.Alignment.ENEMY || Dungeon.hero == null
				|| !Dungeon.hero.hasSubClass(HeroSubClasses.PAINTER)) return 0;
		return Dungeon.hero.pointsInTalent(Talent.INK_EROSION);
	}

	public static boolean keepsBurning(Char target) {
		return inkRank(target) >= 3;
	}

	public static void enterWater(Mob enemy) {
		if (enemy.inkTriggered || !enemy.isAlive()) return;
		int rank = inkRank(enemy);
		if (rank <= 0) return;
		enemy.inkTriggered = true;

		// 先延长旧状态，避免本次新施加的负面也被延长。
		if (rank >= 2) {
			for (Buff effect : enemy.buffs()) {
				if (effect.type == Buff.buffType.NEGATIVE) effect.extendDuration(2);
			}
		}
		switch (Random.Int(3)) {
			case 0: Buff.prolong(enemy, Blindness.class, 2f); break;
			case 1: Buff.prolong(enemy, Cripple.class, 2f); break;
			case 2: Buff.prolong(enemy, Paralysis.class, 2f); break;
		}
	}
}
