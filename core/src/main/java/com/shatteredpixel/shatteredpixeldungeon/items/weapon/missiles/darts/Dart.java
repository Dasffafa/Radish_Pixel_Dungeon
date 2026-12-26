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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts;

import static com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion.SeedToPotion.types;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Crossbow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.CrossbowAmmo;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Map;

public class Dart extends CrossbowAmmo<Crossbow> {

	public Dart() {
		super(Crossbow.class);
		image = ItemSpriteSheet.DART;
		hitSound = Assets.Sounds.HIT_ARROW;
		hitSoundPitch = 1.3f;

		tier = 1;

		//infinite, even with penalties
		baseUses = 1000;
	}

	protected boolean processingChargedShot = false;
	private int chargedShotPos;
	protected void processChargedShot( Char target, int dmg ){
		Crossbow bow = launcher(Dungeon.hero);
		processingChargedShot = true;
		if (chargedShotPos != -1 && bow != null && Dungeon.hero.buff(Crossbow.ChargedShot.class) != null) {
			PathFinder.buildDistanceMap(chargedShotPos, Dungeon.level.passable, 3);
			//necessary to clone as some on-hit effects use Pathfinder
			int[] distance = PathFinder.distance.clone();
			for (Char ch : Actor.chars()){
				if (ch == target){
					Actor.add(new Actor() {
						{ actPriority = VFX_PRIO; }
						@Override
						protected boolean act() {
							if (!ch.isAlive()){
								bow.onAbilityKill(Dungeon.hero, ch);
							}
							Actor.remove(this);
							return true;
						}
					});
				} else if (distance[ch.pos] != Integer.MAX_VALUE){
					proc(Dungeon.hero, ch, dmg);
				}
			}
		}
		chargedShotPos = -1;
		processingChargedShot = false;
	}

	@Override
	protected void decrementDurability() {
		super.decrementDurability();
		if (Dungeon.hero.buff(Crossbow.ChargedShot.class) != null) {
			Dungeon.hero.buff(Crossbow.ChargedShot.class).detach();
		}
	}

	protected static final String AC_TIP = "TIP";

	protected static final String AC_POTION = "POTION";

	private static int potionLimit(Hero hero) {
		if (hero == null) return 0;
		int points = hero.pointsInTalent(Talent.MORE_DARTS);
		if (points >= 2) return 6;
		// 旧存档里的药镖专家也能用一瓶药剂涂四枚飞镖。
		return points > 0 || hero.hasTalent(Talent.MEDART_SPECIALIST) ? 4 : 0;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_TIP );

		if (potionLimit(hero) > 0) {
			actions.add( AC_POTION );
		}

		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {
		boolean tipping = AC_TIP.equals(action) || AC_POTION.equals(action);
		if (tipping && (!hero.belongings.contains(this) || !actions(hero).contains(action))) return;
		super.execute(hero, action);
		if (tipping && curUser == hero && curItem == this) {
			GameScene.selectItem(new TipSelector(hero, AC_POTION.equals(action)));
		}
	}

	@Override
	public int min(int lvl) {
		Crossbow bow = damageLauncher();
		return bow == null ? 1 + lvl : 4 + launcherLevel(bow) + lvl;
	}

	@Override
	public int max(int lvl) {
		Crossbow bow = damageLauncher();
		return bow == null ? 2 + 2 * lvl : 12 + 3 * launcherLevel(bow) + 2 * lvl;
	}

	@Override
	public Weapon enchantmentSource(Char shooter) {
		Crossbow bow = launcher(shooter);
		return enchantment == null && bow != null ? bow : this;
	}

	public boolean crossbowHasEnchant(Char owner) {
		Crossbow bow = launcher(owner);
		return bow != null && bow.enchantment != null && owner.buff(MagicImmune.class) == null;
	}

