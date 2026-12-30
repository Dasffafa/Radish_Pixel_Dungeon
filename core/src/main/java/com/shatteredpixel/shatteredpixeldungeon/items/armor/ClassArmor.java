/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2022 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModState;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChooseAbility;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Reflection;

import java.text.DecimalFormat;
import java.util.ArrayList;

abstract public class ClassArmor extends Armor {

	private static final String AC_ABILITY = "ABILITY";
	public static final String AC_TRANSFER = "TRANSFER";

	{
		levelKnown = true;
		cursedKnown = true;
		defaultAction = AC_ABILITY;

		bones = false;
	}

	// 只保存原甲种类和独有计数，不在存档里再放一套装备、刻印和挂件。
	private static final String ORIGINAL = "original_armor";
	private static final String EFFECT = "armor_effect";
	private Armor original;

	Armor originalArmor() {
		return original == null ? this : original;
	}

	private void inherit(Armor item) {
		Armor source = Armor.baseOf(item);
		Bundle state = new Bundle();
		source.storeEffect(state);
		setOriginal(source.getClass(), state);
	}

	private void setOriginal(Class<?> type, Bundle state) {
		original = null;
		if (type == null || type == Armor.class || !Armor.class.isAssignableFrom(type)
				|| ClassArmor.class.isAssignableFrom(type)) return;
		original = Reflection.newInstance(type.asSubclass(Armor.class));
		if (original != null) {
			original.wornAs = this;
			original.levelKnown = original.cursedKnown = true;
			original.restoreEffect(state);
		}
	}

	@Override
	protected ArmorBuff buff() {
		if (original == null) return super.buff();
		ArmorBuff effect = original.buff();
		original.buff = effect;
		return effect;
	}

	@Override
	public int DRMax(int lvl) {
		if (original == null) return super.DRMax(lvl);
		original.augment = augment;
		return original.DRMax(lvl);
	}

