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

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CardAutoDraw;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeldCardTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VaultTokenDoor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultBossElemental;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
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

				// 旧档若连封存的轮椅也没有，月华走不出首间房，仍须允许确认空手撤离。
				boolean stranded = Wheelchair.needsWheelchair(hero) && Wheelchair.equippedOn(hero) == null;
				if (score < 50 && !stranded){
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
		if (item == null || item instanceof EscapeCrystal || item instanceof Wheelchair || item instanceof CardDrawer){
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

	public static void refreshHero(Hero hero) {
		// 进出宝库会清理临时状态，但主线存储卡必须保留自己的归底时间。
		CardEffects.CardStorage storage = hero.buff(CardEffects.CardStorage.class);
		float remaining = storage == null ? 0 : storage.cooldown();
		hero.live();
		hero.HP = hero.HT;
		if (storage != null) Buff.affect(hero, CardEffects.CardStorage.class, Math.max(0, remaining));
	}

	private void leaveVault( Item preserve, int score ){
		if (storedItems == null || Imp.Quest.isCompleted() || !(Dungeon.level instanceof VaultLevel)
				|| Dungeon.hero.belongings.getItem(EscapeCrystal.class) != this) return;
		Sample.INSTANCE.play(Assets.Sounds.TELEPORT);

		refreshHero(Dungeon.hero);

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

	// 反序列化英雄时分支尚未恢复，返程还装备时又未切回主线。以棱晶中的封存记录为准。
	private static EscapeCrystal storedCrystal(Hero hero) {
		// 遗失背包时 getItem 会隐藏棱晶，但主线牌组仍在封存中。
		for (Item item : hero.belongings) {
			if (item instanceof EscapeCrystal) {
				EscapeCrystal crystal = (EscapeCrystal) item;
				if (crystal.storedItems != null && crystal.storedItems.contains(BELONGINGS)) return crystal;
			}
		}
		return null;
	}

	public static boolean holdsBelongings(Hero hero) {
		return storedCrystal(hero) != null;
	}

	public static boolean sealsCards(Hero hero) {
		EscapeCrystal crystal = storedCrystal(hero);
		// 镜像入包和主线牌组封存都完成后，才允许修改临时牌组。
		return crystal != null && (!crystal.storedItems.contains(MIRROR_DECK)
				|| hero.belongings.getItem(CardDrawer.Mirror.class) == null);
	}

	private static final String MIRROR_DECK = "mirror_deck";

	public void openMirrorDeck(Hero hero) {
		if (storedItems == null || !storedItems.contains(BELONGINGS)) return;
		if (!storedItems.contains(MIRROR_DECK)) {
			// 只在首次拾取时组牌。主线手牌、收录的装备和空转进度均留在棱晶中。
			CardDeck original = CardDeck.getOrCreate(hero);
			storedItems.put(MIRROR_DECK, original);
			hero.cardDeck = original.mirrorDeck(hero);
		}
		HeldCardTracker.sync(hero);
	}

	// 库内天赋点照常消耗。同步永久奖励，临时操作只作用于当前牌组。
	public void applyStoredCardTalent(Talent talent, int points) {
		if (storedItems == null || !storedItems.contains(MIRROR_DECK)) return;
		CardDeck original = (CardDeck) storedItems.get(MIRROR_DECK);
		original.applyTalent(talent, points);
		storedItems.put(MIRROR_DECK, original);
	}

	public static boolean hasStoredWheelchair(Hero hero) {
		EscapeCrystal crystal = storedCrystal(hero);
		return crystal != null && Belongings.hasStoredWheelchair(crystal.storedItems.getBundle(BELONGINGS));
	}

	public static void recoverWheelchair(Hero hero) {
		if (hero.heroClass != HeroClasses.MOONLIGHT) return;
		EscapeCrystal crystal = storedCrystal(hero);
		if (crystal != null) hero.belongings.recoverVaultWheelchair(crystal.storedItems.getBundle(BELONGINGS));
	}

	public void onVaultLoad(Hero hero) {
		if (storedItems == null || storedItems.isNull()) return;
		storeCatalystBalance(hero);
		if (storedItems.contains(MIRROR_DECK)) {
			CardDeck original = (CardDeck) storedItems.get(MIRROR_DECK);
			original.migrateSpin(hero);
			storedItems.put(MIRROR_DECK, original);
		}
		recoverWheelchair(hero);
		// 旧版可能已在宝库补发抽卡器。只清理库内副本，原件与快捷键仍由棱晶保管。
		for (CardDrawer drawer : hero.belongings.getAllItems(CardDrawer.class)) {
			if (drawer instanceof CardDrawer.Mirror) continue;
			drawer.detachAll(hero.belongings.backpack);
			// 杂散可能是在库内首次点出卡牌天赋，返程要按原背包重新核对是否已发放。
			hero.talentRequirementItems.remove(CardDrawer.class.getName());
		}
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

		if (hero.buff(HeldCardTracker.class) != null) HeldCardTracker.clear(hero);
		if (hero.cardDeck != null) hero.cardDeck.pauseSpin();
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
		if (carried != null && !(carried instanceof Wheelchair.Mirror)) {
			Wheelchair restored = hero.belongings.getItem(Wheelchair.class);
			if (restored != null) restored.keepVaultProgress(carried);
		}

		Dungeon.gold = storedItems.getInt(GOLD);
		Dungeon.energy = storedItems.getInt(ENERGY);
		hero.alchemyEnergy = storedItems.getFloat(CATALYST_BALANCE);
		hero.settleAlchemyEnergy();

		if (preserve != null){
			if (!preserve.collect()) {

				Imp.Quest.reward = preserve;
			}
		}

		if (storedItems.contains(MIRROR_DECK)) {
			hero.cardDeck = (CardDeck) storedItems.get(MIRROR_DECK);
			hero.cardDeck.migrateSpin(hero);
			Buff.affect(hero, CardAutoDraw.class);
			HeldCardTracker.clear(hero);
		}
		storedItems = null;
		if (hero.cardDeck != null) hero.cardDeck.resumeSpin();
		// 镜像使用期间已到期或旧档已丢失计时的主线存储卡，在返程时补做归底。
		if (hero.buff(CardEffects.CardStorage.class) == null) CardEffects.releaseStored(hero);
		// 返程落地后核对主线原件。镜像不占首次发放额度，主线满包时也要掉在正确楼层。
		hero.pendingTalentRequirements = true;
		if (hero.cardDeck != null && hero.cardDeck.held != null) HeldCardTracker.sync(hero);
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
