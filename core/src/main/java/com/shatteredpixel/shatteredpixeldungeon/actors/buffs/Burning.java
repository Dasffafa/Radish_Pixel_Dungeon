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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Phoenix;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.MoonlightPainter;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ElmoParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.LawFragment;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Brimstone;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Swamp;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.food.ChargrilledMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.List;

public class Burning extends DamageOverTime implements Hero.Doom {

	// 律法残页按纸张处理，不把它改为会触发读卷轴天赋的卷轴。
	public static boolean burnsToAsh(Item item) {
		return !item.unique && (item instanceof Scroll || item instanceof LawFragment);
	}

	static boolean canBurnInPack(Item item) {
		return burnsToAsh(item) || (!item.unique && (item instanceof MysteryMeat || item instanceof FrozenCarpaccio));
	}

	static boolean rollPackFire(int turns) {
		return !(Dungeon.level instanceof VaultLevel) && Random.Int(3) < turns - 3;
	}

	
	private static final float DURATION = 8f;
	
	private float left;

	@Override
	public void extendDuration(int turns) {
		left += turns;
	}
	
	//for tracking burning of hero items
	private int burnIncrement = 0;
	private Class<?> fireSource;

	private static final String LEFT	= "left";
	private static final String BURN	= "burnIncrement";

