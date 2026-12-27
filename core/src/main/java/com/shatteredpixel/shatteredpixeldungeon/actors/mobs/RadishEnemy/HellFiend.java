package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.IncomingDamageModifier;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.RegionalSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import java.util.List;

public class HellFiend extends RegionalMob implements IncomingDamageModifier, BuffIndicator.PassiveStatus {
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
			guards++;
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
		guards--;
		return 0;
	}

	// 薄壳是怪物自身的能力。图标只读取原有计数，不加入可被清除、转移或存档的状态。
	private final Shell shell = new Shell();

	@Override
	public Buff passiveStatus() {
		return guards > 0 ? shell : null;
	}

	private class Shell extends Buff {
		@Override
		public String icon() {
			return BuffIndicator.ARMOR;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(1.7f, 0.9f, 0.5f);
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString(guards);
		}

		@Override
		public String desc() {
			return Messages.get(this, "desc", guards);
		}
	}

	@Override
	public String journalDesc() {
		return super.description();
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
