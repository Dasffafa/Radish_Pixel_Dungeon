package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ScorpionCrossbow;

public abstract class BallistaAmmo extends CrossbowAmmo<ScorpionCrossbow> {

	protected BallistaAmmo() {
		super(ScorpionCrossbow.class);
	}

	@Override
	public int min(int lvl) {
		ScorpionCrossbow bow = damageLauncher();
		return super.min(lvl) + (bow == null ? 0 : 3 + launcherLevel(bow));
	}

	@Override
	public int max(int lvl) {
		ScorpionCrossbow bow = damageLauncher();
		return super.max(lvl) + (bow == null ? 0 : 15 + 5 * launcherLevel(bow));
	}

	@Override
	public float accuracyFactor(Char owner, Char target) {
		return super.accuracyFactor(owner, target) * (launcher(owner) != null ? 1.5f : 1f);
	}
}
