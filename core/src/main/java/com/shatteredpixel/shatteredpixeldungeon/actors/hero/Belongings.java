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

package com.shatteredpixel.shatteredpixeldungeon.actors.hero;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.talents.moonlight.WeaponMasteryTalent;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Masamune;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Taijutsu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.KindofMisc;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.AfterGlow;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.CloakofGreyFeather;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.CrabArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.DarkCoat;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.EnergyArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PrisonArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.RatArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Wheelchair;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Reaping;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.KillBoatSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Morello;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ArmorOutfit;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Iterator;

public class Belongings implements Iterable<Item> {

	private Hero owner;

	public static class Backpack extends Bag {
		{
			image = ItemSpriteSheet.BACKPACK;
		}
		public int capacity(){
			int cap = super.capacity();
			for (Item item : items){
				if (item instanceof Bag){
					cap++;
				}
			}
			if (Dungeon.hero != null && Dungeon.hero.belongings.secondWep != null){
				//secondary weapons still occupy an inv. slot
				cap--;
			}
			return cap;
		}
	}

	public Backpack backpack;
	
	public Belongings( Hero owner ) {
		this.owner = owner;
		
		backpack = new Backpack();
		backpack.owner = owner;
	}

	public KindOfWeapon weapon = null;
	public Armor armor = null;
	/** 次要护甲：与主要护甲并列的附加装备槽 */
	public com.shatteredpixel.shatteredpixeldungeon.items.armor.SecondaryArmor secondaryArmor = null;
	public Artifact artifact = null;
	public KindofMisc misc = null;
	public Ring ring = null;

	//used when thrown weapons temporary become the current weapon
	public KindOfWeapon thrownWeapon = null;

	// 卡片没有武器实体，命中与伏击判定不能回退到手持武器。
	public boolean attackingWithCard;

	//used to ensure that the duelist always uses the weapon she's using the ability of
	public KindOfWeapon abilityWeapon = null;

	//used by the champion subclass
	public KindOfWeapon secondWep = null;

	//*** these accessor methods are so that worn items can be affected by various effects/debuffs
	// we still want to access the raw equipped items in cases where effects should be ignored though,
	// such as when equipping something, showing an interface, or dealing with items from a dead hero

	//normally the primary equipped weapon, but can also be a thrown weapon or an ability's weapon
	public KindOfWeapon attackingWeapon(){
		if (attackingWithCard) return null;
		if (thrownWeapon != null) return thrownWeapon;
		if (abilityWeapon != null) return abilityWeapon;
		return weapon();
	}

	//we cache whether belongings are lost to avoid lots of calls to hero.buff(LostInventory.class)
	private boolean lostInvent;
	public void lostInventory( boolean val ){
		lostInvent = val;
		if (weapon instanceof Taijutsu && owner != null && owner.belongings == this) Taijutsu.refresh(owner);
		if (weapon instanceof Masamune || secondWep instanceof Masamune) Masamune.refreshBlessing(owner);
	}

	public boolean lostInventory(){
		return lostInvent;
	}

	public KindOfWeapon weapon(){
		//no point in lost invent check, if it's assigned it must be usable
		if (thrownWeapon != null) return thrownWeapon;
		return equippedWeapon();
	}

	// 变身、主副手互换和强制掉落都可能绕过普通的穿脱流程。
	public void setWeapon(KindOfWeapon next) {
		KindOfWeapon previous = weapon;
		weapon = next;
		if (owner != null && owner.belongings == this) {
			if (previous instanceof Taijutsu || next instanceof Taijutsu) Taijutsu.refresh(owner);
			if (previous instanceof Masamune || next instanceof Masamune) Masamune.refreshBlessing(owner);
			WeaponMasteryTalent.onMainHandChanged(owner);
			// 主副手可在镜像下一次行动前切换两次，换回原刀也要重新举刀。
			if (previous instanceof KillBoatSword && previous != next && owner == Dungeon.hero
					&& Dungeon.level != null && Dungeon.level.mobs != null) {
				for (Mob mob : Dungeon.level.mobs) {
					if (mob instanceof MirrorImage && mob.mobEquipment.weapon == null) mob.mobEquipment.cancelWindup();
				}
			}
		}
		if (previous instanceof Morello || next instanceof Morello) Morello.refreshWands(owner);
	}

	// 射击结算期间 weapon() 临时指向弹药，追寻等效果需要取真正的主手。
	public KindOfWeapon equippedWeapon(){
		boolean lostInvent = owner != null && owner.buff(LostInventory.class) != null;
		if (!lostInvent || (weapon != null && weapon.keptThoughLostInvent)){
			return weapon;
		} else {
			return null;
		}
	}

