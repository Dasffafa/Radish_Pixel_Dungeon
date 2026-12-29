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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon;

import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModType;
import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ai.AIModifier;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ai.WeaponAITag;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Berserk;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.CustomWeapon;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModState;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfKing;
import com.shatteredpixel.shatteredpixeldungeon.items.curses.ITempLevelCurse;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ParchmentScrap;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShardOfOblivion;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Annoying;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Dazzling;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Displacing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.DoubleEdged;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Friendly;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Heavy;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Polarized;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Sacrificial;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Slippery;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Stubbornness;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Temporal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Ultralight;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wayward;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.BlazingFury;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blooming;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Chilling;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Clash;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Combos;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Corrupting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Distortion;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Elastic;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Eclipse;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Euphoria;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Flawless;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.FlowingLight;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Fluctuation;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Grim;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.VoidRift;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Harmony;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Kinetic;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Lamp;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Lamprey;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Midas;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Meteor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Insight;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Lucky;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Pulse;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Propulsion;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Overwrite;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Reaping;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Refined;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Rainstorm;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Resonance;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Seeking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Striking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Survival;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Saturation;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.SoulRend;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Sweeping;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Unstable;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Vampiric;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.WetEnchantment;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CelestialSphere;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RunicBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scimitar;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.UUID;

abstract public class Weapon extends KindOfWeapon {
	public boolean isShining=false;
	public float    ACC = 1f;	// Accuracy modifier
	public float	DLY	= 1f;	// Speed modifier
	public int      RCH = 1;    // Reach modifier (only applies to melee hits)

	// 怪物持有时授予的 AI 标签（由各武器子类在初始化块中设定）
	public WeaponAITag aiTag = WeaponAITag.NONE;
	// 按 aiTag 惰性创建、缓存在本武器实例上的 AI 行为（每武器/每怪独立，不序列化）
	public transient AIModifier ai;

	/** 返回本武器授予怪物的 AI 行为，无则 null。 */
	public AIModifier aiModifier() {
		if (ai == null) ai = aiTag.create();
		return ai;
	}

	public enum Augment {
		SPEED   (0.7f, 2/3f),
		DAMAGE  (1.5f, 5/3f),
		NONE	(1.0f, 1f);

		private float damageFactor;
		private float delayFactor;

		Augment(float dmg, float dly){
			damageFactor = dmg;
			delayFactor = dly;
		}

		public int damageFactor(int dmg){
			return Math.round(dmg * damageFactor);
		}

		public float delayFactor(float dly){
			return dly * delayFactor;
		}
	}


	
	public Augment augment = Augment.NONE;

	public int displayDamage(boolean maximum) {
		if (!levelKnown) return maximum ? max(0) : min(0);
		return augment.damageFactor(maximum ? max() : min());
	}

	public int augmentedDamage(int lvl, boolean maximum) {
		return augment.damageFactor(maximum ? max(lvl) : min(lvl));
	}
	
	private static final int USES_TO_ID = 20;

	// 小骑士：无附魔武器使用的虚拟 Wet 附魔实例
	private static final WetEnchantment WET_ENCHANT = new WetEnchantment();
	private float usesLeftToID = USES_TO_ID;
	private float availableUsesToID = USES_TO_ID/2f;
	
	public Enchantment enchantment;
	public boolean enchantHardened = false;
	public boolean curseInfusionBonus = false;
	public boolean masteryPotionBonus = false;

	//工程师的改装部件；没有改装时为 null
	public ModState mods;

	public boolean readyToIdentify(){
		return !isIdentified() && usesLeftToID <= 0;
	}

	public void completeIdentificationProgress(){
		usesLeftToID = 0;
	}
	
