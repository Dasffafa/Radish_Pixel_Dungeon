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
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.ForceField;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.talents.moonlight.SharpeningEdgeTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CancelAttackBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CancelAttackCooldown;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.KickTracker;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.effects.SnDSFX;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.JutteChampionWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Muramasa;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.Objects;

import static com.shatteredpixel.shatteredpixeldungeon.effects.SnDSFX.PlaySnDHitSoundVariant;


abstract public class KindOfWeapon extends EquipableItem {

	public static final String AC_SHARPENING_EDGE = "SHARPENING_EDGE";
	public static final String AC_CONVERT_TO_JUTTE = "CONVERT_TO_JUTTE";

	protected String hitSound = Assets.Sounds.HIT;
	protected float hitSoundPitch = 1f;

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		// 砥砺锋芒天赋：只有月华英雄且有天赋时显示，且仅对近战武器生效
		if (SharpeningEdgeTalent.canUse(hero, this) && this instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon) {
			actions.add(AC_SHARPENING_EDGE);
		}
		// 十手冠军：所有武器都可以转换为十手（但十手本身不能再转化）
        if (hero.hasSubClass(HeroSubClasses.JUTTE_CHAMPION) && !(this instanceof JutteChampionWeapon)) {
			actions.add(AC_CONVERT_TO_JUTTE);
		}
		return actions;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (Objects.equals(action, AC_SHARPENING_EDGE)) {
			return Messages.get(KindOfWeapon.class, "ac_" + action);
		}
		if (Objects.equals(action, AC_CONVERT_TO_JUTTE)) {
			return Messages.get(KindOfWeapon.class, "ac_" + action);
		}
		return super.actionName(action, hero);
	}


	@Override
	public void execute(Hero hero, String action) {
		if (action.equals(AC_SHARPENING_EDGE)) {
			usesTargeting = false;
			SharpeningEdgeTalent.showTargetSelectionWindow(hero, this);
		} else if (action.equals(AC_CONVERT_TO_JUTTE)) {
			convertToJutte(hero);
        } else if (hero.hasSubClass(HeroSubClasses.CHAMPION) && action.equals(AC_EQUIP)){
			usesTargeting = false;
			String primaryName = Messages.titleCase(hero.belongings.weapon != null ? hero.belongings.weapon.trueName() : Messages.get(KindOfWeapon.class, "empty"));
			String secondaryName = Messages.titleCase(hero.belongings.secondWep != null ? hero.belongings.secondWep.trueName() : Messages.get(KindOfWeapon.class, "empty"));
			if (primaryName.length() > 18) primaryName = primaryName.substring(0, 15) + "...";
			if (secondaryName.length() > 18) secondaryName = secondaryName.substring(0, 15) + "...";
			GameScene.show(new WndOptions(
					new ItemSprite(this),
					Messages.titleCase(name()),
					Messages.get(KindOfWeapon.class, "which_equip_msg"),
					Messages.get(KindOfWeapon.class, "which_equip_primary", primaryName),
					Messages.get(KindOfWeapon.class, "which_equip_secondary", secondaryName)
			){
				@Override
				protected void onSelect(int index) {
					super.onSelect(index);
					if (index == 0 || index == 1){
						//In addition to equipping itself, item reassigns itself to the quickslot
						//This is a special case as the item is being removed from inventory, but is staying with the hero.
						Bundle bindings = Dungeon.quickslot.bindingsFor(KindOfWeapon.this);
						slotOfUnequipped = -1;
						if (index == 0) {
							doEquip(hero);
						} else {
							equipSecondary(hero);
						}
						if (bindings != null) {
							Dungeon.quickslot.restoreBindings(KindOfWeapon.this, bindings);
							updateQuickslot();
						//if this item wasn't quickslotted, but the item it is replacing as equipped was
						//then also have the item occupy the unequipped item's quickslot
						} else if (slotOfUnequipped != -1 && defaultAction() != null) {
							Dungeon.quickslot.setSlot( slotOfUnequipped, KindOfWeapon.this );
							updateQuickslot();
						}
					}
				}
			});
		} else {
			super.execute(hero, action);
		}
	}

	@Override
	public boolean isEquipped( Hero hero ) {
		return hero != null && hero.belongings != null
				&& (hero.belongings.weapon() == this || hero.belongings.secondWep() == this);
	}

	private static boolean isSwiftEquipping = false;

	protected float timeToEquip( Hero hero ) {
		return isSwiftEquipping ? 0f : super.timeToEquip(hero);
	}

	@Override
	public boolean doEquip( Hero hero ) {

		// func 4 Muramasa mania
		// DoggingDog on 20250419
		if(Dungeon.hero.buff(Muramasa.MuramasaMania.class)!=null && Dungeon.hero!=null){
			GLog.n(Messages.get(Muramasa.MuramasaMania.class,"mania"));
			return false;
		}
		//


		isSwiftEquipping = false;
		if (hero.belongings.contains(this) && hero.hasTalent(Talent.SWIFT_EQUIP)){
			if (hero.buff(Talent.SwiftEquipCooldown.class) == null
					|| hero.buff(Talent.SwiftEquipCooldown.class).hasSecondUse()){
				isSwiftEquipping = true;
			}
		}

		if (hero.heroClass == HeroClasses.MOONLIGHT){
			if (hero.buff(Talent.SwiftEquipCooldown.class) == null){
				isSwiftEquipping = true;
			}
		}

		detachAll( hero.belongings.backpack );

		if (hero.belongings.weapon == null || hero.belongings.weapon.doUnequip( hero, true )) {

			hero.belongings.setWeapon(this);
			activate( hero );
			Talent.onItemEquipped(hero, this);
			updateQuickslot();

			// 小骑士切换武器：给予取消攻击buff
            if (hero.hasSubClass(HeroSubClasses.LITTLE_KNIGHT)) {
				// 检查冷却是否结束
				if (hero.buff(CancelAttackCooldown.class) == null) {
					Buff.affect(hero, CancelAttackBuff.class, 2f);
					Buff.affect(hero, CancelAttackCooldown.class, CancelAttackCooldown.getDuration());
					GLog.p(Messages.get("actors.hero.moonlight.cancel_attack_gained"));
				}
				// 检测踹飞技能
				KickTracker.checkKick(hero);
			}

			// 角斗士4-4 武器大师：切换武器后连击数和攻速加成
            if (hero.hasSubClass(HeroSubClasses.GLADIATOR) && hero.hasTalent(Talent.WEAPON_MASTER)) {
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo combo = hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo.class);
				if (combo != null) {
					int points = hero.pointsInTalent(Talent.WEAPON_MASTER);
					// +1/+2: 连击数3, +3/+4: 连击数4
					int comboCount = (points >= 3) ? 4 : 3;
					combo.setComboCount(comboCount);
					// 攻速加成持续时间: +1:2回合, +2/+3:3回合, +4:4回合
					int duration = (points == 1) ? 2 : (points == 4) ? 4 : 3;
					Buff.prolong(hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste.class, duration);
					GLog.p(Messages.get(Talent.class, "weapon_master_activated", comboCount, duration));
				}
			}

			cursedKnown = true;
			if (cursed) {
				equipCursed( hero );
				GLog.n( Messages.get(KindOfWeapon.class, "equip_cursed") );
			}

			hero.spendAndNext( timeToEquip(hero) );
			if (isSwiftEquipping) {
				GLog.i(Messages.get(this, "swift_equip"));
				if (hero.buff(Talent.SwiftEquipCooldown.class) == null){
					Buff.affect(hero, Talent.SwiftEquipCooldown.class, 19f)
							.secondUse = hero.pointsInTalent(Talent.SWIFT_EQUIP) == 2;
				} else if (hero.buff(Talent.SwiftEquipCooldown.class).hasSecondUse()) {
					hero.buff(Talent.SwiftEquipCooldown.class).secondUse = false;
				}
				isSwiftEquipping = false;
			}
			return true;

		} else {
			isSwiftEquipping = false;
			collect( hero.belongings.backpack );
			return false;
		}
	}

	public boolean equipSecondary( Hero hero ){

		isSwiftEquipping = false;
		if (hero.belongings.contains(this) && hero.hasTalent(Talent.SWIFT_EQUIP)){
			if (hero.buff(Talent.SwiftEquipCooldown.class) == null
					|| hero.buff(Talent.SwiftEquipCooldown.class).hasSecondUse()){
				isSwiftEquipping = true;
			}
		}

		boolean wasInInv = hero.belongings.contains(this);
		detachAll( hero.belongings.backpack );

		if (hero.belongings.secondWep == null || hero.belongings.secondWep.doUnequip( hero, true )) {

			hero.belongings.secondWep = this;
			activate( hero );
			Talent.onItemEquipped(hero, this);
			updateQuickslot();

			cursedKnown = true;
			if (cursed) {
				equipCursed( hero );
				GLog.n( Messages.get(KindOfWeapon.class, "equip_cursed") );
			}

			hero.spendAndNext( timeToEquip(hero) );
			if (isSwiftEquipping) {
				GLog.i(Messages.get(this, "swift_equip"));
				if (hero.buff(Talent.SwiftEquipCooldown.class) == null){
					Buff.affect(hero, Talent.SwiftEquipCooldown.class, 19f)
							.secondUse = hero.pointsInTalent(Talent.SWIFT_EQUIP) == 2;
				} else if (hero.buff(Talent.SwiftEquipCooldown.class).hasSecondUse()) {
					hero.buff(Talent.SwiftEquipCooldown.class).secondUse = false;
				}
				isSwiftEquipping = false;
			}
			return true;

		} else {
			isSwiftEquipping = false;
			collect( hero.belongings.backpack );
			return false;
		}
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {

		// func 4 Muramasa mania
		// DoggingDog on 20250419
		if(Dungeon.hero.buff(Muramasa.MuramasaMania.class)!=null && Dungeon.hero!=null){
			GLog.n(Messages.get(Muramasa.MuramasaMania.class,"mania"));
			return false;
		}
		//

		boolean second = hero.belongings.secondWep == this;

		if (second){
			//do this first so that the item can go to a full inventory
			hero.belongings.secondWep = null;
		}

		if (super.doUnequip( hero, collect, single )) {

			if (!second){
				Buff.detach(hero, ForceField.Momentum.class);
				hero.belongings.setWeapon(null);
			}
			return true;

		} else {

			if (second){
				hero.belongings.secondWep = this;
			}
			return false;

		}
	}

	public int min(){
		return min(buffedLvl());
	}

	public int max(){
		return max(buffedLvl());
	}

	abstract public int min(int lvl);
	abstract public int max(int lvl);

	private int rollEdge;

	public int takeRollEdge() {
		int edge = rollEdge;
		rollEdge = 0;
		return edge;
	}

	public int damageRoll( Char owner ) {
		return rollWeaponRange(min(), max());
	}

	protected final int rollWeaponRange(int low, int high) {
		return recordWeaponRoll(low, high, Char.combatRoll(low, high));
	}

	protected final int rollNormalRange(int low, int high) {
		return recordWeaponRoll(low, high, com.watabou.utils.Random.NormalIntRange(low, high));
	}

	protected final int delegateWeaponRoll(KindOfWeapon weapon, Char owner) {
		weapon.takeRollEdge();
		int roll = weapon.damageRoll(owner);
		rollEdge = weapon.takeRollEdge();
		return roll;
	}

	public final int recordWeaponRoll(int low, int high, int roll) {
		rollEdge = low >= high ? 0 : roll == high ? 1 : roll == low ? -1 : 0;
		return roll;
	}

	// 准备取最高值，玻璃取最低值。两者可嵌套，箭头和一次性效果只跟随最终选中的掷点。
	private boolean selectingRoll;
	private Runnable rollEffect;

	protected final void onRollSelected(Runnable effect) {
		if (selectingRoll) rollEffect = effect;
		else effect.run();
	}

	private int selectRoll(Char owner, int attempts, boolean best) {
		if (attempts <= 1) return best ? owner.damageRoll() : damageRoll(owner);
		boolean nested = selectingRoll;
		Runnable previous = rollEffect;
		Runnable selected = null;
		int result = 0;
		int edge = 0;
		selectingRoll = true;
		try {
			for (int i = 0; i < attempts; i++) {
				rollEffect = null;
				rollEdge = 0;
				int next = best ? owner.damageRoll() : damageRoll(owner);
				if (i == 0 || (best ? next > result : next < result)) {
					result = next;
					edge = rollEdge;
					selected = rollEffect;
				}
			}
		} finally {
			selectingRoll = nested;
			rollEffect = previous;
		}
		rollEdge = edge;
		if (selected != null) onRollSelected(selected);
		return result;
	}

	// 千本和破坏球只借用武器的伤害值，不结算主手命中效果，也不覆盖主手的掷点标记。
	public final int sampleDamageRoll(Char owner, int attempts) {
		boolean nested = selectingRoll;
		Runnable previous = rollEffect;
		int edge = rollEdge;
		selectingRoll = true;
		try {
			return lowestDamageRoll(owner, attempts);
		} finally {
			selectingRoll = nested;
			rollEffect = previous;
			rollEdge = edge;
		}
	}

	public final int lowestDamageRoll(Char owner, int attempts) {
		return selectRoll(owner, attempts, false);
	}

	public static int bestDamageRoll(Char owner, int attempts) {
		Item item = owner.attackingWeapon();
		if (item instanceof KindOfWeapon) return ((KindOfWeapon) item).selectRoll(owner, attempts, true);
		int best = owner.damageRoll();
		for (int i = 1; i < attempts; i++) best = Math.max(best, owner.damageRoll());
		return best;
	}

	public float accuracyFactor( Char owner, Char target ) {
		return 1f;
	}

	public float delayFactor( Char owner ) {
		return 1f;
	}

	public int reachFactor( Char owner ){
		return 1;
	}

	public boolean canReach( Char owner, int target){
		return canReach(owner, target, 0);
	}

	public boolean canReach(Char owner, int target, int reachAdjustment) {
		int reach = reachFactor(owner) + reachAdjustment + com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.Artificer.attackReachBonus(owner);
		if (Dungeon.level.distance( owner.pos, target ) > reach){
			return false;
		} else {
			boolean[] passable = BArray.not(Dungeon.level.solid, null);
			for (Char ch : Actor.chars()) {
				if (ch != owner) passable[ch.pos] = false;
			}

			PathFinder.buildDistanceMap(target, passable, reach);

			return PathFinder.distance[owner.pos] <= reach;
		}
	}

	public int defenseFactor( Char owner ) {
		return 0;
	}

	/** 武器附加暴击率（百分比，如 25 表示 +25%）。 */
	public float critChanceBonus( Char attacker, Char defender, boolean surprise ) {
		return 0f;
	}

	/** 武器附加暴击伤害倍率（如 0.3 表示 +30%）。 */
	public float critDamageBonus( Char attacker, Char defender, boolean surprise ) {
		return 0f;
	}

	/** 是否强制本次攻击必定暴击。 */
	public boolean forceCritical( Char attacker, Char defender, boolean surprise ) {
		return false;
	}

	// 借用武器的盟友也需要把附伤放进本次攻击。反击等嵌套结算不能借用外层的目标。
	public final int procForAttack(Char attacker, Char defender, int damage) {
		AttackBundle current = AttackBundle.active();
		if (current != null && current.attacker == attacker && current.defender == defender) {
			return proc(current, damage);
		}
		return proc(attacker, defender, damage);
	}

	/** 攻击命中回调入口：透传至三参 proc，新武器可直接覆写此方法往 bundle 追加附加伤害包。 */
	public int proc( AttackBundle bundle, int damage ) {
		return proc( bundle.attacker, bundle.defender, damage );
	}

	public int proc( Char attacker, Char defender, int damage ) {
		return damage;
	}

	public void hitSound( float pitch ){
		// TheCatist 2026.7.30 武器音效在SnDUI的时候会额外变化
		if (!SnDSFX.active()){
			Sample.INSTANCE.play(hitSound, 1, pitch * hitSoundPitch);
		} else {
			PlaySnDHitSoundVariant(hitSound);
		}

	}



	/**
	 * 在攻击前调用，检查武器是否可以攻击
	 * @param attacker 攻击者
	 * @param defender 防御者
	 * @param action 攻击动作
	 * @return 如果可以攻击返回 true，如果需要等待返回 false
	 */
	public boolean actAttack(Hero attacker, Char defender, HeroAction.Attack action) {
		return true;
	}

	@Override
	public String info() {
		String info = super.info();
		String swordShieldKnightInfo = swordShieldKnightInfo();
		if (!swordShieldKnightInfo.equals("")) {
			info += "\n\n" + swordShieldKnightInfo;
		}
		return info;
	}

	private String swordShieldKnightInfo() {
		if (!(this instanceof MeleeWeapon) || !levelKnown || Dungeon.hero == null
				|| !Dungeon.hero.hasTalent(Talent.SWORD_SHIELD_KNIGHT)) return "";
		Armor armor = Dungeon.hero.belongings.armor();
		if (armor == null || !armor.levelKnown) return "";
		MeleeWeapon weapon = (MeleeWeapon) this;
		int floor = armor.DRMin(armor.buffedLvl(), weapon, weapon.mainHandPreviewLevel());
		return Messages.get(KindOfWeapon.class, "sword_shield_knight", floor);
	}

	/**
	 * 十手冠军：将当前武器转换为十手
	 */
	private void convertToJutte(Hero hero) {
		// 计算阶数（基于武器等级）
		int tier = Math.min(5, Math.max(1, level() + 1));
		int originalLevel = level();

		// 创建十手并立即鉴定
		JutteChampionWeapon jutte = new JutteChampionWeapon(tier);
		jutte.identify();

		// 精铁淬炼天赋：让十手获得升级等级
		if (originalLevel > 0 && hero.hasTalent(Talent.IRON_QUENCH)) {
			jutte.level(originalLevel);
		}

		boolean converted = false;
		boolean second = hero.belongings.secondWep == this;
		int slot = Dungeon.quickslot.getSlot(this);

		if (isEquipped(hero)) {
			if (!doUnequip(hero, false, true)) {
				return;
			}

			if (second) {
				hero.belongings.secondWep = jutte;
			} else {
				hero.belongings.setWeapon(jutte);
			}
			jutte.activate(hero);
			Talent.onItemEquipped(hero, jutte);
			if (slot != -1) {
				Dungeon.quickslot.setSlot(slot, jutte);
			}
			jutte.updateQuickslot();
			converted = true;
		} else {
			// 对一叠投掷武器，detach 返回的是拆出来的那一件，this 仍是留在背包里的那一叠。
			// 背包满了放不进十手时要把「拆出来的那件」放回去；以前放回的是 this，
			// 而它本来就在背包里，等于什么都没做，拆出来的那一件就凭空没了
			Item taken = detach(hero.belongings.backpack);
			converted = jutte.collect();
			if (!converted && taken != null) {
				taken.collect(hero.belongings.backpack);
			}
		}

		if (converted) {
			GLog.p(Messages.get(KindOfWeapon.class, "jutte_converted", tier));
		}
	}

}