	public Armor armor(){
		if (!lostInventory() || (armor != null && armor.keptThroughLostInventory())){
			return armor;
		} else {
			return null;
		}
	}

	public com.shatteredpixel.shatteredpixeldungeon.items.armor.SecondaryArmor secondaryArmor(){
		if (!lostInventory() || (secondaryArmor != null && secondaryArmor.keptThroughLostInventory())){
			return secondaryArmor;
		} else {
			return null;
		}
	}

	public Artifact artifact(){
		if (!lostInventory() || (artifact != null && artifact.keptThroughLostInventory())){
			return artifact;
		} else {
			return null;
		}
	}

	public KindofMisc misc(){
		if (!lostInventory() || (misc != null && misc.keptThroughLostInventory())){
			return misc;
		} else {
			return null;
		}
	}

	public Ring ring(){
		if (!lostInventory() || (ring != null && ring.keptThroughLostInventory())){
			return ring;
		} else {
			return null;
		}
	}

	public KindOfWeapon secondWep(){
		if (!lostInventory() || (secondWep != null && secondWep.keptThroughLostInventory())){
			return secondWep;
		} else {
			return null;
		}
	}

	// ***
	
	private static final String WEAPON		= "weapon";
	private static final String ARMOR		= "armor";
	private static final String ARTIFACT   = "artifact";
	private static final String MISC       = "misc";
	private static final String RING       = "ring";

	private static final String SECOND_WEP = "second_wep";
	private static final String SECONDARY_ARMOR = "secondary_armor";

	public void storeInBundle( Bundle bundle ) {
		
		backpack.storeInBundle( bundle );
		
		bundle.put( WEAPON, weapon );
		bundle.put( ARMOR, armor );
		bundle.put( ARTIFACT, artifact );
		bundle.put( MISC, misc );
		bundle.put( RING, ring );
		bundle.put( SECOND_WEP, secondWep );
		bundle.put( SECONDARY_ARMOR, secondaryArmor );
	}
	
	public void restoreFromBundle( Bundle bundle ) {
		
		backpack.clear();
		backpack.restoreFromBundle( bundle );

		// 先读完两个袋子再收纳旧档材料。没有绒布袋或装不下的仍留在挎带中。
		VelvetPouch pouch = getItem(VelvetPouch.class);
		PotionBandolier bandolier = getItem(PotionBandolier.class);
		if (pouch != null && bandolier != null) pouch.grabItems(bandolier);
		
		weapon = (KindOfWeapon) bundle.get(WEAPON);
		if (weapon() != null)       weapon().activate(owner);
		if (owner != null && owner.belongings == this) Taijutsu.refresh(owner);
		
		armor = (Armor)bundle.get( ARMOR );
		if (armor() != null)        armor().activate( owner );

		artifact = (Artifact) bundle.get(ARTIFACT);
		if (artifact() != null)     artifact().activate(owner);

		misc = (KindofMisc) bundle.get(MISC);
		if (misc() != null)         misc().activate( owner );

		ring = (Ring) bundle.get(RING);
		if (ring() != null)         ring().activate( owner );

		secondWep = (KindOfWeapon) bundle.get(SECOND_WEP);

		if (bundle.contains(SECONDARY_ARMOR)) {
			secondaryArmor = (com.shatteredpixel.shatteredpixeldungeon.items.armor.SecondaryArmor) bundle.get(SECONDARY_ARMOR);
		}
		if (secondWep() != null)    secondWep().activate(owner);
		Masamune.refreshBlessing(owner);
		Reaping.migrate(owner);
	}

	// 宝库返程时英雄已存在，只有还原原背包的这段反序列化应重新绑定快捷栏。
	private static final ThreadLocal<Boolean> restoringVault = new ThreadLocal<>();

	public static boolean restoringVaultItems() {
		return Boolean.TRUE.equals(restoringVault.get());
	}

	public void restoreVaultItems(Bundle bundle) {
		restoringVault.set(true);
		try {
			restoreFromBundle(bundle);
			Morello.refreshWands(owner);
		} finally {
			restoringVault.remove();
		}
	}

	public void enterVault() {
		Wheelchair chair = owner.heroClass == HeroClasses.MOONLIGHT ? Wheelchair.equippedOn(owner) : null;
		boolean inMisc = chair != null && chair == misc;
		Bundle bindings = chair == null ? null : Dungeon.quickslot.bindingsFor(chair);
		Dungeon.quickslot.reset();
		clearForVault();
		if (chair != null) {
			equipVaultWheelchair(chair, inMisc);
			Dungeon.quickslot.restoreBindings(chair, bindings);
		}
	}