	@Override
	public int proc( Char attacker, Char defender, int damage ) {

		// 小骑士濡湿附魔天赋逻辑
		if (attacker instanceof Hero && this instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon) {
			Hero hero = (Hero) attacker;
            if (hero.hasSubClass(HeroSubClasses.LITTLE_KNIGHT) && hero.buff(MagicImmune.class) == null) {
				int wetTalent = hero.pointsInTalent(Talent.WET_ENCHANT);
				
				// +1天赋：无附魔武器视为拥有濡湿
				// +2天赋：武器始终拥有濡湿（与原有附魔叠加）
				if (wetTalent >= 1 && (enchantment == null || wetTalent >= 2)) {
					damage = WET_ENCHANT.proc(this, attacker, defender, damage);
				}
			}
		}

		if (enchantment != null && attacker.buff(MagicImmune.class) == null
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.LittleKnight.pokeIsPlain( attacker )) {
			if (mods != null && !enchantment.curse()) AttackBundle.recordLauncher(this, attacker, defender);
			damage = enchantment.proc( this, attacker, defender, damage );
		}

		if (!levelKnown && attacker == Dungeon.hero) {
			float uses = Math.min( availableUsesToID, Talent.itemIDSpeedFactor(Dungeon.hero, this) );
			availableUsesToID -= uses;
			usesLeftToID -= uses;
			if (usesLeftToID <= 0) {
				if (ShardOfOblivion.passiveIDDisabled()){
					if (usesLeftToID > -1){
						GLog.p(Messages.get(ShardOfOblivion.class, "identify_ready"), name());
					}
					usesLeftToID = -1;
				} else {
					identify();
					GLog.p(Messages.get(Weapon.class, "identify"));
					Badges.validateItemLevelAquired(this);
				}
			}
		}

		return damage;
	}

	public void onHeroGainExp( float levelPercent, Hero hero ){
		levelPercent *= Talent.itemIDSpeedFactor(hero, this);
		if (!levelKnown && isEquipped(hero) && availableUsesToID <= USES_TO_ID/2f) {
			//gains enough uses to ID over 0.5 levels
			availableUsesToID = Math.min(USES_TO_ID/2f, availableUsesToID + levelPercent * USES_TO_ID);
		}
	}
	
	private static final String USES_LEFT_TO_ID = "uses_left_to_id";
	private static final String AVAILABLE_USES  = "available_uses";
	private static final String SEEKING_KEY = "seeking_key";
	private String seekingKey;

	// 追寻标记、白帝落剑与脉冲蓄力需要在读档后认出原武器，同名的另一把不能代替。
	public String seekingKey() {
		if (seekingKey == null) seekingKey = UUID.randomUUID().toString();
		return seekingKey;
	}

	private static final String ENCHANTMENT	    = "enchantment";
	private static final String ENCHANT_HARDENED = "enchant_hardened";
	private static final String CURSE_INFUSION_BONUS = "curse_infusion_bonus";
	private static final String MASTERY_POTION_BONUS = "mastery_potion_bonus";
	private static final String AUGMENT	        = "augment";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( USES_LEFT_TO_ID, usesLeftToID );
		bundle.put( AVAILABLE_USES, availableUsesToID );
		if (seekingKey != null) bundle.put(SEEKING_KEY, seekingKey);
		bundle.put( ENCHANTMENT, enchantment );
		bundle.put( ENCHANT_HARDENED, enchantHardened );
		bundle.put( CURSE_INFUSION_BONUS, curseInfusionBonus );
		bundle.put( MASTERY_POTION_BONUS, masteryPotionBonus );
		bundle.put( AUGMENT, augment );

		bundle.put("is_shining",isShining);

		if (mods != null) mods.storeInBundle( bundle );
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		usesLeftToID = bundle.getFloat( USES_LEFT_TO_ID );
		availableUsesToID = bundle.getFloat( AVAILABLE_USES );
		seekingKey = bundle.contains(SEEKING_KEY) ? bundle.getString(SEEKING_KEY) : null;
		enchantment = (Enchantment)bundle.get( ENCHANTMENT );
		enchantHardened = bundle.getBoolean( ENCHANT_HARDENED );
		curseInfusionBonus = bundle.getBoolean( CURSE_INFUSION_BONUS );
		masteryPotionBonus = bundle.getBoolean( MASTERY_POTION_BONUS );

		augment = bundle.getEnum(AUGMENT, Augment.class);

