package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.IncomingDamageModifier;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.RegionalSprite;
import com.watabou.utils.Bundle;
import java.util.List;

public class HellFiend extends RegionalMob implements IncomingDamageModifier {
	{
		spriteClass = RegionalSprite.Fiend.class;
		HP = HT = 20;
		minDamage = 25;
		maxDamage = 45;
		defenseSkill = 30;
		viewDistance = Light.DISTANCE;
		accuracy = 35;
		EXP = 15;
		maxLvl = 29;
		properties.add(Property.DEMONIC);
	}

	private static final int MAX_GUARDS = 4;
	private int guards = MAX_GUARDS;

	@Override
	public int attackProc(Char enemy, int damage) {
		damage = super.attackProc(enemy, damage);
		if (guards < MAX_GUARDS && alignment == Alignment.ENEMY && enemy == Dungeon.hero
				&& enemy.buff(Deminion.Sigil.class) != null && isActive()) {
			changeGuards(1);
		}
		return damage;
	}

	@Override
	protected void collectDamageModifiers(List<IncomingDamageModifier> modifiers) {
		super.collectDamageModifiers(modifiers);
		if (guards > 0) modifiers.add(this);
	}

	@Override
	public int onAllCalculationFinished(int damage, DamageInfo info) {
		if (damage <= 0 || guards <= 0) return damage;
		changeGuards(-1);
		return 0;
	}

	private void changeGuards(int delta) {
		guards += delta;
		if (sprite != null) {
			sprite.showStatusWithIcon(delta > 0 ? CharSprite.POSITIVE : CharSprite.NEUTRAL,
					"×" + guards, FloatingText.SHIELDING);
		}
	}

	@Override
	public String description() {
		return super.description() + "\n\n" + (guards > 0
				? Messages.get(this, "guard", guards) : Messages.get(this, "broken"));
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("guards", guards);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		guards = bundle.contains("guards") ? bundle.getInt("guards") : MAX_GUARDS;
	}
}