	private static String wheelchairSlot(Bundle stored) {
		for (String slot : new String[]{ARTIFACT, MISC}) {
			Bundle item = stored.getBundle(slot);
			if (!item.isNull() && Wheelchair.class.getName().equals(item.getString("__className"))) return slot;
		}
		return null;
	}

	public static boolean hasStoredWheelchair(Bundle stored) {
		return !stored.isNull() && (wheelchairSlot(stored) != null || Bag.storedItem(stored, Wheelchair.class) != null);
	}

	// 旧宝库档优先取回原先佩戴的轮椅，不能在读档时提前还原整套主线装备或快捷栏。
	public void recoverVaultWheelchair(Bundle stored) {
		if (owner.heroClass != HeroClasses.MOONLIGHT || stored.isNull()
				|| getItem(Wheelchair.class) != null || (artifact != null && misc != null)) return;
		String slot = wheelchairSlot(stored);
		if (slot != null) {
			equipVaultWheelchair((Wheelchair)stored.get(slot), MISC.equals(slot));
			return;
		}
		// 旧版允许站在传送阵上卸下轮椅再进门。能自行走动的月华仍保留原来的选择。
		if (!Wheelchair.needsWheelchair(owner)) return;
		Bundle packed = Bag.storedItem(stored, Wheelchair.class);
		if (packed != null) {
			Wheelchair chair = new Wheelchair();
			chair.restoreFromBundle(packed);
			equipVaultWheelchair(chair, false);
		}
	}

	private void equipVaultWheelchair(Wheelchair chair, boolean inMisc) {
		if (artifact != null || (inMisc && misc == null)) misc = chair;
		else artifact = chair;
		chair.activate(owner);
	}

	public void clearForVault() {
		Wheelchair chair = Wheelchair.equippedOn(owner);
		if (chair != null) chair.onLoss(owner);
		backpack.clear();
		setWeapon(null);
		secondWep = thrownWeapon = abilityWeapon = null;
		Masamune.refreshBlessing(owner);
		armor = null;
		secondaryArmor = null;
		artifact = null;
		misc = null;
		ring = null;
	}

	public static void preview( GamesInProgress.Info info, Bundle bundle ) {
		if (bundle.contains( ARMOR )){
			Armor armor = ((Armor)bundle.get( ARMOR ));
			// 取行规则要和 Hero.tier_for_image() 一致：本次运行里存档预览用的是那边的结果，
			// 重启游戏后才走这里，两边不一致的话同一个存档重启前后预览的小人穿着不一样
			int outfitRow = ArmorOutfit.rowFor( armor );
			if (outfitRow >= 0 && ArmorOutfit.hasOutfit( info.heroClass )){
				info.armorTier = outfitRow;
			} else if (armor instanceof ClassArmor){
				info.armorTier = 6;
			} else {
				if (armor instanceof PrisonArmor) info.armorTier=7;
				else if (armor instanceof CrabArmor) info.armorTier=8;
				else if (armor instanceof DarkCoat) info.armorTier=9;
				else if (armor instanceof AfterGlow) info.armorTier=10;
				else if (armor instanceof CloakofGreyFeather) info.armorTier=11;
				else if (armor instanceof RatArmor) info.armorTier=12;
				//原先只调用不赋值，能量胸甲在重启后的预览里一直是没穿护甲的样子
				else if (armor instanceof EnergyArmor) info.armorTier = ((EnergyArmor) armor).Energy();
				else info.armorTier = armor.tier;
			}
		} else {
			info.armorTier = 0;
		}
	}

	//ignores lost inventory debuff
	public ArrayList<Bag> getBags(){
		ArrayList<Bag> result = new ArrayList<>();

		result.add(backpack);

		for (Item i : this){
			if (i instanceof Bag){
				result.add((Bag)i);
			}
		}

		return result;
	}
	
	@SuppressWarnings("unchecked")
	public<T extends Item> T getItem( Class<T> itemClass ) {

		boolean lostInvent = lostInventory();

		for (Item item : this) {
			if (itemClass.isInstance( item )) {
				if (!lostInvent || item.keptThroughLostInventory()) {
					return (T) item;
				}
			}
		}
		
		return null;
	}

	public<T extends Item> ArrayList<T> getAllItems( Class<T> itemClass ) {
		ArrayList<T> result = new ArrayList<>();

		boolean lostInvent = lostInventory();

		for (Item item : this) {
			if (itemClass.isInstance( item )) {
				if (!lostInvent || item.keptThroughLostInventory()) {
					result.add((T) item);
				}
			}
		}

		return result;
	}
	
	public boolean contains( Item contains ){

		boolean lostInvent = lostInventory();
		
		for (Item item : this) {
			if (contains == item) {
				if (!lostInvent || item.keptThroughLostInventory()) {
					return true;
				}
			}
		}
		
		return false;
	}
	
