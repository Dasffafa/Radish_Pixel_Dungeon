/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2024 Evan Debenham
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

package com.shatteredpixel.shatteredpixeldungeon.items.food;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerTalents;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CardConversionBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardFactory;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

import java.util.ArrayList;

public class Food extends Item {
	public static final float TIME_TO_EAT	= 3f;
	
	public static final String AC_EAT	= "EAT";
	
	public float energy = Hunger.HUNGRY;
	
	{
		stackable = true;
		image = ItemSpriteSheet.RATION;

		defaultAction = AC_EAT;

		bones = true;
	}
	
	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_EAT );
		return actions;
	}
	
	@Override
	public void execute( Hero hero, String action ) {

		super.execute( hero, action );

		if (action.equals( AC_EAT )) {
			// Advanced Food conversion takes priority over meal talents and diet challenges.
			CardConversionBuff conversion = hero.buff(CardConversionBuff.class);
			if (this.getClass() == Food.class && conversion != null && conversion.charges > 0
					&& hero.hasTalent(Talent.ADVANCED_FOOD) && !CardDeck.sealedInVault(hero)) {
				Item removed = detach( hero.belongings.backpack );
				if (removed == null) return;
				conversion.consume();
				CardDeck deck = CardDeck.getOrCreate(hero);
				deck.addToDiscard(CardFactory.ration());
				if (hero.pointsInTalent(Talent.ADVANCED_FOOD) >= 2) {
					boolean upgraded = false;
					for (Card c : deck.allCards()) {
						if (c.type == com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType.SMALL_RATION) {
							c.type = com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType.RATION;
							upgraded = true;
							break;
						}
					}
					if (!upgraded) {
						deck.addToDiscard(CardFactory.ration());
					}
				}
				GLog.i( Messages.get(this, "card_conversion") );
				if (hero.pointsInTalent(Talent.ADVANCED_FOOD) >= 2) {
					com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer.cancelCooldown(hero);
				}
				hero.sprite.operate( hero.pos );
				hero.busy();
				hero.spend( 1f );
				return;
			}

			if (hero.hasTalent(Talent.MEAL_UTILIZATION) && !(this instanceof HalfFood)) {
				Food eaten = (Food) detach( hero.belongings.backpack );
				if (eaten == null) return;
				eaten.satisfyPortion(hero, (eaten.energy + eaten.paintingBonus(hero)) / 2f);
				GLog.i( Messages.get(this, "eat_msg") );
				hero.sprite.operate( hero.pos );
				hero.busy();
				SpellSprite.show( hero, SpellSprite.FOOD );
				eatSFX();
				hero.spend(hero.hasTalent(Talent.TOILSOME_MEAL) ? 0f : 1f);
				Talent.onFoodEaten(hero, eaten.energy / 2f, eaten);
				Statistics.foodEaten++;
				Badges.validateFoodEaten();

				HalfFood half = new HalfFood(eaten);
				if (!half.collect(hero.belongings.backpack)) {
					Dungeon.level.drop(half, hero.pos).sprite.drop();
				}
				return;
			}
			
			detach( hero.belongings.backpack );
			
			satisfyPortion(hero, energy + paintingBonus(hero));
			GLog.i( Messages.get(this, "eat_msg") );
			
			hero.sprite.operate( hero.pos );
			hero.busy();
			SpellSprite.show( hero, SpellSprite.FOOD );
			eatSFX();
			
			hero.spend(hero.hasTalent(Talent.TOILSOME_MEAL) ? 0f : eatingTime());

			Talent.onFoodEaten(hero, energy, this);
			
			Statistics.foodEaten++;
			Badges.validateFoodEaten();
			
		}
	}

	protected void eatSFX(){
		Sample.INSTANCE.play( Assets.Sounds.EAT );
	}

	protected float eatingTime() {
		return mealTime(Dungeon.hero);
	}

	public static float mealTime(Hero hero) {
		if (hero.hasTalent(Talent.IRON_STOMACH)
				|| hero.hasTalent(Talent.ENERGIZING_MEAL)
				|| hero.hasTalent(Talent.MYSTICAL_MEAL)
				|| hero.hasTalent(Talent.INVIGORATING_MEAL)
				|| hero.hasTalent(Talent.FOCUSED_MEAL)
				|| hero.hasTalent(Talent.BLESS_FOOD)
				|| instantNutrition(hero)) {
			return 1f;
		}
		return TIME_TO_EAT;
	}

	public static boolean instantNutrition(Hero hero) {
		return hero.heroClass == HeroClasses.CARDTRICKSTER && hero.hasTalent(Talent.ADVANCED_FOOD);
	}

	protected static void healFromFood(Hero hero, int amount) {
		hero.heal(Challenges.limitsHealing(hero) ? Math.min(1, amount) : amount);
	}

	protected float paintingBonus(Hero hero) {
		return isPainting() && hero.hasTalent(Talent.PAINTED_FEAST) ? 100f : 0f;
	}

	protected void satisfy( Hero hero ){
		satisfyBase(hero, energy);
	}

	/** Applies this food's complete effect while restoring only the requested energy. */
	protected void satisfyPortion( Hero hero, float portionEnergy ) {
		float originalEnergy = energy;
		try {
			energy = portionEnergy;
			satisfy(hero);
		} finally {
			energy = originalEnergy;
		}
	}

	protected void satisfyBase( Hero hero, float foodValue ){
		float foodVal = foodValue;
		if (Dungeon.isChallenged(Challenges.NO_FOOD)){
			foodVal /= 3f;
		}

		Artifact.ArtifactBuff buff = hero.buff( HornOfPlenty.hornRecharge.class );
		if (buff != null && buff.isCursed()){
			foodVal *= 0.67f;
			GLog.n( Messages.get(Hunger.class, "cursedhorn") );
		}

		float time = hero.hasTalent(Talent.MEAL_UTILIZATION) ? 1f : eatingTime();
		EngineerTalents.eat(hero, foodVal, this instanceof MeatPie, time);
	}
	
	@Override
	public boolean isUpgradable() {
		return false;
	}
	
	@Override
	public boolean isIdentified() {
		return true;
	}
	
	@Override
	public int value() {
		return 10 * quantity;
	}
}
