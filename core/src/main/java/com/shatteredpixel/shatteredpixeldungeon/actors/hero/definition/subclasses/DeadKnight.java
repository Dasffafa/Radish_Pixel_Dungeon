package com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class DeadKnight extends HeroSubClass {

	public DeadKnight(){
		super("DEAD_KNIGHT", HeroIcon.DEAD_KNIGHT);
	}

	@Override public Talent[] subclassT3() {
		return new Talent[]{ Talent.BLACK_LOVE, Talent.DEAD_POWER, Talent.EXP_IMPOTION };
	}

	@Override public Talent[] subclassT4() {
		return new Talent[]{ Talent.BLOOD_PURSUIT, Talent.LINGERING_SENTENCE };
	}

	public static float pursuitSpeed(Hero hero, int from, int step) {
		if (from == step || !hero.hasSubClass(HeroSubClasses.DEAD_KNIGHT)
				|| !Dungeon.level.adjacent(from, step)) return 1f;
		int rank = hero.pointsInTalent(Talent.BLOOD_PURSUIT);
		if (rank <= 0) return 1f;
		for (Mob m : Dungeon.level.mobs) {
			if (m.alignment != Char.Alignment.ENEMY || !m.isAlive() || !Dungeon.level.heroFOV[m.pos] || m.invisible > 0) continue;
			Bleeding bleeding = m.buff(Bleeding.class);
			if (bleeding != null && bleeding.level() > 0
					&& Dungeon.level.trueDistance(step, m.pos) < Dungeon.level.trueDistance(from, m.pos)) {
				return 1f + 0.15f * rank;
			}
		}
		return 1f;
	}

	public static void onExecution(Hero hero, Mob victim) {
		int rank = hero.pointsInTalent(Talent.LINGERING_SENTENCE);
		if (rank <= 0 || !hero.hasSubClass(HeroSubClasses.DEAD_KNIGHT) || !hero.isAlive()
				|| victim.alignment != Char.Alignment.ENEMY || victim.EXP <= 0
				|| !Dungeon.level.heroFOV[victim.pos] || victim.invisible > 0) return;
		// 必须先判定是否已无其他敌人，不能把执行模式的连锁击杀算作亲手收尾。
		for (Mob m : Dungeon.level.mobs) {
			if (m != victim && m.isAlive() && m.alignment == Char.Alignment.ENEMY
					&& Dungeon.level.heroFOV[m.pos] && m.invisible <= 0) return;
		}
		Sentence ready = Buff.affect(hero, Sentence.class);
		if (ready != null) {
			int amount = (int) Math.min(12, ((long) victim.EXP * rank + 3) / 4);
			ready.damage = Math.max(ready.damage, amount);
			BuffIndicator.refreshHero();
		}
	}

	public static int spendSentence(Hero hero, Char enemy) {
		Sentence ready = hero.buff(Sentence.class);
		if (ready == null || !enemy.isAlive() || enemy.alignment != Char.Alignment.ENEMY
				|| !hero.hasSubClass(HeroSubClasses.DEAD_KNIGHT) || !hero.hasTalent(Talent.LINGERING_SENTENCE)) return 0;
		ready.detach();
		return ready.damage;
	}

	public static class Sentence extends Buff {
		{ type = buffType.POSITIVE; }

		private int damage;

		@Override public String icon() { return BuffIndicator.WEAPON; }
		@Override public void tintIcon(Image icon) { icon.hardlight(0xD45861); }
		@Override public String iconTextDisplay() { return Integer.toString(damage); }
		@Override public String desc() { return Messages.get(this, "desc", damage); }

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("damage", damage);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			damage = bundle.getInt("damage");
		}
	}
}