	public Item getSimilar( Item similar ){

		boolean lostInvent = lostInventory();
		
		for (Item item : this) {
			if (similar != item && similar.isSimilar(item)) {
				if (!lostInvent || item.keptThroughLostInventory()) {
					return item;
				}
			}
		}
		
		return null;
	}
	
	public ArrayList<Item> getAllSimilar( Item similar ){
		ArrayList<Item> result = new ArrayList<>();

		boolean lostInvent = lostInventory();
		
		for (Item item : this) {
			if (item != similar && similar.isSimilar(item)) {
				if (!lostInvent || item.keptThroughLostInventory()) {
					result.add(item);
				}
			}
		}
		
		return result;
	}

	//triggers when a run ends, so ignores lost inventory effects
	public void identify() {
		for (Item item : this) {
			item.identify(false);
		}
	}
	
	public void observe() {
		if (weapon() != null) {
			weapon().identify();
			Badges.validateItemLevelAquired(weapon());
		}
		if (armor() != null) {
			armor().identify();
			Badges.validateItemLevelAquired(armor());
		}
		if (artifact() != null) {
			artifact().identify();
			Badges.validateItemLevelAquired(artifact());
		}
		if (misc() != null) {
			misc().identify();
			Badges.validateItemLevelAquired(misc());
		}
		if (ring() != null) {
			ring().identify();
			Badges.validateItemLevelAquired(ring());
		}
		if (secondWep() != null){
			secondWep().identify();
			Badges.validateItemLevelAquired(secondWep());
		}
		// 这里是逐栏写死的，后加的次要护甲栏漏了：觉察之泉鉴定全身装备时唯独不鉴定它
		if (secondaryArmor() != null){
			secondaryArmor().identify();
			Badges.validateItemLevelAquired(secondaryArmor());
		}
		for (Item item : backpack) {
			if (item instanceof EquipableItem || item instanceof Wand) {
				item.cursedKnown = true;
			}
		}
		Item.updateQuickslot();
	}
	
	public void uncurseEquipped() {
		ScrollOfRemoveCurse.uncurse( owner, armor(), weapon(), artifact(), misc(), ring(), secondWep(), secondaryArmor());
	}
	
	public Item randomUnequipped() {
		if (owner.buff(LostInventory.class) != null) return null;

		Item item = Random.element(backpack.items);
		if (item instanceof Wheelchair && ((Wheelchair)item).requiredBy(owner)) return null;
		return item;
	}
	
	public int charge( float charge ) {
		
		int count = 0;
		
		for (Wand.Charger charger : owner.buffs(Wand.Charger.class)){
			charger.gainCharge(charge);
			count++;
		}
		
		return count;
	}

	@Override
	public Iterator<Item> iterator() {
		return new ItemIterator();
	}
	
	private class ItemIterator implements Iterator<Item> {

		private int index = 0;
		
		private Iterator<Item> backpackIterator = backpack.iterator();
		
		// 次要护甲栏也要遍历到：捡回遗失的背包时靠这个遍历清掉「复活时保留」的标记，
		// 漏掉它，被选中保留的次要护甲以后每次复活都会白白多保留一件。放在最后，不改动原有各栏的顺序
		private Item[] equipped = {weapon, armor, artifact, misc, ring, secondWep, secondaryArmor};
		private int backpackIndex = equipped.length;
		private int last = -1;
		
		@Override
		public boolean hasNext() {
			
			for (int i=index; i < backpackIndex; i++) {
				if (equipped[i] != null) {
					return true;
				}
			}
			
			return backpackIterator.hasNext();
		}

		@Override
		public Item next() {
			
			while (index < backpackIndex) {
				Item item = equipped[index++];
				if (item != null) {
					last = index - 1;
					return item;
				}
			}
			
			Item item = backpackIterator.next();
			last = backpackIndex;
			return item;
		}

		@Override
		public void remove() {
			switch (last) {
			case -1:
				throw new IllegalStateException();
			case 0:
				equipped[0] = weapon = null;
					if (owner != null && owner.belongings == Belongings.this) Taijutsu.refresh(owner);
				Masamune.refreshBlessing(owner);
				break;
			case 1:
				equipped[1] = armor = null;
				break;
			case 2:
				equipped[2] = artifact = null;
				break;
			case 3:
				equipped[3] = misc = null;
				break;
			case 4:
				equipped[4] = ring = null;
				break;
			case 5:
				equipped[5] = secondWep = null;
				Masamune.refreshBlessing(owner);
				break;
			case 6:
				equipped[6] = secondaryArmor = null;
				break;
			default:
				backpackIterator.remove();
			}
			last = -1;
		}
	}
}
