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

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.events.ItemUseEvent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PinCushion;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.moonlight.AshKing;
import com.shatteredpixel.shatteredpixeldungeon.challenge.SnakeBiteChallengeManager;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Muramasa;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Perfidy;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.TippedDart;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemAnimations;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Reflection;

import com.shatteredpixel.shatteredpixeldungeon.items.ClassSpecificItems;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

public class Item implements Bundlable {

	protected static final String TXT_TO_STRING_LVL		= "%s %+d";
	protected static final String TXT_TO_STRING_X		= "%s x%d";
	
	protected static final float TIME_TO_THROW		= 1.0f;
	protected static final float TIME_TO_PICK_UP	= 1.0f;
	protected static final float TIME_TO_DROP		= 1.0f;
	
	public static final String AC_DROP		= "DROP";
	public static final String AC_THROW		= "THROW";
	
	public String defaultAction;
	public boolean usesTargeting;
	public boolean curseInfusionBonus = false;

	//TODO should these be private and accessed through methods?
	public String image = ItemSpriteSheet.SOMETHING;
	public String icon;
	public String sndImageName = null; // SND atlas 中的物品名称，如果设置则使用 SND 贴图
	
	public boolean stackable = false;
	protected boolean painted;

	public final boolean isPainting() {
		return painted;
	}

	protected int quantity = 1;
	// 赎回品可能并入普通物品堆，按件记录才能只排除重复卖出的那部分。
	private int redeemed;

	public boolean dropsDownHeap = false;
	
	public int level = 0;

	public boolean levelKnown = false;
	
	public boolean cursed;
	public boolean cursedKnown;
	
	// Unique items persist through revival
	public boolean unique = false;

	// These items are preserved even if the hero's inventory is lost via unblessed ankh
	// this is largely set by the resurrection window, items can override this to always be kept
	public boolean keptThoughLostInvent = false;

	// whether an item can be included in heroes remains
	public boolean bones = false;
	
