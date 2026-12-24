package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.IncomingDamageModifier;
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
		accuracy = 35;
		EXP = 15;
		maxLvl = 29;
		properties.add(Property.DEMONIC);
	}

	private int guards = 4;

	@Override
	protected void collectDamageModifiers(List<IncomingDamageModifier> modifiers) {
		super.collectDamageModifiers(modifiers);
		if (guards > 0) modifiers.add(this);
	}

	@Override
	public int onAllCalculationFinished(int damage, DamageInfo info) {
		if (damage <= 0 || guards <= 0) return damage;
		guards--;
		if (sprite != null) sprite.showStatus(CharSprite.POSITIVE, Messages.get(this, "guard", guards));
		return 0;
	}

	@Override
	public String description() {
		return super.description() + (guards > 0 ? "" : "\n\n" + Messages.get(this, "broken"));
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("guards", guards);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		guards = bundle.contains("guards") ? bundle.getInt("guards") : 4;
	}
}
