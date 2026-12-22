/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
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

package com.shatteredpixel.shatteredpixeldungeon.items.quest;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VaultTokenDoor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultBossElemental;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Wheelchair;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.quest.vault.VaultFinalRoom;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ImpSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndError;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Reflection;
import java.util.ArrayList;

public class EscapeCrystal extends Item {

	{
		image = ItemSpriteSheet.ESCAPE_CRYSTAL;

		unique = true;

		defaultAction = AC_USE;
	}

	public static final String AC_USE = "USE";

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = new ArrayList<>();
		actions.add(AC_USE);
		return actions;
	}

	@Override
	public void execute( final Hero hero, String action ) {

		super.execute(hero, action);

		if (action.equals( AC_USE )) {

			if (Dungeon.level instanceof VaultLevel){

				if (Imp.Quest.isOld()){
					leaveVault(null, 0);
					return;
				}

				int score = 0;

				if (hero.belongings.getItem(ImpStatue.class) != null){
					score = 4000;
				} else {

					score += (int) (1000 * ((VaultLevel) Dungeon.level).levelExplorePercent());

					boolean doorOpened = true;
					for (Char ch : Dungeon.level.mobs){
						if (ch instanceof VaultTokenDoor){
							doorOpened = false;
							break;
						}
					}
					if (doorOpened){
						score += 1250;
					} else {
						Item tokens = hero.belongings.getItem(DwarfToken.class);
						if (tokens != null){
							score += Math.min(1000, 100*tokens.quantity());
						}
					}

					VaultFinalRoom r = ((VaultLevel) Dungeon.level).finalRoom();
					if (r.elementalWasSummoned()){
						boolean elementalFound = false;
						for (Char ch : Dungeon.level.mobs){
							if (ch instanceof VaultBossElemental){
								elementalFound = true;
								score += (int) (750 * (1f - ch.HP/(float)ch.HT));
								break;
							}
						}
						if (!elementalFound){

							score += 750;
						}
					}

					score = (score/50)*50;

				}

				if (score < 50){
					GameScene.show(new WndTitledMessage(new ImpSprite(),
							Messages.titleCase(Messages.get(Imp.class, "name")),
							Messages.get(EscapeCrystal.class, "leaving_start")));
				} else {
					String message;

					if (score < 250)        message = Messages.get(EscapeCrystal.class, "leaving_early");

					else if (score < 500)   message = Messages.get(EscapeCrystal.class, "leaving_minimal_explored");

					else if (score < 1000)  message = Messages.get(EscapeCrystal.class, "leaving_partly_explored");

					else if (score < 2000)  message = Messages.get(EscapeCrystal.class, "leaving_mostly_explored");

					else if (score < 4000)  message = Messages.get(EscapeCrystal.class, "leaving_partial_victory");

					else                    message = Messages.get(EscapeCrystal.class, "leaving_victory");

					int finalScore = score;
					boolean selectable = false;
					if (score >= 250) {
						for (Item item : hero.belongings) {
							if (canKeep(item, score)) {
								selectable = true;
								break;
							}
						}
						if (!selectable) message += "\n\n" + Messages.get(this, "no_loot");
					}
					boolean chooseLoot = selectable;
					GameScene.show(new WndOptions(new ImpSprite(),
							Messages.titleCase(Messages.get(Imp.class, "name")),
							message,
							Messages.get(EscapeCrystal.class, "leaving_yes"),
							Messages.get(EscapeCrystal.class, "leaving_no")) {
						@Override
						protected void onSelect(int index) {
							if (index == 0) {
								if (chooseLoot) {
									GameScene.selectItem(new WndBag.ItemSelector(){

										@Override
										public String textPrompt() {
											return Messages.get(EscapeCrystal.class, "prompt");
										}

										@Override
										public boolean itemSelectable(Item item) {
											return canKeep(item, finalScore);
										}

										@Override
										public void onSelect(Item item) {
											if (item != null){

												String desc = Messages.get(EscapeCrystal.class,
														finalScore == 4000 ? "leaving_reward" : "leaving_item");

												if (item instanceof Armor && ((Armor) item).checkSeal() != null){
													desc += "\n\n" + Messages.get(EscapeCrystal.class, "leaving_seal");
												} else if (item instanceof MagesStaff){
													desc += "\n\n" + Messages.get(EscapeCrystal.class, "leaving_staff");

												} if (item.quantity() > 0 && !(item instanceof EquipableItem)){
													item = item.duplicate().quantity(1);
												}

												Item finalItem = item;
												GameScene.show(new WndOptions(
														new ItemSprite(finalItem),
														Messages.titleCase(finalItem.title()),
														desc,
														Messages.get(EscapeCrystal.class, "leaving_yes"),
														Messages.get(EscapeCrystal.class, "leaving_no")){
													@Override
													protected void onSelect(int index) {
														if (index == 0){
															leaveVault(finalItem, finalScore);
														}
														super.onSelect(index);
													}
												});

											}
										}
									});
								} else {
									leaveVault(null, finalScore);
								}
							}
						}
					});
				}

			} else {
				if (storedItems == null || !storedItems.contains(BELONGINGS)){
					GameScene.show(new WndError(Messages.get(EscapeCrystal.class, "error_start") + "\n\n" +
							Messages.get(EscapeCrystal.class, "error_no_items")));
					detachAll(hero.belongings.backpack);
				} else {
					GameScene.show(new WndError(Messages.get(EscapeCrystal.class, "error_start") + "\n\n" +
							Messages.get(EscapeCrystal.class, "error_with_items")));
				}

			}

		}

	}

	private static boolean canKeep(Item item, int finalScore) {
		if (item instanceof EscapeCrystal || item instanceof Wheelchair || item == null){
			return false;
		}

		if (finalScore < 500){
			return !item.unique && !(item instanceof EquipableItem || item instanceof Wand);

		} else if (finalScore < 4000){
			int maxLevel = 0;
			if (finalScore >= 1000) maxLevel++;
			if (finalScore >= 2000) maxLevel++;
			if (item instanceof MagesStaff){
				return ((MagesStaff) item).wandClass() != null
						&& item.level() <= maxLevel+1;
			} else if (item instanceof Armor && ((Armor) item).checkSeal() != null){
				return item.level() <= maxLevel+1;
			} else {
				return item.level() <= maxLevel && !item.unique;
			}

		} else {
			if (item instanceof MagesStaff){
				return ((MagesStaff) item).wandClass() != null;
			}
			return !item.unique;
		}
	}

	private void leaveVault( Item preserve, int score ){
		if (storedItems == null || Imp.Quest.isCompleted() || !(Dungeon.level instanceof VaultLevel)
				|| Dungeon.hero.belongings.getItem(EscapeCrystal.class) != this) return;
		Sample.INSTANCE.play(Assets.Sounds.TELEPORT);

		Dungeon.hero.live();
		Dungeon.hero.HP = Dungeon.hero.HT;

		if (preserve instanceof Armor && ((Armor) preserve).checkSeal() != null){
			BrokenSeal seal = ((Armor) preserve).checkSeal();
			Armor.Glyph attached = seal.getGlyph();
			((Armor) preserve).detachSeal(Dungeon.hero);

			if (((Armor) preserve).glyph == null && attached != null){
				((Armor) preserve).inscribe(attached);
			}
		} else if (preserve instanceof MagesStaff){
			Wand w = Reflection.newInstance(((MagesStaff) preserve).wandClass());
			w.identify(false);
			w.upgrade(preserve.level()-1);
			preserve = w;
		}

		// 雕像和选定的物品一起交由任务保管，回到小恶魔身边再决定是否履约。
		restoreHeroBelongings(Dungeon.hero, score == 4000 ? null : preserve);
		if (score == 4000) Imp.Quest.reward = preserve;
		Dungeon.hero.updateHT(false);
		Dungeon.hero.HP = Dungeon.hero.HT;
		detachAll(Dungeon.hero.belongings.backpack);
		if (!Imp.Quest.isOld()) Imp.Quest.complete(score);

		Level.beforeTransition();
		InterlevelScene.curTransition = Dungeon.level.requireTransition("vault:main-" + Imp.Quest.entranceDepth);
		InterlevelScene.mode = InterlevelScene.Mode.ASCEND;
		Game.switchScene(InterlevelScene.class);
	}

	public static String BELONGINGS = "belongings";
	public static String QUICKSLOTS = "quickslots";
	public static String GOLD       = "gold";
	public static String ENERGY     = "energy";
	private static final String CATALYST_BALANCE = "catalyst_balance";

	// 旧宝库档把主线手环收益留在英雄身上，首次读档时一并封存，防止在宝库提前兑现。
	private void storeCatalystBalance(Hero hero) {
		if (storedItems != null && !storedItems.isNull() && !storedItems.contains(CATALYST_BALANCE)) {
			storedItems.put(CATALYST_BALANCE, hero.alchemyEnergy);
			hero.alchemyEnergy = 0;
		}
	}

	public void onVaultLoad(Hero hero) {
		if (storedItems == null || storedItems.isNull()) return;
		storeCatalystBalance(hero);
		hero.belongings.recoverVaultWheelchair(storedItems.getBundle(BELONGINGS));
	}

	public void storeHeroBelongings( Hero hero ){
		storedItems = new Bundle();

		Bundle belongings = new Bundle();
		hero.belongings.storeInBundle(belongings);
		storedItems.put(BELONGINGS, belongings);

		Bundle quickslots = new Bundle();
		Dungeon.quickslot.storePlaceholders(quickslots);
		storedItems.put(QUICKSLOTS, quickslots);

		storedItems.put(GOLD, Dungeon.gold);
		storedItems.put(ENERGY, Dungeon.energy);
		storeCatalystBalance(hero);

		hero.belongings.enterVault();
		updateQuickslot();
		Dungeon.gold = Dungeon.energy = 0;
	}

	public void restoreHeroBelongings( Hero hero, Item preserve ){

		if (preserve != null) {
			preserve.detachAll(hero.belongings.backpack);
		}

		Wheelchair carried = hero.heroClass == HeroClasses.MOONLIGHT ? Wheelchair.equippedOn(hero) : null;
		hero.belongings.clearForVault();

		Dungeon.quickslot.reset();
		Dungeon.quickslot.restorePlaceholders(storedItems.getBundle(QUICKSLOTS));
		updateQuickslot();

		hero.belongings.restoreVaultItems(storedItems.getBundle(BELONGINGS));
		Wheelchair restored = Wheelchair.equippedOn(hero);
		if (carried != null && restored != null) restored.keepVaultProgress(carried);

		Dungeon.gold = storedItems.getInt(GOLD);
		Dungeon.energy = storedItems.getInt(ENERGY);
		hero.alchemyEnergy = storedItems.getFloat(CATALYST_BALANCE);
		hero.settleAlchemyEnergy();

		if (preserve != null){
			if (!preserve.collect()) {

				Imp.Quest.reward = preserve;
			}
		}

		storedItems = null;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	public Bundle storedItems;

	public static String STORED_ITEMS = "stored_items";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(STORED_ITEMS, storedItems);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		storedItems = bundle.getBundle(STORED_ITEMS);
	}
}