	@Override
	public boolean hasEnchant(Class<? extends Enchantment> type, Char owner) {
		Crossbow bow = launcher(owner);
		return (bow != null && bow.hasEnchant(type, owner)) || super.hasEnchant(type, owner);
	}

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		Crossbow bow = launcher(attacker);
		if (bow != null) damage = bow.proc(attacker, defender, damage);
		return super.proc(attacker, defender, damage);
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public int value() {
		return super.value()/2; //half normal value
	}

	private class TipSelector extends WndBag.ItemSelector {
		private final Hero owner;
		private final boolean potion;

		TipSelector(Hero owner, boolean potion) {
			this.owner = owner;
			this.potion = potion;
		}

		@Override
		public String textPrompt() {
			return Messages.get(Dart.class, potion ? "pot_prompt" : "prompt");
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return potion ? PotionBandolier.class : VelvetPouch.class;
		}

		private Class<? extends TippedDart> resultType(Item item) {
			if (!potion) {
				return item instanceof Plant.Seed ? TippedDart.types.get(item.getClass()) : null;
			}
			// 确认窗会预览药效。只接受已鉴定且有对应涂药飞镖的普通药剂。
			if (!(item instanceof Potion) || !item.isIdentified()) return null;
			for (Map.Entry<Class<? extends Plant.Seed>, Class<? extends Potion>> entry : types.entrySet()) {
				if (entry.getValue() == item.getClass()) return TippedDart.types.get(entry.getKey());
			}
			return null;
		}

		@Override
		public boolean itemSelectable(Item item) {
			return resultType(item) != null;
		}

		@Override
		public void onSelect(Item item) {
			Class<? extends TippedDart> type = resultType(item);
			if (type == null || !available(item, 1, 1)) return;

			int limit = potion ? potionLimit(owner) : 2;
			int single = Math.min(quantity(), limit);
			int all = potion ? single : Math.min(quantity(), item.quantity() * 2);
			String one = potion ? Messages.get(Dart.class, "tip_potion", single)
					: Messages.get(Dart.class, single == 1 ? "tip_one" : "tip_two");
			String cancel = Messages.get(Dart.class, "tip_cancel");
			String[] options = all > single
					? new String[]{Messages.get(Dart.class, "tip_all", all, (all + 1) / 2), one, cancel}
					: new String[]{one, cancel};

			TippedDart result = Reflection.newInstance(type);
			if (result == null) return;
			String text = potion ? Messages.get(Dart.class, "tip_pdesc", result.name(), limit)
					: Messages.get(Dart.class, "tip_desc", result.name());
			GameScene.show(new WndOptions(new ItemSprite(item),
					Messages.titleCase(item.isPainting() ? item.title() : item.name()),
					text + "\n\n" + result.desc(), options) {
				private boolean handled;

				@Override
				protected void onSelect(int index) {
					if (handled) return;
					handled = true;
					if (index < 0 || index >= options.length - 1) return;
					int count = index == 0 ? all : single;
					int cost = potion ? 1 : (count + 1) / 2;
					if (!available(item, count, cost) || resultType(item) != type) return;

					take(item, cost);
					take(Dart.this, count);
					result.quantity(count);
					if (!result.collect()) Dungeon.level.drop(result, owner.pos).sprite.drop();

					owner.spend(1f);
					owner.busy();
					owner.sprite.operate(owner.pos);
				}
			});
		}

		// 确认前重新核对选中的两叠物品，避免其他操作改写 curItem 后扣错材料。
		private boolean available(Item item, int count, int cost) {
			return owner == Dungeon.hero && owner.isAlive()
					&& (!potion || potionLimit(owner) >= count)
					&& owner.belongings.contains(Dart.this) && quantity() >= count
					&& owner.belongings.contains(item) && item.quantity() >= cost;
		}

		private void take(Item stack, int count) {
			if (count == 1) stack.detach(owner.belongings.backpack);
			else if (count == stack.quantity()) stack.detachAll(owner.belongings.backpack);
			else {
				stack.quantity(stack.quantity() - count);
				Item.updateQuickslot();
			}
		}
	}
}
