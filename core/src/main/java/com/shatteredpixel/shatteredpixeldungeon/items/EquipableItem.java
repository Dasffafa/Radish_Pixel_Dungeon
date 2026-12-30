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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.journal.Guidebook;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Muramasa;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfKing;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.RiverCrystal;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import java.util.ArrayList;

public abstract class EquipableItem extends Item {

	// 以升级前的等级计算，升级预览与实际掷骰共用。硬化先于附魔或刻印损耗。
	// 每到 +1、+3、+6、+10……，力量需求再降低一点。负等级不额外加重。
	protected static int strengthForLevel(int base, int level) {
		return base - (int) ((Math.sqrt(8d * Math.max(0, level) + 1) - 1) / 2);
	}

	public static int upgradeLossChance(int level, boolean hardened) {
		int start = hardened ? 6 : 4;
		if (level < start) return 0;
		if (level >= start + 4) return 100;
		return 10 << (level - start);
	}

	protected boolean rollUpgradeLoss(boolean hardened) {
		int chance = upgradeLossChance(level(), hardened);
		return chance > 0 && Random.Float(10) < chance / 10f;
	}

	// 降级降低装备的实际效果，但不能临时改变力量需求。两种计算共用其余装备加成。
	protected enum LevelUse { EFFECT, STRENGTH }

	@Override
	public int buffedLvl() {
		return gearLevel(LevelUse.EFFECT);
	}

	protected int gearLevel(LevelUse use) {
		return use == LevelUse.STRENGTH ? level() : super.buffedLvl();
	}

	// 主手与护甲共用。黄金萝卜在调用前锁定等级，神赐之礼则先保底再叠加临时加成。
	protected static int effectiveGearLevel(Hero hero, int base, boolean ready, LevelUse use) {
		int gift = hero.pointsInTalent(Talent.GIFT);
		RiverCrystal crystal = hero.belongings.getItem(RiverCrystal.class);
		if (gift > 0) base = Math.max(base, gift + 1) + (Bless.activeOn(hero) ? 2 : 0);
		if (ready) base++;
		if (crystal != null) base += crystal.virtualLevel();
		return base + (use == LevelUse.STRENGTH
				? RingOfKing.strengthModifier(hero) : RingOfKing.updateMultiplier(hero));
	}

	public String customName = "";
	public int customNoteID = -1;

	public String name() {
		return this.customName.equals("") ? super.name() : this.customName;
	}

