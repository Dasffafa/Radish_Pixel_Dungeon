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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.custom.messages.M;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.RatKingsGift;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RatKingSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnakeSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.utils.Holiday;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndQuest;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;

public class RatKing extends NPC {

	{
		spriteClass = RatKingSprite.class;

		state = SLEEPING;
	}

	private boolean atCourt;

	public boolean atCourt() {
		return atCourt;
	}

	public void waitAtCourt() {
		atCourt = true;
		state = PASSIVE;
		properties.add(Property.IMMOVABLE);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (atCourt) bundle.put("at_court", true);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.getBoolean("at_court")) waitAtCourt();
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return INFINITE_EVASION;
	}

	@Override
	public float speed() {
		return 2f;
	}

	@Override
	protected Char chooseEnemy() {
		return null;
	}

	@Override
	public void damage( DamageInfo info ) {
		//do nothing
	}

	@Override
	public boolean add( Buff buff ) {
		return false;
	}

	@Override
	public boolean reset() {
		return true;
	}

	//***This functionality is for when rat king may be summoned by a distortion trap

	@Override
	protected void onAdd() {
		super.onAdd();
		if (firstAdded && !atCourt && Dungeon.ruleDepth() != 5){
			yell(Messages.get(this, "confused"));
		}
	}

	@Override
	public Notes.Landmark landmark() {
		return Dungeon.ruleDepth() == 5 ? Notes.Landmark.RAT_KING : null;
	}

	@Override
	protected boolean act() {
		if (atCourt) {
			throwItems();
			spend(TICK);
			return true;
		}
		if (Dungeon.ruleDepth() < 5){
			if (pos == Dungeon.level.exit()){
				destroy();
				sprite.killAndErase();
			} else {
				target = Dungeon.level.exit();
			}
		} else if (Dungeon.ruleDepth() > 5){
			if (pos == Dungeon.level.entrance()){
				destroy();
				sprite.killAndErase();
			} else {
				target = Dungeon.level.entrance();
			}
		}
		return super.act();
	}

	//***

	@Override
	public boolean interact(Char c) {
		sprite.turnTo( pos, c.pos );

		if (c != Dungeon.hero){
			return super.interact(c);
		}

		KingsCrown crown = Dungeon.hero.belongings.getItem(KingsCrown.class);
		if (atCourt && crown == null && Dungeon.level instanceof CityBossLevel && ((CityBossLevel) Dungeon.level).awaitingKing()) {
			offerGift(Dungeon.hero);
			return true;
		}
		if (state == SLEEPING) {
			notice();
			yell( Messages.get(this, "not_sleeping") );
			state = WANDERING;
		} else if (crown != null){
			boolean sale = Dungeon.hero.powerOfImp;
			if (!sale && Dungeon.hero.belongings.armor() == null) {
				yell(Messages.get(RatKing.class, "crown_clothes"));
			} else if (!sale && Dungeon.hero.heroClass == HeroClasses.RECTOR) {
				yell(Messages.get(RatKing.class, "no_skills"));
			} else {
				if (!sale) Badges.validateRatmogrify();
				Game.runOnRenderThread(() -> {
					String yes = Messages.get(RatKing.class, "crown_yes");
					String no = Messages.get(RatKing.class, "crown_no");
					GameScene.show(new WndOptions(sprite(), Messages.titleCase(name()),
							Messages.get(RatKing.class, sale ? "crown_sale" : "crown_desc"),
							sale ? new String[]{yes, no} : new String[]{yes, Messages.get(RatKing.class, "crown_info"), no}) {
						@Override
						protected void onSelect(int index) {
							if (index == 0) {
								if (sale) {
									if (crown.detach(Dungeon.hero.belongings.backpack) == null) return;
									Dungeon.level.drop(new Gold(10000), Dungeon.hero.pos);
									yell(Messages.get(RatKing.class, "crown_gold"));
								} else {
									crown.upgradeArmor(Dungeon.hero, Dungeon.hero.belongings.armor(), new Ratmogrify());
									yell(Messages.get(RatKing.class, "crown_thankyou"));
								}
								if (sprite instanceof RatKingSprite) {
									((RatKingSprite) sprite).resetAnims();
								} else if (sprite instanceof SnakeSprite) {
									((SnakeSprite) sprite).resetAnims();
								}
							} else if (!sale && index == 1) {
								GameScene.show(new WndInfoArmorAbility(Dungeon.hero.heroClass, new Ratmogrify()));
							} else {
								yell(Messages.get(RatKing.class, "crown_fine"));
							}
						}
					});
				});
			}
		} else if (Dungeon.hero.armorAbility instanceof Ratmogrify) {
			yell( Messages.get(RatKing.class, "crown_after") );
		} else {
			yell( Messages.get(this, "what_is_it") );
		}
		return true;
	}

	private void offerGift(Hero hero) {
		String line = "reminder";
		if (!Statistics.ratKingGiftClaimed) {
			RatKingsGift gift = new RatKingsGift();
			if (gift.collect(hero.belongings.backpack)) {
				Statistics.ratKingGiftClaimed = true;
				line = "gift";
				GameScene.pickUp(gift, pos);
				Bomb bombs = new Bomb();
				bombs.quantity(2);
				if (!bombs.collect(hero.belongings.backpack)) {
					Dungeon.level.drop(bombs, hero.pos).sprite.drop(pos);
					line = "gift_floor";
				}
			} else {
				line = "full";
			}
		}
		String text = Messages.get(this, line);
		Game.runOnRenderThread(() -> GameScene.show(new WndQuest(this, text)));
	}

	@Override
	public String description() {
		if (Dungeon.hero != null && Dungeon.hero.armorAbility instanceof Ratmogrify){
			return Messages.get(this, "desc_crown");
		} else if (Holiday.getCurrentHoliday() == Holiday.APRIL_FOOLS){
			return Messages.get(this, "desc_birthday");
		} else if (Holiday.getCurrentHoliday() == Holiday.WINTER_HOLIDAYS){
			return Messages.get(this, "desc_winter");
		} else {
			return super.description();
		}
	}
}