	public static final Comparator<Item> itemComparator = new Comparator<Item>() {
		@Override
		public int compare( Item lhs, Item rhs ) {
			return Generator.Category.order( lhs ) - Generator.Category.order( rhs );
		}
	};
	
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = new ArrayList<>();
		if (!painted) actions.add( AC_DROP );
		if (!painted || MagicPaper.canThrowPainting(this)) actions.add( AC_THROW );
		if (painted && MagicPaper.recoverable(hero, this) > 0) actions.add(MagicPaper.AC_ERASE);
		return actions;
	}

	public String actionName(String action, Hero hero){
		return Messages.get(this, "ac_" + action);
	}

	public final boolean doPickUp( Hero hero ) {
		return doPickUp( hero, hero.pos );
	}

	public boolean doPickUp(Hero hero, int pos) {
		if (!com.shatteredpixel.shatteredpixeldungeon.actors.hero.TalentRequirement.isValidTalentItem(hero, this)) {
			return true;
		}

		// func 4 Muramasa mania
		// DoggingDog on 20250419
		if(Dungeon.hero.buff(Muramasa.MuramasaMania.class)!=null && Dungeon.hero !=null){
			GLog.n(Messages.get(Muramasa.MuramasaMania.class,"mania"));
			return false;
		}
		//

		if (collect( hero.belongings.backpack )) {
			
			GameScene.pickUp( this, pos );
			Sample.INSTANCE.play( Assets.Sounds.ITEM );
			hero.spendAndNext( TIME_TO_PICK_UP );
			return true;
			
		} else {
			return false;
		}
	}


	public final boolean doPickUpInstantly(Hero hero){return doPickUpInstantly(hero,hero.pos);}

	public boolean doPickUpInstantly (Hero hero,int pos){

		// func 4 Muramasa mania
		// DoggingDog on 20250419
		if(Dungeon.hero.buff(Muramasa.MuramasaMania.class)!=null && Dungeon.hero !=null){
			GLog.n(Messages.get(Muramasa.MuramasaMania.class,"mania"));
			return false;
		}
		//

		if (collect( hero.belongings.backpack )) {

			GameScene.pickUp( this, pos );
			Sample.INSTANCE.play( Assets.Sounds.ITEM );
			return true;

		} else {
			return false;
		}
	}
	
	public void doDrop( Hero hero ) {
		hero.spendAndNext(TIME_TO_DROP);
		int pos = hero.pos;
		Dungeon.level.drop(detachAll(hero.belongings.backpack), pos).sprite.drop(pos);
	}

	//resets an item's properties, to ensure consistency between runs
	public void reset(){
		keptThoughLostInvent = false;
	}

	public boolean keptThroughLostInventory(){
		return keptThoughLostInvent;
	}

	public void doThrow( Hero hero ) {
		QuickSlotButton.cancel();
		GameScene.selectCell(thrower);
	}
	
	public void execute( Hero hero, String action ) {
		executeItemAction(hero, action);
	}

	// 自定义动作要区分能继续使用和被拦截（例如圆球只转了身）。
	protected final boolean executeItemAction(Hero hero, String action) {
		if (painted && (AC_DROP.equals(action)
				|| AC_THROW.equals(action) && !MagicPaper.canThrowPainting(this))) return false;

		// func 4 Muramasa mania
		// DoggingDog on 20250419
		if (hero.buff(Muramasa.MuramasaMania.class) != null) {
			GLog.n(Messages.get(Muramasa.MuramasaMania.class,"mania"));
			return false;
		}
		//

		// 薪王化身触发检测
		AshKing.IncarnationReady incarnationReady = hero.buff(AshKing.IncarnationReady.class);
		// 投掷类武器（索命弯刀等）的正常用法就是投掷，所以 AC_THROW 对它也要放行，
		// 否则这三个形态里只有靠神器/法杖的两个能触发。
		if (incarnationReady != null && !action.equals(AC_DROP)
				&& (!action.equals(AC_THROW) || this instanceof MissileWeapon)) {
			String itemType = null;
			if (this instanceof Artifact) itemType = "Artifact";
			else if (this instanceof Wand) itemType = "Wand";
			else if (this instanceof MissileWeapon) itemType = "MissileWeapon";
			if (itemType != null && incarnationReady.tryIncarnate(hero, itemType)) {
				// 成功触发化身，继续执行物品使用
			}
		}

		GameScene.cancel();
		curUser = hero;
		curItem = this;

		// 圆球皮肤：使用物品前需旋转到默认正前方（丢弃/投掷不在此列，此处仅拦截默认使用动作）
		if (hero.isSphereSkin() && action != null && action.equals(defaultAction())) {
			if (hero.sphereRotateTo( 0f )) {
				return false;
			}
		}
		
		if (painted && MagicPaper.AC_ERASE.equals(action)) {
			MagicPaper.erase(hero, this);
		} else if (action.equals( AC_DROP )) {
			
			if (hero.belongings.backpack.contains(this) || isEquipped(hero)) {
				doDrop(hero);
			}
			
		} else if (action.equals( AC_THROW )) {
			
			if (hero.belongings.backpack.contains(this) || isEquipped(hero)) {
				doThrow(hero);
			}
			
		}
		return true;
	}

	// 快捷栏可只提供部分动作，背包菜单仍由 actions 决定。
	public Iterable<String> quickslotActions(Hero hero) {
		return actions(hero);
	}

	//can be overridden if default action is variable
	public String defaultAction(){
		return defaultAction;
	}
	
	// 先判断能否发起操作，再分派给具体物品。部分子类在调用父类后还会继续消耗物品。
	public final boolean executeFromUI(Hero hero, String action) {
		if (Muramasa.blocksAction(hero)) return false;
		if (action == null) action = defaultAction();
		if (action == null) return false;
		execute(hero, action);
		return true;
	}

	public void execute( Hero hero ) {
		String action = defaultAction();
		if (action != null) {
			execute(hero, defaultAction());
		}
	}
	
	protected void onThrow( int cell ) {
		dropThrown(cell);
	}

	protected final void dropThrown(int cell) {
		// 投到井、深渊等不会消耗原件的落点时，把画作收回，避免在地面囤积画作。
		if (painted && curUser != null && collect(curUser.belongings.backpack)) {
			GLog.w(Messages.get(MagicPaper.class, "returned"));
			return;
		}
		Heap heap = Dungeon.level.drop( this, cell );
		if (!heap.isEmpty()) {
			heap.sprite.drop( cell );
		}
	}
	
	//takes two items and merges them (if possible)
	public Item merge( Item other ){
		if (isSimilar( other )){
			redeemed = Math.min(redeemed, quantity) + Math.min(other.redeemed, other.quantity);
			other.redeemed = 0;
			quantity += other.quantity;
			other.quantity = 0;
		}
		return this;
	}
	
	public boolean collect( Bag container ) {

		if (quantity <= 0){
			return true;
		}

		if (painted && container.owner instanceof Hero && MagicPaper.hasPainting((Hero) container.owner, this)) {
			return false;
		}

		ArrayList<Item> items = container.items;

		if (items.contains( this )) {
			return true;
		}

		for (Item item:items) {
			if (item instanceof Bag && ((Bag)item).canHold( this )) {
				if (collect( (Bag)item )){
					return true;
				}
			}
		}

		if (!container.canHold(this)){
			return false;
		}
		
		if (stackable) {
			for (Item item:items) {
				if (isSimilar( item )) {
					item.merge( this );
					item.updateQuickslot();
					if (hero != null && hero.isAlive()) {
						Badges.validateItemLevelAquired( this );
						Talent.onItemCollected(hero, item);
						if (isIdentified()) Catalog.setSeen(getClass());
					}
					if (TippedDart.lostDarts > 0){
						Dart d = new Dart();
						d.quantity(TippedDart.lostDarts);
						TippedDart.lostDarts = 0;
						if (!d.collect()){
							//have to handle this in an actor as we can't manipulate the heap during pickup
							Actor.add(new Actor() {
								{ actPriority = VFX_PRIO; }
								@Override
								protected boolean act() {
									Dungeon.level.drop(d, hero.pos).sprite.drop();
									Actor.remove(this);
									return true;
								}
							});
						}
					}
					return true;
				}
			}
		}

		if (hero != null && hero.isAlive()) {
			Badges.validateItemLevelAquired( this );
			Talent.onItemCollected( hero, this );
			if (isIdentified()) Catalog.setSeen(getClass());
		}

		items.add( this );
		Dungeon.quickslot.replacePlaceholder(this);
		Collections.sort( items, itemComparator );
		updateQuickslot();
		return true;

	}
	
	public boolean collect() {
		return collect( hero.belongings.backpack );
	}
	
	//returns a new item if the split was sucessful and there are now 2 items, otherwise null
	public Item split( int amount ){
		if (amount <= 0 || amount >= quantity()) {
			return null;
		} else {
			//pssh, who needs copy constructors?
			Item split = Reflection.newInstance(getClass());
			
			if (split == null){
				return null;
			}
			
			Bundle copy = new Bundle();
			this.storeInBundle(copy);
			split.restoreFromBundle(copy);
			split.quantity(amount);
			// 单件出售优先取回购品，避免反复买卖同一件时刷取回血。
			split.redeemed = Math.min(amount, redeemed);
			redeemed = Math.min(redeemed, quantity) - split.redeemed;
			quantity -= amount;
			
			return split;
		}
	}

	public Item duplicate(){
		Item dupe = Reflection.newInstance(getClass());
		if (dupe == null){
			return null;
		}
		Bundle copy = new Bundle();
		this.storeInBundle(copy);
		dupe.restoreFromBundle(copy);
		return dupe;
	}
	
	// 主动用掉一件物品才通知监听器，整理背包、交易、炼金与单纯丢弃仍走 detach。
	protected final void consumeOne(Hero hero) {
		Item used = detach(hero.belongings.backpack);
		if (used != null) ItemUseEvent.consumed(hero, used);
	}

	public final Item detach( Bag container ) {
		
		if (quantity <= 0) {
			
			return null;
			
		} else
		if (quantity == 1) {

			if (stackable){
				Dungeon.quickslot.convertToPlaceholder(this);
			}

			return detachAll( container );
			
		} else {
			
			
			Item detached = split(1);
			updateQuickslot();
			if (detached != null) detached.onDetach( );
			return detached;
			
		}
	}
	
	public final Item detachAll( Bag container ) {
		Dungeon.quickslot.clearItem( this );

		for (Item item : container.items) {
			if (item == this) {
				container.items.remove(this);
				item.onDetach();
				container.grabItems(); //try to put more items into the bag as it now has free space
				updateQuickslot();
				return this;
			} else if (item instanceof Bag) {
				Bag bag = (Bag)item;
				if (bag.contains( this )) {
					return detachAll( bag );
				}
			}
		}

		updateQuickslot();
		return this;
	}
	
	public boolean isSimilar( Item item ) {
		return getClass() == item.getClass() && painted == item.painted;
	}

	protected void onDetach(){}

	//returns the true level of the item, ignoring all modifiers aside from upgrades
	public final int trueLevel(){
		return level;
	}

	//returns the persistant level of the item, only affected by modifiers which are persistent (e.g. curse infusion)
	public int level(){
		return level;
	}

	//returns the level of the item, after it may have been modified by temporary boosts/reductions
	//note that not all item properties should care about buffs/debuffs! (e.g. str requirement)
	public int buffedLvl(){

//		// DoggingDog on 20250818
//		if (hero != null && hero.buff( Degrade.class ) != null
//				&& (isEquipped( hero ) || hero.belongings.contains( this )) && hero.hasTalent(Talent.GIFT)) {
//			if(hero.buff(Bless.class)!= null)
//				return Math.max(hero.pointsInTalent(Talent.GIFT)+3,Degrade.reduceLevel(level()));
//			return Math.max(hero.pointsInTalent(Talent.GIFT)+1,Degrade.reduceLevel(level()));
//		}
//		else if(hero.hasTalent(Talent.GIFT)){
//			if(hero.buff(Bless.class)!= null)
//				return Math.max(hero.pointsInTalent(Talent.GIFT)+3,Degrade.reduceLevel(level()));
//			return Math.max(hero.pointsInTalent(Talent.GIFT)+1,level());
//		}
//		//

		//only the hero can be affected by Degradation
		if (hero != null && hero.buff( Degrade.class ) != null
				&& (isEquipped( hero ) || hero.belongings.contains( this ))) {
			return Degrade.reduceLevel(level());
		} else {
			return level();
		}
	}

	public void level( int value ){
		level = value;

		updateQuickslot();
	}
	
	public Item upgrade() {
		
		this.level++;

		updateQuickslot();
		
		return this;
	}
	
	final public Item upgrade( int n ) {
		for (int i=0; i < n; i++) {
			upgrade();
		}
		
		return this;
	}
	
	public Item degrade() {
		
		this.level--;
		
		return this;
	}
	
	final public Item degrade( int n ) {
		for (int i=0; i < n; i++) {
			degrade();
		}
		
		return this;
	}
	
	public int visiblyUpgraded() {
		return levelKnown ? level() : 0;
	}

	public int buffedVisiblyUpgraded() {
		return levelKnown ? buffedLvl() : 0;
	}
	
	public boolean visiblyCursed() {
		return cursed && cursedKnown;
	}
	
	public boolean isUpgradable() {
		return true;
	}
	
	public boolean isIdentified() {
		return levelKnown && cursedKnown;
	}
	
	public boolean isEquipped( Hero hero ) {
		return false;
	}

	public final Item identify(){
		return identify(true);
	}

	public Item identify( boolean byHero ) {

		if (byHero && hero != null && hero.isAlive()){
			Catalog.setSeen(getClass());
			if (!isIdentified()) Talent.onItemIdentified(hero, this);
		}

		levelKnown = true;
		cursedKnown = true;
		Item.updateQuickslot();
		
		return this;
	}
	
	public void onHeroGainExp( float levelPercent, Hero hero ){
		//do nothing by default
	}
	
	public static void evoke( Hero hero ) {
		hero.sprite.emitter().burst( Speck.factory( Speck.EVOKE ), 5 );
	}

	public String title() {

		String name = painted ? Messages.get(MagicPaper.class, "title", name()) : name();

		if (visiblyUpgraded() != 0)
			name = Messages.format( TXT_TO_STRING_LVL, name, visiblyUpgraded()  );

		if (quantity > 1)
			name = Messages.format( TXT_TO_STRING_X, name, quantity );

		return name;

	}
	
	public String name() {
		return trueName();
	}
	
	public String trueName() {
		return Messages.get(this, "name");
	}
	
	public String image() {
		if (SnakeBiteChallengeManager.shouldReplaceItemSprite(this)) {
			return com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.SNAKE_BITE;
		}
		return image;
	}

	/** 物品的动画集声明；返回null表示无动画，展示时走静态贴图 */
	public ItemAnimations animations() {
		return null;
	}

	public ItemSprite.Glowing glowing() {
		return null;
	}

	// Snake Bite challenge: hide item type icon (right top corner)
	// Skip if hero is dead (for rankings/death screen)
	// Test mode items should always show their original icons
	public String icon() {
		if (SnakeBiteChallengeManager.shouldReplaceItemSprite(this)
				&& !(this instanceof com.shatteredpixel.shatteredpixeldungeon.custom.testmode.TestItem)) {
			return null;
		}
		return icon;
	}

	public HeroClass classSpecificOwner() {
		return ClassSpecificItems.ownerOf(this);
	}

	public boolean isClassSpecific() {
		return classSpecificOwner() != null;
	}

	public Emitter emitter() { return null; }

	public String info() {

		if (hero != null) {
			Notes.CustomRecord note;
			if (this instanceof EquipableItem) {
				note = Notes.findCustomRecord(((EquipableItem) this).customNoteID);
			} else {
				note = Notes.findCustomRecord(getClass());
			}
			if (note != null){
				return Messages.get(this, "custom_note", note.title()) + "\n\n" + desc();
			}
		}
		return desc();
	}


	public final String displayInfo() {
		if (SnakeBiteChallengeManager.shouldReplaceItemText(this)) {
			return Messages.getSnakeBiteItemDescription();
		}
		String info = info();
		if (painted) {
			int sheets = MagicPaper.recoverable(hero, this);
			String note = sheets > 0 ? Messages.get(MagicPaper.class, "erase_note", sheets)
					: Messages.get(MagicPaper.class, "note");
			info = note + "\n\n" + info;
		}
		HeroClass owner = classSpecificOwner();
		return owner == null ? info : Messages.get(Item.class, "class_specific", info, owner.title());
	}

	public final String displayDesc() {
		if (SnakeBiteChallengeManager.shouldReplaceItemText(this)) {
			return Messages.getSnakeBiteItemDescription();
		}
		return desc();
	}

	public String desc() {
		return Messages.get(this, "desc");
	}
	
	public void markRedeemed() {
		redeemed = quantity;
	}

	public boolean hasUnredeemedUnits() {
		return quantity > redeemed;
	}

	public int quantity() {
		return quantity;
	}
	
	public Item quantity( int value ) {
		quantity = value;
		redeemed = Math.min(redeemed, Math.max(0, value));
		return this;
	}

	//item's value in gold coins
	public int value() {
		return 0;
	}

	//item's value in energy crystals
	public int energyVal() {
		return 0;
	}
	
	public Item virtual(){
		Item item = Reflection.newInstance(getClass());
		if (item == null) return null;
		
		item.quantity = 0;
		item.painted = painted;
		item.level = level;
		return item;
	}
	
	public Item random() {
		return this;
	}
	
	public String status() {
		if (painted && quantity == 1) return Messages.get(MagicPaper.class, "mark");
		return quantity != 1 ? Integer.toString( quantity ) : null;
	}

	public static void updateQuickslot() {
		GameScene.updateItemDisplays = true;
	}
	
	private static final String PAINTED = "painted";
	private static final String REDEEMED = "redeemed_units";
	private static final String QUANTITY		= "quantity";
	private static final String LEVEL			= "level";
	private static final String LEVEL_KNOWN		= "levelKnown";
	private static final String CURSED			= "cursed";
	private static final String CURSED_KNOWN	= "cursedKnown";
	private static final String QUICKSLOT		= "quickslotpos";
	private static final String QUICK_BINDINGS = "quickslot_bindings";
	private static final String KEPT_LOST       = "kept_lost";
	
	@Override
	public void storeInBundle( Bundle bundle ) {
		bundle.put( QUANTITY, quantity );
		if (painted) bundle.put(PAINTED, true);
		if (redeemed > 0) bundle.put(REDEEMED, redeemed);
		bundle.put( LEVEL, level );
		bundle.put( LEVEL_KNOWN, levelKnown );
		bundle.put( CURSED, cursed );
		bundle.put( CURSED_KNOWN, cursedKnown );
		Bundle bindings = quantity > 0 ? Dungeon.quickslot.bindingsFor(this) : null;
		if (bindings != null) {
			bundle.put(QUICK_BINDINGS, bindings);
			bundle.put(QUICKSLOT, Dungeon.quickslot.getSlot(this));
		}
		bundle.put( KEPT_LOST, keptThoughLostInvent );
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		quantity	= bundle.getInt( QUANTITY );
		painted = bundle.getBoolean(PAINTED);
		if (painted) bones = false;
		redeemed = Math.min(quantity, bundle.getInt(REDEEMED));
		levelKnown	= bundle.getBoolean( LEVEL_KNOWN );
		cursedKnown	= bundle.getBoolean( CURSED_KNOWN );
		
		int level = bundle.getInt( LEVEL );
		if (level > 0) {
			upgrade( level );
		} else if (level < 0) {
			degrade( -level );
		}
		
		cursed	= bundle.getBoolean( CURSED );

		//only want to populate slot on first load.
		if (hero == null || Belongings.restoringVaultItems()) {
			if (bundle.contains(QUICK_BINDINGS)) {
				Dungeon.quickslot.restoreBindings(this, bundle.getBundle(QUICK_BINDINGS));
			} else if (bundle.contains(QUICKSLOT)) {
				Dungeon.quickslot.setSlot(bundle.getInt(QUICKSLOT), this);
			}
		}

		keptThoughLostInvent = bundle.getBoolean( KEPT_LOST );
	}

	public int targetingPos( Hero user, int dst ){
		return throwPos( user, dst );
	}

	public int throwPos( Hero user, int dst){
		return new Ballistica( user.pos, dst, Ballistica.PROJECTILE ).collisionPos;
	}



	public void throwSound(){
		Sample.INSTANCE.play(Assets.Sounds.MISS, 0.6f, 0.6f, 1.5f);
	}
	
	public void cast( final Hero user, final int dst ) {
		
		final int cell = throwPos( user, dst );
		if (throwReadyModification( user, cell )) {
			return;
		}

		user.sprite.zap( cell );
		user.busy();

		Char enemy = Actor.findChar(cell);
		QuickSlotButton.target(enemy);
		boolean rapid = rapidThrow(user, enemy);
		float delay = castDelay(user, dst);
		// 按格子飞行时要在落地后重查目标，视野外的敌人同样能触发投掷天赋。
		boolean tracking = enemy != null && enemy.sprite != null && enemy.sprite.visible;
		launchThrow(user, cell, enemy, () -> applyThrowTalents(user,
				tracking ? enemy : Actor.findChar(cell), delay, rapid));
	}

	// 只处理飞行和落点。奇械师的武器链要等所有投武落地后再统一结算回合。
	protected void launchThrow(Hero user, int cell, Char enemy, Callback landed) {
		throwSound();
		MissileWeapon.SplitShot splitShot = this instanceof MissileWeapon
				? ((MissileWeapon) this).launchSplitProjectiles(user, cell) : null;
		Callback impact = () -> {
			curUser = user;
			Item item = detach(user.belongings.backpack);
			if (item instanceof MissileWeapon) ((MissileWeapon) item).bindSplitShot(splitShot);
			if (item != null) item.onThrow(cell);
			if (item instanceof MissileWeapon) ((MissileWeapon) item).finishPendingSplitShot();
			landed.call();
		};
		MissileSprite missile = (MissileSprite) user.sprite.parent.recycle(MissileSprite.class);
		if (enemy != null && enemy.sprite != null && enemy.sprite.visible) {
			missile.reset(user.sprite, enemy.sprite, this, impact);
		} else {
			missile.reset(user.sprite, cell, this, impact);
		}
	}

	/**
	 * 飞弹落地后的天赋结算与回合推进：即兴投掷（致盲）、硬牌（麻痹）、
	 * 左弓连射（不消耗回合）、手起刀落（缩短耗时）。
	 * 「追着敌人精灵」与「按格子落点」两条分支共用 —— 视野外的敌人没有可见精灵，
	 * 走的是落点分支，原来只有看得见的分支结算，导致即兴投掷对视野外的目标不生效。
	 */
	private void applyThrowTalents( Hero user, Char enemy, float delay, boolean rapid ) {
		if (user.hasTalent(Talent.IMPROVISED_PROJECTILES)
				&& !(this instanceof MissileWeapon)
				&& user.buff(Talent.ImprovisedProjectileCooldown.class) == null){
			if (enemy != null && enemy.alignment != user.alignment){
				Sample.INSTANCE.play(Assets.Sounds.HIT);
				Buff.affect(enemy, Blindness.class, 1f + user.pointsInTalent(Talent.IMPROVISED_PROJECTILES));
				Buff.affect(user, Talent.ImprovisedProjectileCooldown.class, 50f);
			}
		}
		if (user.heroClass != HeroClasses.CARDTRICKSTER
				&& user.hasTalent(Talent.RIGID_CARD)
				&& !(this instanceof MissileWeapon)
				&& enemy != null && enemy.alignment != user.alignment
				&& user.buff(Talent.CardRigidCooldown.class) == null){
			int turns = user.pointsInTalent(Talent.RIGID_CARD) >= 2 ? 2 : 1;
			Buff.affect(enemy, Paralysis.class, turns);
			Buff.affect(user, Talent.CardRigidCooldown.class, 50f);
		}
		if (rapid) {
			Buff.detach(user, Talent.LethalMomentumTracker.class);
			if (user.hasTalent(Talent.DUEL_DANCE)) spendThrowTime(user, 0f);
			else user.next();
		} else {
			spendThrowTime(user, user.applyLethalMomentum(delay));
		}
	}

	protected final void spendThrowTime(Hero user, float delay) {
		if (this instanceof MissileWeapon) Talent.finishDuelDanceAction(user, delay, false);
		else user.spendAndNext(delay);
	}

	private boolean rapidThrow(Hero user, Char enemy) {
		if (!(this instanceof MissileWeapon) || enemy == null || !user.hasSubClass(HeroSubClasses.LITTLE_KNIGHT)) return false;
		int rank = user.pointsInTalent(Talent.LEFT_BOW_RAPID);
		if (rank <= 0) return false;
		PinCushion pins = enemy.buff(PinCushion.class);
		return pins != null && pins.projectileCount() >= 4 - rank;
	}

	protected boolean throwReadyModification( Hero user, int cell ) {
		Char ally = Actor.findChar( cell );
		if (!com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.Artificer
				.canReadyModify( user, ally, this )) {
			return false;
		}
		if (com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.Artificer
				.readyModify( user, ally, this )) {
			user.sprite.zap( cell );
			throwSound();
			spendThrowTime(user, castDelay(user, cell));
		}
		return true;
	}

	public void castOnlyEnemy( final Hero user, final int dst ) {

		final int cell = thrownoEnemyPos( user, dst );
		user.sprite.zap( cell );
		user.busy();

		throwSound();

		final float delay = castDelay(user, dst);

		((MissileSprite) user.sprite.parent.recycle(MissileSprite.class)).
				reset(user.sprite,
						cell,
						this,
						new Callback() {
							@Override
							public void call() {
								curUser = user;
								Item i = Item.this.detach(user.belongings.backpack);
								if (i != null) i.onThrow(cell);
								spendThrowTime(user, delay);
								addBleedingEffect(cell);
							}
						});
		Char enemy = Actor.findChar( cell );
		if (enemy != null) {
			QuickSlotButton.target(enemy);
		}
	}

	private void addBleedingEffect(int targetCell) {
		for (int n : PathFinder.NEIGHBOURS9) {
			Char enemy = Actor.findChar(targetCell + n);
			if (enemy != null) {
				if(enemy != hero){
					if(enemy.alignment == Char.Alignment.ENEMY) {
						Buff.affect(enemy, Bleeding.class).inflict(Perfidy.initialBleeding(), null, hero);
					}
				}
			}
		}
	}

	public int thrownoEnemyPos( Hero user, int dst){
		return new Ballistica( user.pos, dst, Ballistica.STOP_TARGET ).collisionPos;
	}

	public float castDelay( Char user, int dst ){
		return TIME_TO_THROW;
	}
	
	public static Hero curUser = null;
	public static Item curItem = null;
	public static CellSelector.Listener thrower = new CellSelector.Listener() {
		@Override
		public void onSelect( Integer target ) {
			if (target != null) {
				curItem.cast( curUser, target );
			}
		}
		@Override
		public String prompt() {
			return Messages.get(Item.class, "prompt");
		}
	};


	public void getCurse(boolean extraEffect){
		cursed=cursedKnown=true;
	}

	public String special(){
		return null;
	}

	public boolean specialColorChange(){
		return false;
	}

}