	@Override
	public int DRMin(int lvl, MeleeWeapon weapon, int weaponLevel) {
		if (original == null) return super.DRMin(lvl, weapon, weaponLevel);
		original.augment = augment;
		return original.DRMin(lvl, weapon, weaponLevel);
	}

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		return original == null ? super.proc(attacker, defender, damage)
				: original.proc(attacker, defender, damage);
	}

	@Override
	public float speedFactor(Char owner, float speed) {
		return original == null ? super.speedFactor(owner, speed) : original.speedFactor(owner, speed);
	}

	@Override
	public float evasionFactor(Char owner, float evasion) {
		return original == null ? super.evasionFactor(owner, evasion) : original.evasionFactor(owner, evasion);
	}

	@Override
	public String statsInfo() {
		if (original == null) return super.statsInfo();
		String effect = original.statsInfo();
		if (effect.isEmpty()) return effect;
		return Messages.get(ClassArmor.class, "retained", Messages.get(original, "name")) + "\n" + effect;
	}

	private Charger charger;
	public float charge = 0;

	public ClassArmor() {
		super( 5 );
	}

	@Override
	public void activate(Char ch) {
		super.activate(ch);
		if (charger != null) charger.detach();
		charger = new Charger();
		charger.attachTo(ch);
	}

	@Override
	public void removeFromWearer( Hero hero ) {
		super.removeFromWearer( hero );
		if (original != null) original.buff = null;
		if (charger != null){
			charger.detach();
			charger = null;
		}
	}

	@Override
	public int targetingPos(Hero user, int dst) {
		return user.armorAbility.targetedPos(user, dst);
	}

	public static ClassArmor upgrade (Hero owner, Armor armor ) {

		ClassArmor classArmor = null;

		if (owner.heroClass == HeroClasses.WARRIOR || owner.heroClass == HeroClasses.JUMBLE) {
			classArmor = new WarriorArmor();
		} else if (owner.heroClass == HeroClasses.ROGUE) {
			classArmor = new RogueArmor();
		} else if (owner.heroClass == HeroClasses.MAGE) {
			classArmor = new MageArmor();
		} else if (owner.heroClass == HeroClasses.HUNTRESS) {
			classArmor = new HuntressArmor();
		} else if (owner.heroClass == HeroClasses.RECTOR) {
			classArmor = new DuelistArmor();
		} else if (owner.heroClass == HeroClasses.MOONLIGHT) {
			classArmor = new MoonlightArmor();
		} else if (owner.heroClass == HeroClasses.CARDTRICKSTER) {
			classArmor = new CardTricksterArmor();
		} else if (owner.heroClass == HeroClasses.ENGINEER) {
			classArmor = new EngineerArmor();
		}

		armor.transferToysTo(classArmor);
		classArmor.level(armor.trueLevel());
		classArmor.tier = armor.tier;
		classArmor.augment = armor.augment;
		classArmor.inscribe( armor.glyph );
		classArmor.glyphHardened = armor.glyphHardened;
		classArmor.cursed = armor.cursed;
		classArmor.curseInfusionBonus = armor.curseInfusionBonus;
		classArmor.masteryPotionBonus = armor.masteryPotionBonus;
		ModState.copyTo( armor, classArmor );
		classArmor.inherit(armor);
		classArmor.identify();

		classArmor.charge = 50;

		return classArmor;
	}

	private static final String ARMOR_TIER	= "armortier";
	private static final String CHARGE	    = "charge";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ARMOR_TIER, tier );
		bundle.put( CHARGE, charge );
		if (original != null) {
			bundle.put(ORIGINAL, original.getClass());
			Bundle state = new Bundle();
			original.storeEffect(state);
			bundle.put(EFFECT, state);
		}
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		original = null;
		super.restoreFromBundle( bundle );
		tier = bundle.getInt( ARMOR_TIER );
		charge = bundle.getFloat(CHARGE);
		if (bundle.contains(ORIGINAL)) setOriginal(bundle.getClass(ORIGINAL), bundle.getBundle(EFFECT));
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		if (isEquipped( hero )) {
			actions.add( AC_ABILITY );
		}
		actions.add( AC_TRANSFER );
		return actions;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (hero.armorAbility != null && action.equals(AC_ABILITY)){
			return hero.armorAbility.name().toUpperCase();
		} else {
			return super.actionName(action, hero);
		}
	}

	@Override
	public String status() {
		return Messages.format( "%.0f%%", Math.floor(charge) );
	}

	@Override
	public void execute( Hero hero, String action ) {

		super.execute( hero, action );

		if (action.equals(AC_ABILITY)){

			if (hero.armorAbility == null){
				GameScene.show(new WndChooseAbility(null, this, hero));
			} else if (!isEquipped( hero )) {
				usesTargeting = false;
				GLog.w( Messages.get(this, "not_equipped") );
			} else if (charge < hero.armorAbility.chargeUse(hero)) {
				usesTargeting = false;
				GLog.w( Messages.get(this, "low_charge") );
			} else  {
				usesTargeting = hero.armorAbility.useTargeting();
				if (!(hero.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.moonlight.ToyBackpack)) {
					com.shatteredpixel.shatteredpixeldungeon.items.toys.TieredToyEffects.onAbilityUsed(hero);
				}
				hero.armorAbility.use(this, hero);
			}

		} else if (action.equals(AC_TRANSFER)){

			GameScene.show(new WndOptions(new ItemSprite(ItemSpriteSheet.CROWN),
					Messages.get(ClassArmor.class, "transfer_title"),
					Messages.get(ClassArmor.class, "transfer_desc"),
					Messages.get(ClassArmor.class, "transfer_prompt"),
					Messages.get(ClassArmor.class, "transfer_cancel")){
				@Override
				protected void onSelect(int index) {
					if (index == 0){
						GameScene.selectItem(new WndBag.ItemSelector() {
							@Override
							public String textPrompt() {
								return Messages.get(ClassArmor.class, "transfer_prompt");
							}

							@Override
							public boolean itemSelectable(Item item) {
								return item instanceof Armor;
							}

							@Override
							public void onSelect(Item item) {
								if (item == null || item == ClassArmor.this) return;

								Armor armor = (Armor)item;
								original = null;
								level(armor.trueLevel());
								inherit(armor);
								armor.detach(hero.belongings.backpack);
								if (hero.belongings.armor == armor){
									//穿在身上的护甲被直接消耗掉，没有经过「脱下」：
									//它自带的状态、玩具效果和外观要在这里摘掉
									armor.removeFromWearer(hero);
								}
								crackedByCrystal = armor.crackedByCrystal;
								tier = armor.tier;
								augment = armor.augment;
								inscribe( armor.glyph );
								glyphHardened = armor.glyphHardened;
								cursed = armor.cursed;
								curseInfusionBonus = armor.curseInfusionBonus;
								masteryPotionBonus = armor.masteryPotionBonus;
								ModState.copyTo( armor, ClassArmor.this );
								BrokenSeal seal = armor.checkSeal();
								if (seal != null) {
									// 来源护甲的等级已包含纹章，转移时只需重新绑定。
									armor.attachedToys.remove(seal);
									bindToy(seal);
									if (crackedByCrystal) crackFromCrystal();
								} else {
									//自己身上的纹章如果升过级，那一级是记在护甲等级里的。上面把等级整个换成了来源护甲的，
									//要把这一级补回来，否则它就凭空没了，以后拆下纹章还要再扣一级
									BrokenSeal own = checkSeal();
									if (own != null && own.level() > 0) {
										level(trueLevel() + 1);
										Badges.validateItemLevelAquired(ClassArmor.this);
									}
								}

								if (hero.belongings.armor == ClassArmor.this) {
									bindWearer(hero);
									refreshArmorBuff(hero);
								}
								identify();

								GLog.p( Messages.get(ClassArmor.class, "transfer_complete") );
								hero.sprite.operate(hero.pos);
								hero.sprite.emitter().burst( Speck.factory( Speck.CROWN), 12 );
								Sample.INSTANCE.play( Assets.Sounds.EVOKE );
								hero.spend(Actor.TICK);
								hero.busy();

							}
						});
					}
				}
			});

		}
	}

	@Override
	public String desc() {
		String desc = super.desc();
		if(Dungeon.hero != null){
			if (Dungeon.hero.belongings.contains(this)) {
				ArmorAbility ability = Dungeon.hero.armorAbility;
				if (ability != null) {
					desc += "\n\n" + ability.shortDesc();
					float chargeUse = ability.chargeUse(Dungeon.hero);
					desc += " " + Messages.get(this, "charge_use", new DecimalFormat("#.##").format(chargeUse));
				} else {
					desc += "\n\n" + "_" + Messages.get(this, "no_ability") + "_";
				}
			}

		}

		return desc;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public int value() {
		return 0;
	}

	public class Charger extends Buff {

		@Override
		public boolean attachTo( Char target ) {
			if (super.attachTo( target )) {
				//if we're loading in and the hero has partially spent a turn, delay for 1 turn
				if (now() == 0 && cooldown() == 0 && target.cooldown() > 0) spend(TICK);
				return true;
			}
			return false;
		}

		@Override
		public boolean act() {
			LockedFloor lock = target.buff(LockedFloor.class);
			if (lock == null || lock.regenOn()) {
				float chargeGain = 100 / 500f; //500 turns to full charge
				// 能量戒加速护甲技能充能
				chargeGain *= com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy
						.armorChargeMultiplier(target);
				charge += chargeGain;
				updateQuickslot();
				if (charge > 100) {
					charge = 100;
				}
			}
			spend(TICK);
			return true;
		}
	}
}
