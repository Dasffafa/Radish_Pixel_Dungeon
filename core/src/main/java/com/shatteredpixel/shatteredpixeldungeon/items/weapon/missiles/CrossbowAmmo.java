package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

public abstract class CrossbowAmmo<T extends MeleeWeapon> extends MissileWeapon {

	private final Class<T> bowType;

	protected CrossbowAmmo(Class<T> bowType) {
		this.bowType = bowType;
	}

	protected final T launcher(Char owner) {
		if (owner == null || owner != Dungeon.hero) return null;
		// 投掷结算期间 weapon() 指向弹药。只看实际主手，避免换装后沿用上一发的弩。
		KindOfWeapon weapon = Dungeon.hero.belongings.equippedWeapon();
		return bowType.isInstance(weapon) ? bowType.cast(weapon) : null;
	}

	protected final T damageLauncher() {
		return launcher(damageOwner == null ? Dungeon.hero : damageOwner);
	}

	protected final int launcherLevel(T bow) {
		// 未鉴定的弩只在实际掷点时取真实等级，弹药预览不能暴露强化值。
		return damageOwner != null || bow.levelKnown ? bow.launcherLevel() : 0;
	}

	@Override
	public void throwSound() {
		if (launcher(Dungeon.hero) != null) {
			Sample.INSTANCE.play(Assets.Sounds.ATK_CROSSBOW, 1, Random.Float(0.87f, 1.15f));
		} else {
			super.throwSound();
		}
	}

	@Override
	public String statsInfo() {
		String info = super.statsInfo();
		T bow = launcher(Dungeon.hero);
		if (bow == null) return info;
		if (!info.isEmpty()) info += "\n\n";
		return info + Messages.get(this, bow.levelKnown ? "crossbow_bonus" : "crossbow_typical",
				bow.name(), displayDamage(false), displayDamage(true));
	}
}