		if (bundle.contains("is_shining")){
			isShining=bundle.getBoolean("is_shining");
		}

		mods = ModState.restoreFromBundle( bundle );

	}
	
	@Override
	public void reset() {
		super.reset();
		usesLeftToID = USES_TO_ID;
		availableUsesToID = USES_TO_ID/2f;
		//装备可以留在遗骸里带到下一局，改装不带
		mods = null;
	}
	
	@Override
	public float accuracyFactor(Char owner, Char target) {
		
		int encumbrance = 0;
		
		if( owner instanceof Hero ){
			encumbrance = STRReq() - ((Hero)owner).STR();
		}

		float ACC = this.ACC * ModEffects.accuracy(owner, this);

		if (owner.buff(Wayward.WaywardBuff.class) != null && activeEnchantmentSource(owner, Wayward.class) != null){
			ACC /= 5;
		}

		//求生附魔：已损失生命值越多，命中越高
		Weapon source = activeEnchantmentSource(owner, Survival.class);
		if (source != null){
			ACC *= Survival.accuracyMultiplier(owner, Math.max(0, source.buffedLvl()));
		}

		//脉冲附魔：强化期间命中提高
		if (enchantment instanceof Pulse && Pulse.boosted(this, owner)){
			ACC *= Pulse.ACCURACY_BONUS;
		}

		return encumbrance > 0 ? (float)(ACC / Math.pow( 1.5, encumbrance )) : ACC;
	}
	
	@Override
	public float delayFactor( Char owner ) {
		return delayFactor(owner, false);
	}

	// 排山倒海把耗时折入命中。查看面板时用常态耗时，不掷时速诅咒。
	public float delayFactor(Char owner, boolean preview) {
		float delay = baseDelay(owner) * ModEffects.weaponDelay(this) / speedMultiplier(owner);

		//时速诅咒：等级提高加快效果的触发概率（每级+2.5%，最高75%），
		//时间倍率n受奥术戒指附魔强度影响，时间变为1/n（加快）或n（减慢）
		if (!preview && hasEnchant(Temporal.class, owner)){
			int level = Math.max(0, buffedLvl());
			float fastChance = Math.min(0.75f, 0.5f + 0.025f * level);
			float n = 2f * ModEffects.weaponPower(owner);
			delay *= (Random.Float() < fastChance ? 1f/n : n);
		}

		return delay;
	}

	protected float baseDelay( Char owner ){
		return baseDelay(owner, DLY);
	}

	protected float baseDelay(Char owner, float base) {
		float delay = augment.delayFactor(base);
		if (owner instanceof Hero) {
			int encumbrance = STRReq() - ((Hero)owner).STR();
			if (encumbrance > 0){
				delay *= Math.pow( 1.2, encumbrance );
			}
		}

		return delay;
	}

	protected float speedMultiplier(Char owner ){
		float multi = RingOfFuror.attackSpeedMultiplier(owner);

		if (owner.buff(Scimitar.SwordDance.class) != null){
			multi += 0.6f;
		}

		return multi;
	}

	@Override
	public int reachFactor(Char owner) {
		return baseReach(owner) + ModEffects.reachBonus(this);
	}

	private int baseReach(Char owner) {
		if (hasEnchant(Projecting.class, owner)){
			if (this instanceof CustomWeapon) {
				return RCH + 1;
			}
			return RCH + Math.round(ModEffects.weaponPower(owner));
		} else {
			//天球仪-距离
			if (this instanceof CelestialSphere && owner instanceof Hero) {
				int count = 0;
				for (Wand wand : ((Hero) owner).belongings.getAllItems(Wand.class)) {
					count += wand.quantity();
				}
				return RCH + count/3;
			} else {
				return RCH;
			}
		}
	}

	public int STRReq(){
		int req2 = STRReq(gearLevel(LevelUse.STRENGTH));
		int req = STRReq(level());
		if(req2 != 0 ){
			req = req2;
		}

		if(hero != null){
			int multi = RingOfKing.strengthModifier(hero);
			RingOfKing ringOfKing = hero.belongings.getItem(RingOfKing.class);
			if(ringOfKing != null){
				if(hero.belongings.weapon == this && (hero.belongings.misc instanceof RingOfKing || hero.belongings.ring instanceof RingOfKing)) req = req + multi;
			}
		}
		return req + itemStrengthModifier();
	}

	// 装备自身对力量需求的修正，实战和升级预览共用。
	public int itemStrengthModifier() {
		return (masteryPotionBonus ? -2 : 0) + curseStrReqMod()
				+ (ModState.has(this, ModType.PNEUMATIC_MODULE) ? 1 : 0);
	}

	public abstract int STRReq(int lvl);

	protected static int STRReq(int tier, int lvl){
		lvl = Math.max(0, lvl);

		//strength req decreases at +1,+3,+6,+10,etc.
		return (8 + tier * 2) - (int)(Math.sqrt(8 * lvl + 1) - 1)/2;
	}

	@Override
	public int level() {
		int level = super.level();
		if (curseInfusionBonus) level += 1 + level/6;
		return level;
	}

	protected int gearLevel(LevelUse use) {
		return buffedWeaponLevel(false, use);
	}

	protected int buffedWeaponLevel(boolean previewEquipped, LevelUse use) {
		int lvl;
		if (use == LevelUse.EFFECT && Dungeon.hero != null && Dungeon.hero.buff( Degrade.class ) != null
				&& (previewEquipped || isEquipped( Dungeon.hero ) || Dungeon.hero.belongings.contains( this ))) {
			lvl = Degrade.reduceLevel(level());
		} else {
			lvl = level();
		}
		return lvl + curseTempLevel() + com.shatteredpixel.shatteredpixeldungeon.items.armor.SoulMix.bonusLevel( Dungeon.hero, this );
	}

	/** 沉重/超轻等诅咒提供的临时等级。 */
	public int curseTempLevel(){
		if (enchantment instanceof ITempLevelCurse){
			return ((ITempLevelCurse) enchantment).tempLevel();
		}
		return 0;
	}

	/** 沉重/超轻等诅咒对力量需求的修正。 */
	public int curseStrReqMod(){
		if (enchantment instanceof ITempLevelCurse){
			return ((ITempLevelCurse) enchantment).strReqMod();
		}
		return 0;
	}
	
	public boolean preservesEnchantOnUpgrade() {
		return Dungeon.hero != null && Dungeon.hero.hasSubClass(HeroSubClasses.LITTLE_KNIGHT)
				&& Dungeon.hero.pointsInTalent(Talent.WET_ENCHANT) >= 3;
	}

	@Override
	public Item upgrade() {
		return upgrade(false);
	}

	public Item upgrade(boolean enchant) {
		if (enchantment instanceof Refined) return this;

		if (enchant) {
			if (enchantment == null) enchant();
		} else if (enchantment != null && !preservesEnchantOnUpgrade()) {
			if (enchantHardened) {
				if (rollUpgradeLoss(true)) enchantHardened = false;
			} else if (hasCurseEnchant()) {
				if (Random.Int(3) == 0) enchant(null);
			} else if (rollUpgradeLoss(false)) {
				enchant(null);
			}
		}

		cursed = false;
		return super.upgrade();
	}
	
	@Override
	public String name() {
		return enchantment != null && (cursedKnown || !enchantment.curse()) ? enchantment.name( super.name() ) : super.name();
	}
	
	@Override
	public Item random() {
		//+0: 75% (3/4)
		//+1: 20% (4/20)
		//+2: 5%  (1/20)
		int n = 0;
		if (Random.Int(4) == 0) {
			n++;
			if (Random.Int(5) == 0) {
				n++;
			}
		}
		level(n);
		
		//30% chance to be cursed
		//10% chance to be enchanted
		float effectRoll = Random.Float();
		if (effectRoll < 0.3f * ParchmentScrap.curseChanceMultiplier()) {
			enchant(Enchantment.randomCurseFor(this));
			cursed = true;
		} else if (effectRoll >= 1f - (0.1f * ParchmentScrap.enchantChanceMultiplier())){
			enchant();
		}

		return this;
	}
	
	public Weapon enchant( Enchantment ench ) {
		//兜底：不合该武器的附魔（比如灵能弓上的近战专属附魔）在这里换掉
		if (ench != null && !ench.canEnchant(this)){
			ench = ench.curse() ? Enchantment.randomCurseFor(this) : Enchantment.random(this);
			if (ench == null) return this;
		}
		if (ench == null || !ench.curse()) curseInfusionBonus = false;
		enchantment = ench;
		updateQuickslot();
		if (ench != null && isIdentified() && Dungeon.hero != null
				&& Dungeon.hero.isAlive() && Dungeon.hero.belongings.contains(this)){
			Catalog.setSeen(ench.getClass());
		}
		return this;
	}

	public Weapon enchant() {

		Class<? extends Enchantment> oldEnchantment = enchantment != null ? enchantment.getClass() : null;
		Enchantment ench = Enchantment.random( this, oldEnchantment );
		//池子被过滤空时 pick() 会返回 null，此时保持原附魔，不要把附魔洗干净
		if (ench == null){
			return this;
		}
		return enchant( ench );
	}

	// 灵能箭和弩箭只借用发射武器的附魔，伤害来源和武器掷骰仍属于弹药。
	public Weapon enchantmentSource(Char shooter) {
		return this;
	}

	protected Weapon sharedEnchantmentSource(Char shooter) {
		return null;
	}

	public Weapon activeEnchantmentSource(Char owner, Class<? extends Enchantment> type) {
		if (owner == null || owner.buff(MagicImmune.class) != null) return null;
		Weapon source = enchantmentSource(owner);
		if (type.isInstance(source.enchantment)) return source;
		Weapon shared = sharedEnchantmentSource(owner);
		return shared != null && type.isInstance(shared.enchantment) ? shared : null;
	}

	public boolean hasEnchant(Class<?extends Enchantment> type, Char owner) {
		return enchantment != null && enchantment.getClass() == type && owner.buff(MagicImmune.class) == null;
	}

	/**
	 * 普通攻击的 DamageInfo 构建完成后调用，允许武器改写本次伤害的来源与类型。
	 * 例：天球仪把来源改写成魔法来源（{@link com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100.LightningBolt}）。
	 */
	public void modifyDamageInfo(Char attacker, Char defender, DamageInfo info) {
		//与 proc() 一致：魔法免疫期间附魔不生效，否则精制、逆转这类改伤害数值的附魔会照常起作用
		if (attacker.buff(MagicImmune.class) != null) return;
		Weapon source = enchantmentSource(attacker);
		if (source.enchantment != null) {
			source.enchantment.modifyDamageInfo(source, attacker, defender, info);
		}
		Weapon shared = sharedEnchantmentSource(attacker);
		if (shared != null && shared.enchantment != null) {
			shared.enchantment.modifyDamageInfo(shared, attacker, defender, info);
		}
	}

	/** 该武器的普通攻击是否无视防御掷骰（护甲 DR）——如天球仪。 */
	public boolean ignoresDefenseRoll() {
		return false;
	}

	/** 本武器是否会把已储存的恒动伤害释放到持有者的下一次普通攻击上。 */
	public boolean releasesConservedDamage(Char owner) {
		if (owner.buff(MagicImmune.class) != null) return false;
		Enchantment effect = enchantmentSource(owner).enchantment;
		if (effect != null && effect.releasesConservedDamage()) return true;
		Weapon shared = sharedEnchantmentSource(owner);
		return shared != null && shared.enchantment != null && shared.enchantment.releasesConservedDamage();
	}
	
	//these are not used to process specific enchant effects, so magic immune doesn't affect them
	public boolean hasGoodEnchant(){
		return enchantment != null && !enchantment.curse();
	}

	public boolean hasCurseEnchant(){
		return enchantment != null && enchantment.curse();
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return enchantment != null && (cursedKnown || !enchantment.curse()) ? enchantment.glowing() : null;
	}

	@Override
	public boolean collect(Bag container) {
		if(super.collect(container)){
			if (Dungeon.hero != null && Dungeon.hero.isAlive() && isIdentified() && enchantment != null){
				Catalog.setSeen(enchantment.getClass());
			}
			return true;
		} else {
			return false;
		}
	}

	@Override
	public Item identify(boolean byHero) {
		if (enchantment != null && byHero && Dungeon.hero != null && Dungeon.hero.isAlive()){
			Catalog.setSeen(enchantment.getClass());
		}
		return super.identify(byHero);
	}

	@Override
	public void onLoss(Char owner) {
		super.onLoss(owner);
		if (enchantment != null) enchantment.onLoss(owner);
	}

	public static abstract class Enchantment implements Bundlable {

		public void onGain(Char owner) { }

		public void onLoss(Char owner) { }

		public static final Class<?>[] common = new Class<?>[]{
				Blazing.class, Chilling.class, Shocking.class, Lamprey.class,
				FlowingLight.class, Midas.class, BlazingFury.class, Crystal.class,
				Pulse.class, Seeking.class, Sweeping.class, Projecting.class, Resonance.class};

		public static final Class<?>[] uncommon = new Class<?>[]{
				Combos.class, Insight.class, Clash.class, Distortion.class, Propulsion.class,
				Lamp.class, Rainstorm.class, Flawless.class, Overwrite.class,
				Fluctuation.class, Reaping.class, Eclipse.class};

		public static final Class<?>[] rare = new Class<?>[]{
				Corrupting.class, Grim.class, Vampiric.class, Striking.class, Euphoria.class,
				Refined.class, Saturation.class, Harmony.class, Meteor.class, SoulRend.class, VoidRift.class};

		public static final float[] typeChances = new float[]{
				50, //权重 50
				40, //权重 40
				10  //权重 10
		};
		
		public static final Class<?>[] curses = new Class<?>[]{
				Annoying.class, Displacing.class, Dazzling.class, Explosive.class,
				Sacrificial.class, Wayward.class, Polarized.class, Friendly.class, Stubbornness.class,
				Temporal.class, DoubleEdged.class, Heavy.class, Ultralight.class, Slippery.class
		};
		
			
		public abstract int proc( Weapon weapon, Char attacker, Char defender, int damage );

		/**
		 * 这个附魔能不能附着在指定武器上。
		 * 近战专属附魔（横扫、招架之类）要覆盖成 {@code return !isRangedWeapon(weapon);}，
		 * 这样灵能弓、投掷武器就不会刷到它们。
		 */
		public boolean canEnchant( Weapon weapon ){
			return true;
		}

		/** 远距离武器：灵能弓与所有投掷/远程武器。 */
		protected static boolean isRangedWeapon( Weapon weapon ){
			return weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon
					|| weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
		}

		/** 在伤害构建完成后修改最终伤害（精制、波动、协调等数值类附魔）。 */
		public void modifyDamageInfo( Weapon weapon, Char attacker, Char defender, DamageInfo info ) { }

		/** 面板显示用：该附魔对最小/最大伤害的乘率（不改实际掷骰）。 */
		public float panelDamageMultiplier( Weapon weapon, Char owner, boolean max ) { return 1f; }

		/** 面板显示用：该附魔提供的固定伤害加成。 */
		public int panelFlatBonus( Weapon weapon, Char owner ) { return 0; }

		/** 是否会在命中时释放持有者身上储存的恒动伤害（Kinetic / Unstable），由 Kinetic.ConservedDamage 读取。 */
		public boolean releasesConservedDamage(){
			return false;
		}

		protected static void applySplashDamage(Char defender, Char target, DamageInfo info) {
			if (!target.isAlive()) return;
			Char attacker = info.getAttacker();
			target.damage(info);
			// 主目标阵亡由 Mob.attackProc 结算。这里仅补记被邻格附伤击杀的英雄。
			if (target != defender && target == Dungeon.hero && !target.isAlive()
					&& attacker != null && target.lastAttacker == attacker) {
				Dungeon.fail(attacker.getClass());
				GLog.n(Messages.capitalize(Messages.get(Char.class, "kill", attacker.name())));
			}
		}

		protected float procChanceMultiplier(Weapon weapon, Char attacker) {
			return genericProcChanceMultiplier(attacker, weapon);
		}

		protected final float procChanceMultiplier( Char attacker ){
			return genericProcChanceMultiplier( attacker );
		}

		// 第一段 100% 用于触发，第二段用于增强这一次效果。不消耗额外掷骰或一次性增益。
		protected static float procOverflow(float chance) {
			return Math.max(0f, Math.min(1f, chance - 1f));
		}

		protected String overflowDesc(float chance) {
			return chance > 1f ? desc() + "\n\n" + Messages.get(this, "overflow") : desc();
		}

		// 层数、持续时间和伤害上界使用较缓的增幅。零表示魔免，不能留下基础收益。
		protected static float limitedPower(float power) {
			return power <= 0 ? 0 : Math.min(1.5f, 1f + 0.25f * (power - 1f));
		}

		// 飞镖结算弩的附魔、延迟落剑等情况下，附魔所属的武器不一定是当前攻击物。
		protected static float damagePower(Weapon weapon, Char owner, boolean preview) {
			if (owner != null && owner.buff(MagicImmune.class) != null) return 0f;
			return ModEffects.weaponPower(owner, weapon, preview);
		}

		// 图鉴和未知装备保留基础值，预览不消耗下一击的技能增幅。
		protected static float descriptionPower(Weapon weapon) {
			if (weapon == null || !weapon.levelKnown || hero == null || hero.buff(MagicImmune.class) != null) return 1f;
			return ModEffects.weaponPower(hero, weapon, true);
		}

		protected String bonusDesc(Weapon weapon, float base) {
			float power = descriptionPower(weapon);
			return power == 1f ? desc() : Messages.get(this, "active_desc", percent(base * power));
		}

		protected static String percent(float fraction) {
			return Messages.decimalFormat("0.##", 100f * fraction);
		}

		public static float genericProcChanceMultiplier( Char attacker ){
			return genericProcChanceMultiplier(attacker, attacker.attackingWeapon());
		}

		private static float genericProcChanceMultiplier(Char attacker, Item weapon) {
			float multi = ModEffects.weaponPower(attacker, weapon, false);
			Berserk rage = attacker.buff(Berserk.class);
			if (rage != null) {
				multi = rage.enchantFactor(multi);
			}

			if (attacker.buff(RunicBlade.RunicSlashTracker.class) != null){
				multi += attacker.buff(RunicBlade.RunicSlashTracker.class).boost;
				attacker.buff(RunicBlade.RunicSlashTracker.class).detach();
			}

			if (attacker.buff(ElementalStrike.DirectedPowerTracker.class) != null){
				multi += attacker.buff(ElementalStrike.DirectedPowerTracker.class).enchBoost;
				attacker.buff(ElementalStrike.DirectedPowerTracker.class).detach();
			}

			if (attacker instanceof Hero
					&& attacker.buff(Talent.SpiritBladesTracker.class) != null
					&& ((Hero)attacker).pointsInTalent(Talent.SPIRIT_BLADES) == 4){
				multi += 0.1f;
			}
			if (attacker instanceof Hero
					&& attacker.buff(Talent.StrikingWaveTracker.class) != null
					&& ((Hero)attacker).pointsInTalent(Talent.STRIKING_WAVE) == 4){
				multi += 0.2f;
			}

			return multi;
		}

		public String name() {
			if (!curse())
				return name( Messages.get(this, "enchant"));
			else
				return name( Messages.get(Item.class, "curse"));
		}

		public String name( String weaponName ) {
			return Messages.get(this, "name", weaponName);
		}

		public String desc() {
			return Messages.get(this, "desc");
		}

		// 无参调用只认当前主手。物品窗口直接传所查看的装备，弓、投武和背包中的武器也适用。
		public String weaponDesc() {
			Item held = hero == null || hero.belongings == null ? null : hero.belongings.equippedWeapon();
			return weaponDesc(held instanceof Weapon ? (Weapon) held : null);
		}

		public final String weaponDesc(Weapon weapon) {
			return describeWeapon(hero != null && weapon != null && weapon.levelKnown
					&& weapon.enchantment == this ? weapon : null);
		}

		protected String describeWeapon(Weapon weapon) {
			return desc();
		}

		public boolean canStackWith(Enchantment other) {
			return other != null && getClass() == other.getClass();
		}

		public boolean curse() {
			return false;
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
		}
		
		public abstract ItemSprite.Glowing glowing();
		
		@SuppressWarnings("unchecked")
		public static Enchantment random( Class<? extends Enchantment> ... toIgnore ) {
			return random( null, toIgnore );
		}

		/** 按武器挑选附魔：会跳过 {@link #canEnchant(Weapon)} 返回 false 的项。 */
		@SuppressWarnings("unchecked")
		public static Enchantment random( Weapon weapon, Class<? extends Enchantment> ... toIgnore ) {
			switch(Random.chances(typeChances)){
				case 0: default:
					return pick( common, weapon, toIgnore );
				case 1:
					return pick( uncommon, weapon, toIgnore );
				case 2:
					return pick( rare, weapon, toIgnore );
			}
		}

		public static Enchantment[] choices(Weapon weapon) {
			Class<? extends Enchantment> old = weapon.enchantment == null ? null : weapon.enchantment.getClass();
			Enchantment first = randomCommon(weapon, old);
			Enchantment second = randomUncommon(weapon, old);
			if (first == null || second == null) return null;
			Enchantment third = random(weapon, old, first.getClass(), second.getClass());
			return third == null ? null : new Enchantment[]{first, second, third};
		}

		@SuppressWarnings("unchecked")
		private static Enchantment pick( Class<?>[] pool, Weapon weapon, Class<? extends Enchantment> ... toIgnore ) {
			ArrayList<Class<?>> enchants = new ArrayList<>(Arrays.asList(pool));
			enchants.removeAll(Arrays.asList(toIgnore));

			if (weapon != null && !enchants.isEmpty()){
				for (int i = enchants.size() - 1; i >= 0; i--){
					Enchantment e = (Enchantment) Reflection.newInstance(enchants.get(i));
					if (e == null || !e.canEnchant(weapon)){
						enchants.remove(i);
					}
				}
			}

			if (enchants.isEmpty()){
				return null;
			}
			return (Enchantment) Reflection.newInstance(Random.element(enchants));
		}

		@SuppressWarnings("unchecked")
		public static Enchantment randomCommon( Class<? extends Enchantment> ... toIgnore ) {
			return pick( common, null, toIgnore );
		}

		@SuppressWarnings("unchecked")
		public static Enchantment randomCommon( Weapon weapon, Class<? extends Enchantment> ... toIgnore ) {
			return pick( common, weapon, toIgnore );
		}

		@SuppressWarnings("unchecked")
		public static Enchantment randomUncommon( Class<? extends Enchantment> ... toIgnore ) {
			return pick( uncommon, null, toIgnore );
		}

		@SuppressWarnings("unchecked")
		public static Enchantment randomUncommon( Weapon weapon, Class<? extends Enchantment> ... toIgnore ) {
			return pick( uncommon, weapon, toIgnore );
		}

		@SuppressWarnings("unchecked")
		public static Enchantment randomRare( Class<? extends Enchantment> ... toIgnore ) {
			return pick( rare, null, toIgnore );
		}

		@SuppressWarnings("unchecked")
		public static Enchantment randomRare( Weapon weapon, Class<? extends Enchantment> ... toIgnore ) {
			return pick( rare, weapon, toIgnore );
		}

		@SafeVarargs
		public static Enchantment randomCurse( Class<? extends Enchantment> ... toIgnore ){
			return randomCurseFor(null, toIgnore);
		}

		@SafeVarargs
		public static Enchantment randomCurseFor( Weapon weapon, Class<? extends Enchantment> ... toIgnore ){
			return pick(curses, weapon, toIgnore);
		}

	}
}