	private static final String CUSTOM_NOTE_ID = "custom_note_id";

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(CUSTOM_NOTE_ID))    customNoteID = bundle.getInt(CUSTOM_NOTE_ID);
		if (bundle.contains("customName")) {
			this.customName = bundle.getString("customName");
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (customNoteID != -1)     bundle.put(CUSTOM_NOTE_ID, customNoteID);
		if (!this.customName.equals("")) {
			bundle.put("customName", this.customName);
		}
	}

	public static final String AC_EQUIP		= "EQUIP";
	public static final String AC_UNEQUIP	= "UNEQUIP";

	{
		bones = true;
	}



	public static final String AC_READY_THROW = "READY_THROW";

	@Override
	public ArrayList<String> actions(Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( isEquipped( hero ) ? AC_UNEQUIP : AC_EQUIP );
		// 奇械师·即用改装：把背包里的武器/护甲扔给友方单位
        if (hero.hasSubClass(com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses.ARTIFICER)
				&& hero.pointsInTalent( com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.READY_MODIFICATION ) > 0
				&& !isEquipped( hero )
				&& (this instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon
					|| this instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor)) {
			actions.add( AC_READY_THROW );
		}
		return actions;
	}

	@Override
	public boolean doPickUp(Hero hero, int pos) {
		if (super.doPickUp(hero, pos)){
			if (!isIdentified() && !Document.ADVENTURERS_GUIDE.isPageRead(Document.GUIDE_IDING)){
				GLog.p(Messages.get(Guidebook.class, "hint"));
				GameScene.flashForDocument(Document.ADVENTURERS_GUIDE, Document.GUIDE_IDING);
			}
			return true;
		} else {
			return false;
		}
	}

	protected static int slotOfUnequipped = -1;

	@Override
	public void execute( Hero hero, String action ) {

		super.execute( hero, action );

		if (action.equals( AC_EQUIP )) {
			//In addition to equipping itself, item reassigns itself to the quickslot
			//This is a special case as the item is being removed from inventory, but is staying with the hero.
			Bundle bindings = Dungeon.quickslot.bindingsFor(this);
			slotOfUnequipped = -1;
			doEquip(hero);
			// 魔武士：装备被诅咒的物品时把诅咒转化为随机附魔
			if (bindings != null) {
				Dungeon.quickslot.restoreBindings(this, bindings);
				updateQuickslot();
			//if this item wasn't quickslotted, but the item it is replacing as equipped was
			//then also have the item occupy the unequipped item's quickslot
			} else if (slotOfUnequipped != -1 && defaultAction() != null) {
				Dungeon.quickslot.setSlot( slotOfUnequipped, this );
				updateQuickslot();
			}
		} else if (action.equals( AC_UNEQUIP )) {
			doUnequip( hero, true );
		} else if (action.equals( AC_READY_THROW )) {
			curUser = hero;
			curItem = this;
			com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.selectCell( readyThrowListener );
		}
	}

	// 即用改装：把本件装备扔给友方单位
	private final com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector.Listener readyThrowListener =
			new com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector.Listener() {
		@Override
		public void onSelect( Integer target ) {
			if (target == null || !Dungeon.hero.belongings.contains(EquipableItem.this)) {
				return;
			}
			com.shatteredpixel.shatteredpixeldungeon.actors.Char ally =
					com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar( target );
			if (com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.Artificer
					.readyModify( Dungeon.hero, ally, EquipableItem.this )) {
				Dungeon.hero.spendAndNext( 1f );
				Dungeon.hero.sprite.operate( Dungeon.hero.pos );
			} else {
				GLog.w( Messages.get( EquipableItem.class, "ready_mod_fail" ) );
			}
		}

		@Override
		public String prompt() {
			return Messages.get( EquipableItem.class, "ready_mod_prompt" );
		}
	};

	@Override
	public void doDrop( Hero hero ) {
		if (!isEquipped( hero ) || doUnequip( hero, false, false )) {
			super.doDrop( hero );
		}
	}

	@Override
	public void cast( final Hero user, int dst ) {

		if (isEquipped( user )) {
			if (quantity == 1 && !this.doUnequip( user, false, false )) {
				return;
			}
		}

		super.cast( user, dst );
	}

	public static void equipCursed( Hero hero ) {
		hero.sprite.emitter().burst( ShadowParticle.CURSE, 6 );
		Sample.INSTANCE.play( Assets.Sounds.CURSED );
	}

	protected float timeToEquip( Hero hero ) {
		return 1f;
	}

	public abstract boolean doEquip( Hero hero );

	public void onGain(com.shatteredpixel.shatteredpixeldungeon.actors.Char owner) { }

	public void onLoss(com.shatteredpixel.shatteredpixeldungeon.actors.Char owner) { }

	public boolean boundByCurse(Hero hero) {
		return cursed
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.MagicWarrior.canHandleCursed( hero )
				&& hero.buff(MagicImmune.class) == null
				&& (!hero.belongings.lostInventory() || keptThroughLostInventory());
	}

	private boolean beingDestroyed;

	// 销毁也要走各类装备的卸下回调。先扣时间再退还会重复计算速度，消耗的时间气泡也退不回来。
	final boolean unequipForDestruction(Hero hero) {
		if (beingDestroyed) return false;
		beingDestroyed = true;
		try {
			return doUnequip(hero, false, false);
		} finally {
			beingDestroyed = false;
		}
	}

	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {

		// func 4 Muramasa mania
		// DoggingDog on 20250419
		if(Dungeon.hero.buff(Muramasa.MuramasaMania.class)!=null && Dungeon.hero!=null){
			GLog.n(Messages.get(Muramasa.MuramasaMania.class,"mania"));
			return false;
		}
		//


		if (boundByCurse(hero)) {
			GLog.w(Messages.get(EquipableItem.class, "unequip_cursed"));
			return false;
		}

		if (single) {
			hero.spendAndNext( timeToEquip( hero ) );
		} else if (!beingDestroyed) {
			hero.spend( timeToEquip( hero ) );
		}

		slotOfUnequipped = Dungeon.quickslot.getSlot(this);

		//temporarily keep this item so it can be collected
		boolean wasKept = keptThoughLostInvent;
		keptThoughLostInvent = true;
		if (!collect || !collect( hero.belongings.backpack )) {
			onDetach();
			Dungeon.quickslot.clearItem(this);
			updateQuickslot();
			if (collect) Dungeon.level.drop( this, hero.pos ).sprite.drop();
		}
		keptThoughLostInvent = wasKept;

		return true;
	}

	final public boolean doUnequip( Hero hero, boolean collect ) {
		return doUnequip( hero, collect, true );
	}

	public void activate( Char ch ){}

}