	{
		type = buffType.NEGATIVE;
		announced = true;
	}
	
	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LEFT, left );
		bundle.put( BURN, burnIncrement );
		if (fireSource != null) bundle.put("fire_source", fireSource);
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
		left = bundle.getFloat( LEFT );
		burnIncrement = bundle.getInt( BURN );
		fireSource = bundle.contains("fire_source") ? bundle.getClass("fire_source") : null;
	}

	@Override
	public boolean attachTo(Char target) {
		Buff.detach( target, Chill.class);

		return super.attachTo(target);
	}

	private int burnDamage() {
		int damage = Char.combatRoll(1, 3 + Dungeon.scalingDepth()/4);
		return target != null && target.buff(Phoenix.Scorch.class) != null ? 2 * damage : damage;
	}

	// 只提前结算一跳伤害，不消耗燃烧时间，不提前烧毁物品或点燃脚下地形。
	// 此时仍在攻击中，死亡由主攻击统一处理。
	public void flashBurn(Char attacker) {
		if (target == null || !target.isActive() || target.isImmune(getClass())
				|| target.buff(TimekeepersHourglass.timeStasis.class) != null
				|| target.buff(TimeStasis.class) != null) return;
		DamageInfo damage = DamageInfo.burningStatus(burnDamage(), attacker);
		damage.setCauseChain(getCauseChain());
		target.damage(damage);
	}

	@Override
	public boolean act() {
		
		if (target.isAlive() && !target.isImmune(getClass())) {
			
			int damage = burnDamage();
			Buff.detach( target, Chill.class);

			DamageInfo dmgInfo = DamageInfo.burningStatus(damage, this);
			dmgInfo.setCauseChain(getCauseChain());

			if (target instanceof Hero
					&& target.buff(TimekeepersHourglass.timeStasis.class) == null
					&& target.buff(TimeStasis.class) == null) {

				Hero hero = (Hero)target;

				hero.damage( dmgInfo );
				burnIncrement++;

				//at 4+ turns, there is a (turns-3)/3 chance an item burns
				if (rollPackFire(burnIncrement)){
					burnIncrement = 0;

					ArrayList<Item> burnable = new ArrayList<>();
					//does not reach inside of containers
					if (!hero.belongings.lostInventory()) {
						for (Item i : hero.belongings.backpack.items) {
							if (canBurnInPack(i)) {
								burnable.add(i);
							}
						}
					}

					if (!burnable.isEmpty()){
						Item toBurn = Random.element(burnable).detach(hero.belongings.backpack);
						GLog.w( Messages.capitalize(Messages.get(this, "burnsup", toBurn.title())) );
						if (toBurn instanceof MysteryMeat || toBurn instanceof FrozenCarpaccio){
							ChargrilledMeat steak = new ChargrilledMeat();
							if (!steak.collect( hero.belongings.backpack )) {
								Dungeon.level.drop( steak, hero.pos ).sprite.drop();
							}
						}
						Heap.burnFX( hero.pos );
					}
				}

			} else {
				target.damage( dmgInfo );
			}

			if (target instanceof Thief && ((Thief) target).item != null) {

				Item item = ((Thief) target).item;

				if (burnsToAsh(item)) {
					target.sprite.emitter().burst( ElmoParticle.FACTORY, 6 );
					((Thief)target).item = null;
				} else if (item instanceof MysteryMeat) {
					target.sprite.emitter().burst( ElmoParticle.FACTORY, 6 );
					((Thief)target).item = new ChargrilledMeat();
				}

			}

		} else {

			detach();
		}
		
		if (Dungeon.level.flamable[target.pos] && Blob.volumeAt(target.pos, Fire.class) == 0) {
			GameScene.add( Blob.seed( target.pos, 4, Fire.class ) );
		}
		
		spend( TICK );
		left -= TICK;
		
		if (left <= 0 ||
			(Dungeon.level.water[target.pos] && !target.flying && !MoonlightPainter.keepsBurning(target))) {
			
			detach();
		}
		
		return true;
	}
	
	public void reignite( Char ch ) {
		reignite( ch, DURATION );
	}

	public void reigniteFrom(Char ch, Char attacker) {
		reignite(ch, DURATION, java.util.Collections.singletonList(attacker));
	}

	public void reignite( Char ch, float duration ) {
		reignite( ch, duration, null );
	}

	/** reignite 并携带一条伤害来源链（点燃者、点燃来源等）。 */
	public void reignite( Char ch, float duration, List<?> chain ) {
		reignite(ch, duration, chain, false);
	}

	/** 按抗性结算后只补足不足的回合，保留较长燃烧的来源。 */
	public void reigniteAtLeast(Char ch, float duration, Char attacker) {
		reignite(ch, duration, java.util.Collections.singletonList(attacker), true);
	}

	private void reignite(Char ch, float duration, List<?> chain, boolean extendOnly) {
		if (ch.isImmune(Burning.class)){
			//TODO this only works for the hero, not others who can have brimstone+arcana effect
			// e.g. prismatic image, shadow clone
			if (ch instanceof Hero
					&& ((Hero) ch).belongings.armor() != null
					&& ((Hero) ch).belongings.armor().hasGlyph(Brimstone.class, ch)){
				//generate avg of 1 shield per turn per 50% boost, to a max of 4x boost
				float shieldChance = 2*(RingOfArcana.enchantPowerMultiplier(ch)*ch.talentProc() - 1f);
				int shieldCap = Math.round(shieldChance*4f);
				int shieldGain = (int)shieldChance;
				if (Random.Float() < shieldChance%1) shieldGain++;
				if (shieldCap > 0 && shieldGain > 0){
					Barrier barrier = Buff.affect(ch, Barrier.class);
					if (barrier.shielding() < shieldCap){
						barrier.incShield(1);
					}
				}
			}
		}

		//沼泽诅咒：被引燃的持续时间随护甲等级减少（基础减半，每级多减10%），+5时完全免疫点燃
		if (ch instanceof Hero) {
			Armor worn = ((Hero) ch).belongings.armor();
			if (worn != null && worn.hasGlyph(Swamp.class, ch)) {
				int swampLvl = Math.max(0, worn.procLvl());
				if (swampLvl >= 5) {
					// 同时免疫燃烧时 affect 返回的实例没有附着目标。
					if (target != null) detach();
					return;
				}
				duration *= (1f - (0.5f + 0.1f * swampLvl));
			}
		}

		if (extendOnly && duration <= left) return;
		// 地面火焰刷新同一次燃烧时没有新的施加者。
		if (chain != null) {
			setCauseChain(chain);
			Object origin = chain.isEmpty() ? null : chain.get(0);
			// 施加者可能在重载前已经死亡，死因文案不依赖其仍在本层。
			fireSource = origin instanceof Phoenix || origin instanceof FireCrystalFlower ? origin.getClass() : null;
		}
		left = duration;
	}

	/** 剩余引燃将持续造成的总火焰伤害（供"烧焦"等法术立即结算）。 */
	public int remainingDamage() {
		int turns = Math.max(1, (int) Math.ceil(left));
		int total = 0;
		for (int i = 0; i < turns; i++) {
			total += burnDamage();
		}
		return total;
	}
	
	@Override
	public String icon() {
		return BuffIndicator.FIRE;
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, (DURATION - left) / DURATION);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString((int)left);
	}

	@Override
	public void fx(boolean on) {
		if (on) target.sprite.add(CharSprite.State.BURNING);
		else target.sprite.remove(CharSprite.State.BURNING);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", dispTurns(left));
	}

	@Override
	public void onDeath() {
		
		Badges.validateDeathFromFire();
		
		Dungeon.fail( this );
		GLog.n(fireSource == null ? Messages.get(this, "ondeath") : Messages.get(fireSource, "kill"));
	}
}
