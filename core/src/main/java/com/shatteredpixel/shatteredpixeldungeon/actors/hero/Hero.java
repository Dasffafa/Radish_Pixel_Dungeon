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

import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SecondaryArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Wheelchair;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DwarfToken;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VaultTokenDoor;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModState;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModType;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModEffects;
import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Bones;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.damage.IncomingDamageModifier;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.Belief;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.LittleKnight;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.DeadKnight;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.Druid;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.NaturesPower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.moonlight.AshKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.Endure;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidOakSage.OakAura;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Eye;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Frog;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WhitePlasticChair;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.Surprise;
import com.shatteredpixel.shatteredpixeldungeon.events.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Artillerist;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.GnollZealot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Mayfly;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Scorpio;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Shaman;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Chains;
import com.shatteredpixel.shatteredpixeldungeon.effects.CheckedCell;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.EnergyParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.PurpleParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.events.BeforeHeroMoveEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.events.HeroMoveEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.events.TransitionUseAttemptEvent;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialStair;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialStairs;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap.Type;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.AfterGlow;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.CloakofGreyFeather;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.CrabArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.DarkCoat;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.EnergyArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PrisonArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.RatArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Brimstone;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Resonance;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.AlchemistsToolkit;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CapeOfThorns;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfConcealment;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.EtherealChains;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.journal.Guidebook;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.CrystalKey;
import com.shatteredpixel.shatteredpixeldungeon.items.toys.TieredToyEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.GoldenKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.Key;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.SkeletonKey;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.InversionBeta;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Muramasa;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Showdarker;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.utils.LegacyItemWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfExperience;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfMight;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.SmallWoodenCross;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfDestruction;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfAccuracy;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfConcentration;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEvasion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfMight;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfTenacity;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfChallenge;
import com.shatteredpixel.shatteredpixeldungeon.items.talentitem.SpellQueue;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Radish;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.RiverCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Sprouted_Potato;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.YetWand.WandOfCorret;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Lamp;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Seeking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CircleSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Flail;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FogSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolyDecree;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.JutteChampionWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.KillBoatSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.LockChain;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.LongStick;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Quarterstaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RoundShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scimitar;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SpaceFragment;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Taijutsu;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.TippedDart;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ShadowCaster;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.scenes.AlchemyScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ArmorOutfit;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SphereSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.AttackIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.StatusPane;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndHero;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndDiceMageTalentChoice;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndResurrect;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTradeItem;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndHeapSelect;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.tweeners.Delayer;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.GameMath;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;

public class Hero extends Char {

	{
		actPriority = HERO_PRIO;

		alignment = Alignment.ALLY;
	}

	public static final int MAX_LEVEL = 30;

	public static final int STARTING_STR = 10;

	private static final float TIME_TO_REST		    = 1f;
	private static final float TIME_TO_SEARCH	    = 2f;
	private static final float HUNGER_FOR_SEARCH	= 6f;

	public HeroClass heroClass = HeroClasses.ROGUE;
	public HeroSubClass subClass = HeroSubClasses.NONE;
	public ArmorAbility armorAbility = null;
	public ArrayList<LinkedHashMap<Talent, Integer>> talents = new ArrayList<>();
	public LinkedHashMap<Talent, Talent> metamorphedTalents = new LinkedHashMap<>();
	public HeroClass jumbleLoadout;
	public HeroSubClass jumbleFirst = HeroSubClasses.NONE;
	public HeroSubClass jumbleSecond = HeroSubClasses.NONE;
	public Talent[] jumbleLockedTalents = new Talent[Talent.MAX_TALENT_TIERS];
	public final HashSet<String> paintedItems = new HashSet<>();
	public final HashSet<String> talentRequirementItems = new HashSet<>();
	public final HashSet<String> talentRequirementBuffs = new HashSet<>();
	public boolean pendingTalentRequirements;
	private boolean suppressWarden;

	// 丛生仅屏蔽守望者的植物收益。直接改专精会让杂散失去另一重身份，甚至写入存档。
	public void activateCursedPlant(Plant plant) {
		boolean previous = suppressWarden;
		suppressWarden = true;
		try {
			plant.activate(this);
		} finally {
			suppressWarden = previous;
		}
	}

	public boolean hasSubClass(HeroSubClass cls) {
		if (suppressWarden && cls == HeroSubClasses.WARDEN) return false;
		return subClass == cls || (heroClass == HeroClasses.JUMBLE && subClass == HeroSubClasses.JUMBLE
				&& cls != HeroSubClasses.NONE && (jumbleFirst == cls || jumbleSecond == cls));
	}

	private void subclassMove() {
		subClass.onMove(this);
		if (heroClass == HeroClasses.JUMBLE && subClass == HeroSubClasses.JUMBLE) {
			jumbleFirst.onMove(this);
			jumbleSecond.onMove(this);
		}
	}

	// 皮肤选择随本局存档保存，不能由全局选择覆盖。
	public int skin = 0;

	private static final float SPHERE_ROTATE_FULL_TIME = 2.5f;

	public float sphereAngle(){
		// 精灵构造期间会读取角度，此时不能挂载 Buff；首次设置角度时再创建。
		SphereOrientation o = buff( SphereOrientation.class );
		return o == null ? 0f : o.angle;
	}

	public void sphereAngle( float v ){
		if (!isSphereSkin()) return;
		SphereOrientation o = buff( SphereOrientation.class );
		if (o == null){
			o = Buff.affect( this, SphereOrientation.class );
		}
		o.angle = ((v % 360f) + 360f) % 360f;
	}

	public boolean isSphereSkin(){
		return heroClass == HeroClasses.MOONLIGHT && skin == HeroClasses.MOONLIGHT_SKIN_SPHERE;
	}

	public boolean isGamblerSkin(){
		return heroClass == HeroClasses.ROGUE && skin == HeroClasses.ROGUE_SKIN_GAMBLER;
	}

	public boolean isBallisticsProfessorSkin(){
		return heroClass == HeroClasses.HUNTRESS && skin == HeroClasses.HUNTRESS_SKIN_PROFESSOR;
	}

	// 取有符号最短弧，避免跨过零度时绕行一整圈。
	private float sphereSignedRotation( float targetAngle ){
		float target = ((targetAngle % 360f) + 360f) % 360f;
		float diff = target - sphereAngle();
		if (diff > 180f) diff -= 360f;
		else if (diff < -180f) diff += 360f;
		return diff;
	}

	private float sphereRotationTime( float targetAngle ){
		if (!isSphereSkin()) return 0f;
		float diff = Math.abs( sphereSignedRotation( targetAngle ) );
		if (diff < 1f) return 0f;
		return (diff / 360f) * SPHERE_ROTATE_FULL_TIME;
	}

	public float sphereTurnsToCorrect(){
		return sphereRotationTime( 0f );
	}

	public boolean sphereRotateTo( float targetAngle ){
		float time = sphereRotationTime( targetAngle );
		if (time <= 0f) return false;

		float from = sphereAngle();
		sphereAngle( targetAngle );

		if (sprite instanceof SphereSprite){
			((SphereSprite) sprite).spin( from, targetAngle );
		}

		spendAndNext( time );
		return true;
	}

	// 等待动作统一支付回合时间，这里只推进朝向，不能重复扣时。
	private void sphereRotateWhileWaiting( float time ){
		if (!isSphereSkin() || time <= 0f) return;

		float signed = sphereSignedRotation( 0f );
		if (Math.abs( signed ) < 1f) return;

		float degPerTime = 360f / SPHERE_ROTATE_FULL_TIME;
		float step = Math.signum( signed ) * Math.min( Math.abs( signed ), time * degPerTime );
		if (step == 0f) return;

		float from = sphereAngle();
		sphereAngle( from + step );

		if (sprite instanceof SphereSprite){
			((SphereSprite) sprite).spin( from, from + step );
		}
	}

	private int attackSkill = 10;
	private int defenseSkill = 5;

	public boolean ready = false;

	// 演出期间阻塞行动，但不消耗回合。
	public boolean animationBusy = false;

	public boolean rectorDeadKngithDeadMode = false;

	public boolean damageInterrupt = true;
	public HeroAction curAction = null;
	public HeroAction lastAction = null;

	private Char enemy;

	public boolean resting = false;

	public Belongings belongings;

	// 旧存档及其他职业不创建牌堆，首次需要时再初始化。
	public CardDeck cardDeck;

	public int STR;

	public float awareness;

	public int lvl = 1;
	public int exp = 0;
	private int expRemainder;

	// 沿用旧档字段保存催化手环不足一点的余量。按五分之一结算，避免多次累积丢失整数。
	public float alchemyEnergy = 0f;

	public void settleAlchemyEnergy() {
		int fifths = Math.round(alchemyEnergy * 5);
		Dungeon.energy += fifths / 5;
		alchemyEnergy = (fifths % 5) / 5f;
	}

	// 仙女座：上一次视野内的敌人数与预警冷却
	private int andromedaSeenFoes = 0;
	private float andromedaReadyAt;
	private int resistHealth = 0;
	public int HTBoost = 0;

	private static final float BASE_CRIT_SKILL = 5f;
	public float csBoost=0;
	public boolean sniperSpecial = false;

	public static final int IMP_BONUS_POINTS = 2;
	public boolean powerOfImp = false;

	private ArrayList<Mob> visibleEnemies;

	public ArrayList<Mob> mindVisionEnemies = new ArrayList<>();

	public static class SuperstitionCounter{
		int cnt;

		public SuperstitionCounter(){
			cnt = 0;
		}

		public float briefRet(int exp){
			int m = 24 - 4 * hero.pointsInTalent(Talent.SUPERSTITION);
			cnt += exp;
			if(cnt >= m){
				// 这里原来写的是 cnt = m % cnt（取余写反了）：超出阈值后 cnt 停在 m 上，之后每次获得经验都给 1 点信仰。
				// 按描述「每获取 m 点经验 1 点信仰」：一次给够几个 m 就给几点，零头留到下次
				int gained = cnt / m;
				cnt = cnt % m;
				return gained;
			}
			return 0;
		}
	}
	public SuperstitionCounter superstitionCounter = null;

	public Hero() {
		super();

		HP = HT = 20;
		STR = STARTING_STR;

		critSkill = BASE_CRIT_SKILL;

		belongings = new Belongings( this );

		visibleEnemies = new ArrayList<>();
	}

	public void updateHT( boolean boostHP ){
		int curHT = HT;

		int growthFactor = 5;
		int initialHP = 20;
		int[] growth = heroClass.activeDefinition() == null ? null : heroClass.activeDefinition().baseHPGrowth();
		if (growth != null) {
			initialHP = growth[0];
			growthFactor = growth[1];
		}

		// 「强壮肉体」：+1 把月华的 18/4 恢复成标准的 20/5，+2 再额外 +1 成长。
		// 不能写在上面的判空块里：没有自定义成长的职业（如杂散，它也会投到这条天赋）
		// growth 为 null，整块被跳过，天赋点了也永远不生效。
		int strongBody = pointsInTalent(Talent.STRONG_BODY);
		if (strongBody > 0) {
			initialHP = Math.max(initialHP, 20);
			growthFactor = Math.max(growthFactor, 5);
			if (strongBody >= 2) growthFactor += 1;
		}


		HT = initialHP + growthFactor*(lvl-1) + HTBoost;
		if (buff(ScarBuff.class) != null) {
			HT += ScarBuff.MAX_HP_BONUS;
		}
		if (buff(BarkskinToyBuff.class) != null) {
			HT += BarkskinToyBuff.MAX_HP_BONUS;
		}
		float multiplier = RingOfMight.HTMultiplier(this);
		HT = Math.round(multiplier * HT);


		if (buff(ElixirOfMight.HTBoost.class) != null){
			HT += buff(ElixirOfMight.HTBoost.class).boost();
		}

		if (buff(Sprouted_Potato.Potato_Poison.class) != null){
			HT -= buff(Sprouted_Potato.Potato_Poison.class).level();
		}

		// DoggingDog on 20250914
		// 用 misc() / ring() 而不是字段：丢失背包期间没被保留的装备不生效
		if(belongings.misc() instanceof InversionBeta || belongings.ring() instanceof InversionBeta){
			HT = InversionBeta.betaHP(this);
		}
		HT = TieredToyEffects.adjustMaxHealth(HT);
		HT = Math.max(1, HT - resistHealth);

		if (boostHP){
			HP += Math.max(HT - curHT, 0);
		}

		HP = Math.min(HP, HT);
	}

	public int reduceLethalDamage(int damage) {
		if (TieredToyEffects.preventDeath(this, damage)) return HP - 1;
		return resistWithPainScar() ? 0 : damage;
	}

	public boolean resistWithPainScar() {
		int points = pointsInTalent(Talent.PAIN_SCAR);
		if (points == 0) {
			return false;
		}
		int healthCost = 25 - 5 * points;
		float rageCost = healthCost / 100f;
		Berserk rage = buff(Berserk.class);
		if (rage == null || rage.getPower() < rageCost || HT <= healthCost) {
			return false;
		}
		resistHealth += healthCost;
		HT -= healthCost;
		HP = Math.min(HP, HT);
		rage.reducePower(rageCost);
		GLog.n(Messages.get(Talent.PAIN_SCAR, "resistDeath"));
		return true;
	}


	public int STR() {
		int strBonus = 0;

		strBonus += RingOfMight.strengthBonus( this );

		AdrenalineSurge buff = buff(AdrenalineSurge.class);
		if (buff != null){
			strBonus += buff.boost();
		}



		return STR + strBonus + (ModState.has(belongings.armor(), ModType.EXOSKELETON) ? 1 : 0);
	}

	@Override
	public float critSkill(){
		if (RingOfTenacity.blocksRandomCrits(this)) return 0;
		float critbonus=0;

		if(!belongings.attackingWithCard && belongings.weapon() instanceof Taijutsu && critDamage()>=3f){
			return 100f;
		}

		if(!belongings.attackingWithCard && belongings.weapon() instanceof LongStick){
			float Boost = 0;
			if(Dungeon.hero!=null){
				Boost += Dungeon.hero.defenseSkill(null);
				Boost -= Dungeon.hero.lvl;
				Boost = Math.max(Boost,0);
				Boost = Math.min(100f,Boost);
			}
			critbonus += Boost;
		}

		Radish.GlobalCritChance globalCritChance = buff(Radish.GlobalCritChance.class);
		if(globalCritChance != null){
			critbonus += globalCritChance.critChance;
		}

		return super.critSkill() + 0.5f * (lvl - 1) + csBoost + critbonus;
	}

	@Override
	public float critDamage(){
		float cdbouns=0;
		cdbouns += RingOfConcentration.critDamgeBonus(this);

		float calm_bouns = 0;
		if(!belongings.attackingWithCard && buff(Calm.class)!=null){
			calm_bouns = 0.02f;
		}

		return Math.min(critDamage+cdbouns,critDamageCap) * ( 1 + calm_bouns * 100 * ((float) (HT-HP) /HT)) ;
	}

	public int critDamage_shown(){
		return (int)(100*critDamage());
	}

	private static final String CLASS       = "class";
	private static final String SUBCLASS    = "subClass";
	private static final String ABILITY     = "armorAbility";
	private static final String SKIN        = "skin";

	private static final String IMP_POWER     = "imp_power";

	private static final String ATTACK		= "attackSkill";
	private static final String DEFENSE		= "defenseSkill";
	private static final String STRENGTH	= "STR";
	private static final String LEVEL		= "lvl";
	private static final String EXPERIENCE	= "exp";
	private static final String EXP_REMAINDER = "exp_remainder";
	private static final String PAIN_SCAR_HEALTH = "pain_scar_health";
	private static final String HTBOOST     = "htboost";

	private static final String DEADKNGITH = "deadknight";
	private static final String CARD_DECK = "card_deck";
	private static final String PAINTED_ITEMS = "painted_items";
	private static final String JUST_MOVED = "just_moved";
	private static final String SUPERSTITION_CNT = "superstition_cnt";

	@Override
	public void storeInBundle( Bundle bundle ) {
		// Jumble 变身提交也使用此锁，避免存档抓到天赋/装备半提交状态。
		JumbleChangeBuff.STATE_LOCK.lock();
		try {
			super.storeInBundle( bundle );

			bundle.put( CLASS, heroClass.name() );
			bundle.put( SUBCLASS, subClass.name() );
			if (!paintedItems.isEmpty()) bundle.put(PAINTED_ITEMS, paintedItems.toArray(new String[0]));
			bundle.put( ABILITY, armorAbility );
			bundle.put( SKIN, skin );
			bundle.put( IMP_POWER, powerOfImp);
			Talent.storeTalentsInBundle( bundle, this );

			bundle.put( ATTACK, attackSkill );
			bundle.put( DEFENSE, defenseSkill );

			bundle.put( STRENGTH, STR );

			bundle.put( LEVEL, lvl );
			bundle.put( EXPERIENCE, exp );
			bundle.put( EXP_REMAINDER, expRemainder );
			bundle.put( JUST_MOVED, justMoved );
			bundle.put( "alchemy_energy", alchemyEnergy );
			bundle.put( "andromeda_foes", andromedaSeenFoes );
			bundle.put( "andromeda_ready_at", andromedaReadyAt );

			bundle.put( HTBOOST, HTBoost );
			bundle.put( PAIN_SCAR_HEALTH, resistHealth );

			bundle.put(DEADKNGITH, rectorDeadKngithDeadMode );

			belongings.storeInBundle( bundle );
			TalentRequirement.store(bundle, this);
			bundle.put( CARD_DECK, cardDeck );
			if (superstitionCounter != null) bundle.put( SUPERSTITION_CNT, superstitionCounter.cnt );
		} finally {
			JumbleChangeBuff.STATE_LOCK.unlock();
		}
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {

		lvl = bundle.getInt( LEVEL );
		exp = bundle.getInt( EXPERIENCE );
		expRemainder = bundle.getInt(EXP_REMAINDER);
		alchemyEnergy = bundle.getFloat( "alchemy_energy" );
		andromedaSeenFoes = bundle.getInt( "andromeda_foes" );
		andromedaReadyAt = bundle.getFloat( "andromeda_ready_at" );

		HTBoost = bundle.getInt(HTBOOST);
		resistHealth = bundle.getInt(PAIN_SCAR_HEALTH);

		rectorDeadKngithDeadMode = bundle.getBoolean(DEADKNGITH);

		super.restoreFromBundle( bundle );
		// 旧档的暴击率可能混有上次穿脱戒指时的等级和戒指加成。
		critSkill = BASE_CRIT_SKILL;

		heroClass = HeroClasses.fromSaveName(bundle.getString( CLASS ));
		subClass = savedSubClass(bundle, heroClass);
		paintedItems.clear();
		if (bundle.contains(PAINTED_ITEMS)) Collections.addAll(paintedItems, bundle.getStringArray(PAINTED_ITEMS));
		armorAbility = (ArmorAbility)bundle.get( ABILITY );
		skin = bundle.getInt( SKIN );
		powerOfImp = bundle.getBoolean(IMP_POWER);
		Talent.restoreTalentsFromBundle( bundle, this );

		// 星界沟通的计数器只在点天赋的那一刻创建，以前不进存档：读档后一直是 null，这一局剩下的时间里天赋不再给信仰。
		// 读档时按「有没有这个天赋」重建；旧存档没有这个键，从 0 开始攒
		if (hasTalent(Talent.SUPERSTITION)) {
			superstitionCounter = new SuperstitionCounter();
			if (bundle.contains(SUPERSTITION_CNT)) superstitionCounter.cnt = bundle.getInt(SUPERSTITION_CNT);
		}

		attackSkill = bundle.getInt( ATTACK );
		defenseSkill = bundle.getInt( DEFENSE );

		STR = bundle.getInt( STRENGTH );

		belongings.restoreFromBundle( bundle );
		cardDeck = (CardDeck) bundle.get( CARD_DECK );
		if (cardDeck != null) {
			cardDeck.migrateSpin(this);
			CardEffects.restoreStorage(this);
		}
		TalentRequirement.restore(bundle, this);
		if (skin == 6 && heroClass != HeroClasses.JUMBLE) JumbleTalents.migrate(this);
		if (heroClass == HeroClasses.CARDTRICKSTER) {
			if (cardDeck == null) {
				// 仅为没有牌组的旧档补发初始物品。已有牌组的玩家可能主动放下了抽卡器。
				cardDeck = CardDeck.starterDeck();
				if (belongings.getItem(CardDrawer.class) == null && !CardDeck.sealedInVault(this)) {
					new CardDrawer().collect(belongings.backpack);
				}
			} else if (cardDeck.held != null || cardDeck.drawCountThisCycle > 0 || cardDeck.cycles > 0) {
				// 旧版复活会丢失自动抽牌，只给已经用过的牌组补回。
				Buff.affect(this, CardAutoDraw.class);
			}
		}
		TalentRequirement.sync(this);
		HeldCardTracker.sync(this);
		// 手里剑和阎魔刀取决于上一步是否移动，读档本身不消耗这次机会。
		justMoved = bundle.getBoolean(JUST_MOVED);
	}

	private static HeroSubClass savedSubClass(Bundle bundle, HeroClass cls) {
		HeroSubClass saved = HeroSubClasses.fromSaveName(bundle.getString(SUBCLASS));
		if (cls == HeroClasses.JUMBLE && saved == HeroSubClasses.WARDEN && JumbleTalents.hasWardenPair(bundle)) {
			return HeroSubClasses.JUMBLE;
		}
		return saved;
	}

	public static void preview( GamesInProgress.Info info, Bundle bundle ) {
		info.level = bundle.getInt( LEVEL );
		info.str = bundle.getInt( STRENGTH );
		info.exp = bundle.getInt( EXPERIENCE );
		info.expRemainder = bundle.getInt(EXP_REMAINDER);
		info.hp = bundle.getInt( Char.TAG_HP );
		info.ht = bundle.getInt( Char.TAG_HT );
		info.shld = bundle.getInt( Char.TAG_SHLD );
		info.heroClass = HeroClasses.fromSaveName(bundle.getString( CLASS ));
		info.subClass = savedSubClass(bundle, info.heroClass);
		info.skin = bundle.getInt( SKIN );
		if (info.skin == 6 && info.heroClass != HeroClasses.JUMBLE) {
			info.heroClass = HeroClasses.JUMBLE;
			info.skin = 0;
			if (info.subClass != HeroSubClasses.NONE) info.subClass = HeroSubClasses.JUMBLE;
		}
		Belongings.preview( info, bundle );
	}

	public boolean hasTalent( Talent talent ){
		return pointsInTalent(talent) > 0;
	}

	public int pointsInTalent( Talent talent ){
		for (LinkedHashMap<Talent, Integer> tier : talents){
			for (Talent f : tier.keySet()){
				if (f == talent) return tier.get(f);
			}
		}
		return 0;
	}

	public void upgradeTalent( Talent talent ){
		boolean changed = false;
		for (LinkedHashMap<Talent, Integer> tier : talents){
			for (Talent f : tier.keySet()){
				if (f == talent){
					int cur = tier.get(f);
					if (cur < talent.maxPoints()){
						tier.put(talent, cur + 1);
						changed = true;
					}
				}
			}
		}
		if (changed) Talent.onTalentUpgraded(this, talent);
	}

	public int talentPointsSpent(int tier){
		int total = 0;
		for (int i : talents.get(tier-1).values()){
			total += i;
		}
		return total;
	}

	// 部分专精只有通用恶魔天赋。只限制当前能用的点数，保留等级和神意启发的奖励记录。
	public int talentPointCapacity(int tier){
		if (tier != 4 || !powerOfImp) return Integer.MAX_VALUE;
		return Talent.totalRanks(talents.get(tier-1).keySet());
	}

	public int talentPointsAvailable(int tier){
		if (lvl < (Talent.tierLevelThresholds[tier] - 1)
				|| (tier == 3 && subClass == HeroSubClasses.NONE)
				|| (tier == 4 && (armorAbility == null && !powerOfImp))) {
			return 0;
		}
		int earned = Math.min(lvl + 1, Talent.tierLevelThresholds[tier+1])
				- Talent.tierLevelThresholds[tier] + bonusTalentPoints(tier);
		return Math.min(earned, talentPointCapacity(tier)) - talentPointsSpent(tier);
	}

	public int bonusTalentPoints(int tier){
		int powerget=0;
		if (powerOfImp && tier == 4) powerget = IMP_BONUS_POINTS;
		if (lvl < (Talent.tierLevelThresholds[tier]-1)
				|| (tier == 3 && subClass == HeroSubClasses.NONE)
				|| (tier == 4 && (armorAbility == null && !powerOfImp))) {
			return 0;
		} else if (buff(PotionOfDivineInspiration.DivineInspirationTracker.class) != null
				&& buff(PotionOfDivineInspiration.DivineInspirationTracker.class).isBoosted(tier)) {
			return 2+powerget+diceMageFreeSchoolUpgrades(tier);
		} else {
			return powerget+diceMageFreeSchoolUpgrades(tier);
		}
	}

	// 骰子法师的免费学派升级计入 bonus，使 talentPointsAvailable(3) 的"消耗 vs 免费"结算正确
	private int diceMageFreeSchoolUpgrades(int tier){
		if (tier != 3 || subClass != HeroSubClasses.DICE_MAGE) return 0;
		MagicPoint mp = buff(MagicPoint.class);
		return mp == null ? 0 : mp.freeSchoolUpgrades();
	}

	public String className() {
		if (subClass != null && subClass != HeroSubClasses.NONE) return subClass.title();
		return heroClass.activeDefinition().heroName();
	}

	@Override
	public String name(){
		return className();
	}

	@Override
	public void hitSound(float pitch) {
		if (belongings.thrownWeapon != null) {
			belongings.thrownWeapon.hitSound(pitch);
		} else if (RingOfForce.getBuffedBonus(this, RingOfForce.Force.class) > 0) {
			super.hitSound( pitch * GameMath.gate( 0.75f, 1.25f - 0.025f*STR(), 1f) );
		} else if (belongings.weapon() != null) {
			belongings.weapon().hitSound(pitch);
		} else {
			super.hitSound(pitch * 1.1f);
		}
	}

	@Override
	public boolean blockSound(float pitch) {
		if ( belongings.weapon() != null && belongings.weapon().defenseFactor(this) >= 4 ){
			Sample.INSTANCE.play( Assets.Sounds.HIT_PARRY, 1, pitch);
			return true;
		}
		return super.blockSound(pitch);
	}

	public void live() {
		for (Buff b : buffs()){
			if (!b.revivePersists) b.detach();
		}
		if (hasTalent(Talent.HOLD_BREATH)) Buff.affect(this, Talent.HoldBreathTracker.class);
		if (hasTalent(Talent.SPELL_QUEUE)) Buff.affect(this, SpellQueue.imageListner.class);
		Buff.affect( this, Regeneration.class );
		Buff.affect( this, Hunger.class );



	}

	public int tier() {
		Armor armor = belongings.armor();
		if (armor instanceof ClassArmor){
			return 6;
		} else if (armor != null){
			return armor.tier;
		} else {
			return 0;
		}
	}

	public boolean shoot( Char enemy, MissileWeapon wep ) {

		this.enemy = enemy;
		boolean wasEnemy = enemy.alignment == Alignment.ENEMY
				|| (enemy instanceof Mimic && enemy.alignment == Alignment.NEUTRAL);

		boolean hit = wep.resolveShot(this, enemy, 1f);
		Invisibility.dispel();

		resolveThrownFocus(hit && enemy.alignment == Alignment.ENEMY);
		return hit;
	}

	// 投牌和投武共用屏息的消耗规则。未命中只抵消本次出手期间的自然积累。
	public void resolveThrownFocus(boolean hitEnemy) {
		Talent.HoldBreathTracker focus = buff(Talent.HoldBreathTracker.class);
		if (focus != null) {
			if (hitEnemy) focus.clear_cb();
			focus.reduce();
		}
	}

	@Override
	public int attackSkill( Char target ) {
		// 不指定目标时只看普通近战。投射物、卡牌和武技可能临时覆盖当前武器。
		KindOfWeapon wep = target == null ? belongings.equippedWeapon() : belongings.attackingWeapon();
		if (target == null && wep instanceof MissileWeapon) wep = null;

		float accuracy = 1;
		accuracy *= RingOfAccuracy.accuracyMultiplier( this );
		accuracy *= RingOfConcentration.accuracyMultiplier( this );

		accuracy *= 1f + strongmanDelayBonus(wep, target == null) * 0.5f;

		if (buff(Scimitar.SwordDance.class) != null){
			accuracy *= 1.50f;
		}

		if (isSphereSkin()){
			accuracy *= 1.2f;
		}
		if (isGamblerSkin()){
			accuracy *= 0.9f;
		}

		int spirit = LittleKnight.spiritAccuracy( this );
		if (wep != null) accuracy *= wep.accuracyFactor(this, target);
		int skill = (int)(attackSkill * accuracy);
		// 链枷旋转的无穷倍率转为整数后已是上限，再加骑士精神会溢出。
		return skill >= INFINITE_ACCURACY ? skill : skill + spirit;
	}

	// 与闪避一样显示普通掷骰的上限，不触发命中事件或对特定目标的伏击判定。
	public float currentAccuracy() {
		float value = attackSkill(null);
		return value >= INFINITE_ACCURACY ? value : Math.max(0, modifiedAccuracy(this, value));
	}

	// 以无特定攻击者的闪避上限为准。机械敌人等条件加成仍在命中事件里判定。
	public float currentEvasion() {
		float value = DwarfMech.Shredded.adjust(this, defenseSkill(null));
		return value >= INFINITE_EVASION ? value : Math.max(0, modifiedEvasion(this, null, value));
	}

	@Override
	public int defenseSkill( Char enemy ) {

		if (buff(Combo.ParryTracker.class) != null){
			if (enemy != null && canAttack(enemy) && !isCharmedBy(enemy)){
				Buff.affect(this, Combo.RiposteTracker.class).enemy = enemy;
			}
			return INFINITE_EVASION;
		}

		if (buff(RoundShield.GuardTracker.class) != null){
			return INFINITE_EVASION;
		}

		float evasion = defenseSkill;

		evasion *= RingOfEvasion.evasionMultiplier( this );

		if (buff(Talent.RestoredAgilityTracker.class) != null){
			if (pointsInTalent(Talent.LIQUID_AGILITY) == 1){
				evasion *= 4f;
			} else if (pointsInTalent(Talent.LIQUID_AGILITY) == 2){
				return INFINITE_EVASION;
			}
		}

		if (buff(Quarterstaff.DefensiveStance.class) != null){
			evasion *= 3;
		}

		FogSword.ActBless fog = buff(FogSword.ActBless.class);
		if (fog != null) evasion *= 1f + fog.evasionBonus() / 100f;

		if (paralysed > 0) {
			evasion /= 2;
		}

		if (belongings.armor() != null) {
			evasion = belongings.armor().evasionFactor(this, evasion);
		}

		int value = Math.round(evasion) + LittleKnight.spiritEvasion(this);
		SecondaryArmor secondary = belongings.secondaryArmor();
		if (secondary != null) {
			int missing = secondary.STRReq() - STR();
			if (missing > 0) value = Math.max(0, value - 2 * missing);
		}

		return value;
	}

	@Override
	public String defenseVerb() {
		// 普通攻击和单独判定闪避的法术都会经过这里，招架提前返回也只触发一次。
		if (belongings.equippedWeapon() instanceof FogSword) {
			Buff.affect(this, Invisibility.class, 1f);
		}

		Combo.ParryTracker parry = buff(Combo.ParryTracker.class);
		if (parry != null){
			parry.parry();
			return Messages.get(Monk.class, "parried");
		}

		if (buff(RoundShield.GuardTracker.class) != null){
			buff(RoundShield.GuardTracker.class).hasBlocked = true;
			BuffIndicator.refreshHero();
			Sample.INSTANCE.play(Assets.Sounds.HIT_PARRY, 1, Random.Float(0.96f, 1.05f));
			return Messages.get(RoundShield.GuardTracker.class, "guarded");
		}

		return super.defenseVerb();
	}

	@Override
	public int drRoll() {
		int dr = super.drRoll();


		if (hasTalent(Talent.HOLD_FAST)){
			int drBouns = Random.NormalIntRange(0, 2* pointsInTalent(Talent.HOLD_FAST));
			if(buff(Chill.class) != null || buff(Frost.class) != null || buff(Slow.class) != null || Roots.entangled(this) || buff(Paralysis.class) != null || buff(Cripple.class) != null){
				dr += drBouns * 3;
			}else{
				dr += drBouns;
			}
		}

		if (hasTalent(Talent.MOVING_DEFENSE) && pointsInTalent(Talent.MOVING_DEFENSE)>3)
			if (shielding()>0)
				dr+=Random.NormalIntRange(2,8);

		if(hero.belongings.weapon() instanceof CircleSword){
			dr = 0;
		} else if (belongings.armor() != null) {
			RiverCrystal glass = belongings.getItem(RiverCrystal.class);
			int rolls = glass == null ? 1 : glass.judgeTimes();
			int armDr = Integer.MAX_VALUE;
			for (int i = 0; i < rolls; i++) {
				armDr = Math.min(armDr, Char.combatRoll(belongings.armor().DRMin(), belongings.armor().DRMax()));
			}
			if (STR() < belongings.armor().STRReq()) {
				armDr -= 2 * (belongings.armor().STRReq() - STR());
			}
            if (armDr > 0) dr += armDr + Resonance.bonus(this, armDr);
            dr += CloakOfShadows.darkArmorRoll(this);
        }
		// 次要护甲过重只影响闪避和特殊效果，仍提供面板格挡。
		SecondaryArmor sa = belongings.secondaryArmor();
		if (sa != null) dr += Char.combatRoll(sa.DRMin(), sa.DRMax());

		dr += ShieldToyBuff.getDRBonus();

		if (belongings.weapon() != null)  {
			int wepDr = Char.combatRoll( 0 , belongings.weapon().defenseFactor( this ) );
			if (STR() < ((Weapon)belongings.weapon()).STRReq()){
				wepDr -= 2*(((Weapon)belongings.weapon()).STRReq() - STR());
			}
			if (wepDr > 0) dr += wepDr;
		}

		// DoggingDog on 20250914
		if(belongings.ring() instanceof InversionBeta || belongings.misc() instanceof InversionBeta){
			dr = InversionBeta.betaDR(this);
		}

		return dr + LittleKnight.spiritArmor( this );
	}

	@Override
	public int damageRoll() {
		return damageRoll(false);
	}

	public int projectileDamageRoll() {
		return damageRoll(true);
	}

	private int damageRoll(boolean sample) {
		RiverCrystal glass = belongings.getItem(RiverCrystal.class);
		KindOfWeapon wep = isGamblerSkin() || glass != null ? belongings.attackingWeapon() : belongings.weapon();
		int dmg;
		if (!(wep instanceof MissileWeapon) && CardDrawer.limitsMelee(this)) {
			dmg = Random.NormalIntRange(1, Math.max(STR() - 8, 1));
		} else if (wep!=null){
			// 塑形玻璃只筛选基础掷点，不能在命中后覆盖暴击、攻防特效和天赋加成。
			int rolls = glass == null ? 1 : glass.judgeTimes();
			if (isGamblerSkin()) {
				int max = wep instanceof MissileWeapon ? ((MissileWeapon)wep).maxForRoll(this) : wep.max();
				dmg = Integer.MAX_VALUE;
				for (int i = 0; i < rolls; i++) {
					int roll = Random.Int(10);
					dmg = Math.min(dmg, roll < 2 ? 1 : roll < 6 ? max / 2 : max);
				}
				if (!sample) wep.recordWeaponRoll(1, max, dmg);
			} else {
				dmg = sample ? wep.sampleDamageRoll(this, rolls) : wep.lowestDamageRoll(this, rolls);
			}
			if (!(wep instanceof MissileWeapon)) {
				dmg += RingOfForce.armedDamageBonus(this);
				if (hasTalent(Talent.DEVASTATE)){
					if (buff(Combo.class)!=null){
						int c=Math.min(buff(Combo.class).getComboCount(),10);
						dmg+=Random.NormalIntRange(0,pointsInTalent(Talent.DEVASTATE)*c);
					}
				}
			}
		} else {
			dmg = RingOfForce.damageRoll(this);
		}
		if (LittleKnight.shieldPoke( this )) {
			dmg = LittleKnight.pokeDamage( this );
		}
		dmg += LittleKnight.spiritDamage( this );

		dmg += (int) (dmg * strongmanDelayBonus(belongings.attackingWeapon(), false) * 0.33f);

		if (heroClass != HeroClasses.CARDTRICKSTER) {
			int empowerment = pointsInTalent(Talent.BLANK_EMPOWERMENT);
			if (empowerment == 1) dmg += Random.NormalIntRange(0, 1);
			else if (empowerment >= 2) dmg += Random.NormalIntRange(1, 2);
			if (wep instanceof MissileWeapon) {
				int wind = pointsInTalent(Talent.BORROW_WIND_CUT);
				if (wind == 1) dmg += Random.NormalIntRange(1, 3);
				else if (wind >= 2) dmg += Random.NormalIntRange(3, 3);
			}
		}


		dmg = Math.round(dmg
				* IronHeartBuff.getDamageMultiplier()
				* ClumsyShoesBuff.getDamageMultiplier()
				* WhetstoneBuff.getDamageMultiplier());

		if (dmg < 0) dmg = 0;

		// 次要护甲的增减伤在怪物受伤入口统一结算（SecondaryArmor.procMobDamage），
		// 这里再算一遍会让近战重复吃加成。

		return dmg;
	}

	@Override
	public float speed() {

		float speed = super.speed();

		if (isSphereSkin()) speed *= 1.2f;

		speed *= RingOfHaste.speedMultiplier(this);

		for (ChampionHero buff : buffs(ChampionHero.class)){
			speed *= buff.speedFactor();
		}

		AshKing.FatalBladeForm fatalBlade = buff(AshKing.FatalBladeForm.class);
		if (fatalBlade != null && fatalBlade.hasEnemyNearby) {
			speed *= 2f;
		}

		if(Dungeon.hero.pointsInTalent(Talent.LAND_HEART)>=1) {
			if (hero.buff(Talent.HIGHGRSS_SPEED.class) != null){
				speed *= 1.5f;
			}
		}

		if(Dungeon.level.map[pos] == Terrain.HOLY_LAND && Dungeon.hero.pointsInTalent(Talent.SKY_TOWER)>=2){
			speed *= 1.25f;
		}

		if (belongings.armor() != null) {
			speed = belongings.armor().speedFactor(this, speed);
		}

		speed *= ClumsyShoesBuff.getSpeedMultiplier();

		Momentum momentum = buff(Momentum.class);
		if (momentum != null){
			((HeroSprite)sprite).sprint( momentum.freerunning() ? 1.5f : 1f );
			speed *= momentum.speedMultiplier();
		} else {
			((HeroSprite)sprite).sprint( 1f );
		}

		if (hasTalent(Talent.BRISK_PACE)){
			speed*=(1+0.025f*pointsInTalent(Talent.BRISK_PACE)*visibleEnemies());
		}

		NaturesPower.naturesPowerTracker natStrength = buff(NaturesPower.naturesPowerTracker.class);
		if (natStrength != null){
			speed *= (2f + 0.25f*pointsInTalent(Talent.GROWING_POWER));
		}

		speed = AscensionChallenge.modifyHeroSpeed(speed);

		if (buff(DarkCoat.myPace.class)!=null) speed=Math.max(1f,speed);

		return speed;

	}

	@Override
	public boolean canSurpriseAttack(){
		KindOfWeapon w = belongings.attackingWeapon();
		if (!(w instanceof Weapon))             return true;

		if (STR() < ((Weapon)w).STRReq())       return false;
		if (w instanceof Flail)                 return false;

		return super.canSurpriseAttack();
	}

	// 怪物能否偷袭英雄：攻击者不在英雄当前视野内（如门后/黑暗中）即视为偷袭。
	// 只影响命中判定与感叹号特效，不改变英雄的防御/DR。
	public boolean surprisedBy( Char enemy ) {
		return enemy instanceof Mob
				&& Dungeon.level != null
				&& fieldOfView != null
				&& fieldOfView.length == Dungeon.level.length()
				&& !fieldOfView[enemy.pos];
	}

	public boolean canAttack(Char enemy){
		return canAttack(enemy, 0);
	}

	public boolean needsLongHandle(Char enemy, Item weapon) {
		int bonus = ModEffects.reachBonus(weapon);
		return bonus > 0 && !Dungeon.level.adjacent(pos, enemy.pos)
				&& !canAttack(enemy, -bonus) && canAttack(enemy);
	}

	private boolean canAttack(Char enemy, int reachAdjustment){
		if (enemy == null || pos == enemy.pos || !Actor.chars().contains(enemy)) {
			return false;
		}

		for (ChampionHero buff : buffs(ChampionHero.class)){
			if (buff.canAttackWithExtraReach( enemy )){
				return true;
			}
		}

		AshKing.HolyLanceForm holyLance = buff(AshKing.HolyLanceForm.class);
		if (holyLance != null && Dungeon.level.distance(pos, enemy.pos) <= 2) {
			return true;
		}

		if (Dungeon.level.adjacent(pos, enemy.pos)) {
			return true;
		}

		int polearmReach = PolearmBuff.getReachBonus();
		if (polearmReach > 0 && Dungeon.level.distance(pos, enemy.pos) <= 1 + polearmReach) {
			return true;
		}

		KindOfWeapon wep = belongings.attackingWeapon();
		return wep != null && (Seeking.canPursue(this, enemy) || wep.canReach(this, enemy.pos, reachAdjustment));
	}

	private float strongmanDelayBonus(KindOfWeapon weapon, boolean preview) {
		int rank = pointsInTalent(Talent.STRONGMAN);
		if (rank == 0) return 0;
		// 命中与伤害只读取攻击耗时，不能提前消耗手起刀落。
		return Math.max(0f, attackDelayWithWindup(weapon, preview) - 1f) * rank;
	}

	public float attackDelayWithWindup(KindOfWeapon weapon, boolean preview) {
		float delay = attackDelayBeforeKill(weapon, preview);
		return weapon instanceof KillBoatSword ? delay + 1f : delay;
	}

	public float attackDelay() {
		return applyLethalMomentum(attackDelayBeforeKill());
	}

	public float applyLethalMomentum(float delay) {
		Talent.LethalMomentumTracker tracker = buff(Talent.LethalMomentumTracker.class);
		if (tracker == null) return delay;
		tracker.detach();
		return Math.max(0f, delay - (pointsInTalent(Talent.LETHAL_MOMENTUM) >= 2 ? 1.5f : 1f));
	}

	public float attackDelayBeforeKill() {
		return attackDelayBeforeKill(belongings.attackingWeapon(), false);
	}

	private float attackDelayBeforeKill(KindOfWeapon weapon, boolean preview) {
		if (LittleKnight.pokeIsPlain( this )) {
			return 1f;
		}

		// 持武器时，武器和弹药的 delayFactor 已结算狂怒与剑舞。
		float speed = weapon == null ? RingOfFuror.attackSpeedMultiplier(this) : 1f;
		speed *= OakAura.attackSpeedMultiplier(this);

		if (hasTalent(Talent.BOW_DULES) && (buff(SnipersMark.class) != null
				|| Dungeon.level != null && Dungeon.level.mobs.stream().anyMatch(
						mob -> mob.isAlive() && mob.buff(SnipersMark.class) != null))) {
			speed += 0.5f;
		}

		if (weapon == null && buff(Scimitar.SwordDance.class) != null) {
			speed += 0.6f;
		}

		float delay = 1f;
		if (weapon != null) {
			delay = preview && weapon instanceof Weapon
					? ((Weapon) weapon).delayFactor(this, true) : weapon.delayFactor(this);
		}

		// DoggingDog on 20250520
		// 用 armor() 而不是字段：丢失背包期间没被保留的护甲不生效
		if (Armor.baseOf(belongings.armor()) instanceof Showdarker) {
			delay /= (2f + 0.25f * belongings.armor().buffedLvl());
		}

		if ( buff(Adrenaline.class) != null) delay /= 1.5f;

		delay *= PolearmBuff.getAttackDelayMultiplier();
		speed *= IronHeartBuff.getAttackSpeedMultiplier();

		if(hero != null){
			int t_lvl = hero.pointsInTalent(Talent.AVATAR);
			t_lvl = Math.max(0,t_lvl-1);
			speed *= (1f + ((float) t_lvl)/3);
		}

		return delay / speed;
	}

	@Override
	public void spend( float time ) {
		justMoved = false;
		super.spend(time);
	}

	@Override
	public void spendConstant(float time) {
		justMoved = false;
		super.spendConstant(time);
	}

	public void spendAndNextConstant(float time ) {
		busy();
		spendConstant( time );
		next();
	}

	public void spendAndNext( float time ) {
		busy();
		spend( time );
		next();
	}

	// 粘液倒计时用的时钟（上次扣到的绝对游戏时间）；不存档，读档 / 换层后重新对齐
	private float slimeClock = -1f;

	private boolean returningFromPit;

	@Override
	public boolean act() {
		// 本层坠回只等位移动画结束，不重复触发按行动计数的附魔和天赋。
		if (returningFromPit) {
			returningFromPit = false;
			if (isAlive()) ready();
			return false;
		}

		EventManager.emit(new HeroActEvent(this));
		if (pendingTalentRequirements) TalentRequirement.sync(this);

		Radish radish = hero.belongings.getItem(Radish.class);
		Radish.GlobalCritChance globalCritChance = hero.buff(Radish.GlobalCritChance.class);
		if(radish != null && globalCritChance == null){
			Buff.affect(hero, Radish.GlobalCritChance.class);
		}
		// 完整视野观察也会更新英雄自己的视野引用。
		fieldOfView = Dungeon.level.heroFOV;

		//粘液逻辑
		// 说明写的是「还有 N 回合」：按经过的游戏时间扣，而不是按 act() 被调用的次数扣
		// （一次攻击 / 每走一步都会多调一次 act()）。Statistics.duration + Actor.now() 不受存档时 Actor.fixTime() 影响。
		float turnTime = Statistics.duration + Actor.now();
		if (slimeClock < 0 || turnTime < slimeClock) slimeClock = turnTime;
		int slimeTicks = (int)(turnTime - slimeClock);
		slimeClock += slimeTicks;
		ArrayList<Frog.PoulWater> poulWaters = hero.belongings.getAllItems(Frog.PoulWater.class);
		if(poulWaters != null){
			for (Frog.PoulWater w : poulWaters.toArray(new Frog.PoulWater[0])) {
				if(w.cooldown >0){
					w.cooldown -= slimeTicks;
				}
				if(w.cooldown <= 0){
					w.detach(hero.belongings.backpack);
					// 粘液干涸脱落：连带着把身上的护盾清空，并留下 1 点伤害。
					// 只清数值、不强制 detach，护盾类 buff 各自的生命周期保持原样。
					int shieldLost = 0;
					for (ShieldBuff s : new ArrayList<>(hero.buffs(ShieldBuff.class))) {
						shieldLost += s.shielding();
						s.decShield(s.shielding());
					}
					if (shieldLost > 0) {
						GLog.w(Messages.get(w, "fade"));
					}
					hero.damage(DamageInfo.physicalNoArmor(1, w));
					// 这 1 点伤害能杀死只剩 1 血的英雄。伤害来源自己负责死亡结算（其它自伤来源都是这么做的），
					// 以前这里没有：这一局不进排行榜，也没有任何死亡提示。结算后不再处理剩下的粘液，免得重复结算
					if (!isAlive()) {
						Dungeon.fail(w);
						GLog.n(Messages.get(this, "slime_death"));
						// 英雄死在自己的 act() 中途：到此为止，不再往下走到 ready()。
						// 否则死掉的英雄又回到「可操作」状态（地图还能点、只看 ready 的按钮还能按）
						ready = false;
						return false;
					}
				}
			}
		}


		SmallWoodenCross smallWoodenCross = hero.belongings.getItem(SmallWoodenCross.class);
		if (smallWoodenCross != null && Dungeon.smwcLevel()) {
			if(!Statistics.RectorGetHP){
				Buff.affect(hero, VitaeBuff.class).addVitae(6);
				Statistics.RectorGetHP = true;
				GLog.p(Messages.get(smallWoodenCross, "bless"));
			}
		}

		if (hero.hasTalent(Talent.GOD_BODY)){
			for (Buff buff : hero.buffs()) {
				if (buff.type == Buff.buffType.NEGATIVE && buff.isAboutToEnd(-1f) && buff instanceof Corrosion) {
					buff.detach();
				} else if (buff.type == Buff.buffType.NEGATIVE && buff.isAboutToEnd(Dungeon.hero.pointsInTalent(Talent.GOD_BODY) == 2 ? 1f : 0f)) {
					buff.detach();
				}
			}
		}

		if (buff(Endure.EndureTracker.class) != null){
			buff(Endure.EndureTracker.class).endEnduring();
		}

		// 换装后先更新视距，避免敌人列表和依赖可见敌人数的装备沿用上一回合的范围。
		boolean rangeChanged = updateViewDistance();
		if (!ready || rangeChanged) {
			if (rangeChanged || !resting || buff(MindVision.class) != null || buff(Awareness.class) != null || Dungeon.hero.hasTalent(Talent.SOUL_NOWIFI)) {
				Dungeon.observe();
			} else {
				Dungeon.level.updateFieldOfView(this, fieldOfView);
			}
		}

		checkVisibleMobs();
		int hideRank = pointsInTalent(Talent.HIDE_IN_CROWD);
		if (hideRank > 0 && visibleEnemies() >= 6 - hideRank && buff(Talent.HideInCrowdCooldown.class) == null) {
			Buff.affect(this, Invisibility.class, 7f);
			Buff.affect(this, Talent.HideInCrowdCooldown.class, 50f);
		}

		// 使用本回合更新后的视野。卸下或力量不足时清掉旧计数，保留冷却。
		if (belongings.secondaryArmor() instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.Andromeda
				&& STR() >= belongings.secondaryArmor().STRReq()) {
			if (visibleEnemies() >= 3 && andromedaSeenFoes < 3 && turnTime >= andromedaReadyAt) {
				GLog.w(Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.Andromeda.class, "warning"));
				andromedaReadyAt = turnTime + 30;
			}
			andromedaSeenFoes = visibleEnemies();
		} else {
			andromedaSeenFoes = 0;
		}

		BuffIndicator.refreshHero();
		BuffIndicator.refreshAllBosses();

		if (animationBusy) {
			return false;
		}

		if (paralysed > 0) {

			curAction = null;

			spendAndNext( TICK );
			return false;
		}

		// 连续行走和休息途中也可能有敌人进入攻击范围。
		if ((curAction != null || resting) && Muramasa.refresh(this)
				&& (!(curAction instanceof HeroAction.Attack)
				|| !Muramasa.canStrike(this, ((HeroAction.Attack) curAction).target))) {
			resting = false;
			curAction = null;
			Muramasa.warn();
		}
		boolean actResult;

		if (curAction == null) {

			if (resting) {
				if (isSphereSkin()){
					sphereRotateWhileWaiting( Math.min( sphereRotationTime( 0f ), TIME_TO_REST ) );
				}
				spendConstant( TIME_TO_REST );
				next();
			} else {
				ready();
			}

			if(Actor.now() == 0){
				if (buff(Foresight.class) != null){
					search(false);
				} else if (buff(TalismanOfForesight.Foresight.class) != null){
					buff(TalismanOfForesight.Foresight.class).checkAwareness();
				}
			}

			actResult = false;

		} else {

			resting = false;

			ready = false;

			if (curAction instanceof HeroAction.Move) {
				actResult = actMove( (HeroAction.Move)curAction );

			} else if (curAction instanceof HeroAction.Interact) {
				actResult = actInteract( (HeroAction.Interact)curAction );

			} else if (curAction instanceof HeroAction.Buy) {
				actResult = actBuy( (HeroAction.Buy)curAction );

			}else if (curAction instanceof HeroAction.PickUp) {
				actResult = actPickUp( (HeroAction.PickUp)curAction );

			} else if (curAction instanceof HeroAction.OpenChest) {
				actResult = actOpenChest( (HeroAction.OpenChest)curAction );

			} else if (curAction instanceof HeroAction.Unlock) {
				actResult = actUnlock((HeroAction.Unlock) curAction);

			} else if (curAction instanceof HeroAction.Mine) {
				actResult = actMine( (HeroAction.Mine)curAction );

			}else if (curAction instanceof HeroAction.LvlTransition) {
				actResult = actTransition( (HeroAction.LvlTransition)curAction );

			} else if (curAction instanceof HeroAction.EnterDoor) {
				actResult = actEnterDoor( (HeroAction.EnterDoor)curAction );

			} else if (curAction instanceof HeroAction.Attack) {
				actResult = actAttack( (HeroAction.Attack)curAction );

			} else if (curAction instanceof HeroAction.Alchemy) {
				actResult = actAlchemy( (HeroAction.Alchemy)curAction );

			} else {
				actResult = false;
			}
		}

		if(hasTalent(Talent.BARKSKIN) && Dungeon.level.map[pos] == Terrain.FURROWED_GRASS){
			Barkskin.grant(this, lvl * pointsInTalent(Talent.BARKSKIN) / 2, Barkskin.Source.WARDEN);
		}

		return actResult;
	}

	public void busy() {
		ready = false;
	}

	// 不推进回合；演出完成回调必须调用 finishAnimationNoTime，解除行动阻塞。
	public void playAnimationNoTime( Callback startAnim ) {
		ready = false;
		animationBusy = true;
		if (startAnim != null) startAnim.call();
	}

	public void finishAnimationNoTime() {
		animationBusy = false;
		ready();
	}

	// 楼层和状态改变后，在首次观察前合并主手明灯，避免短暂显示基础视野。
	public boolean updateViewDistance() {
		if (Dungeon.level == null) return false;
		int distance = Dungeon.level.viewDistance;
		if (buff(Light.class) != null) distance = Math.max(distance, Light.DISTANCE);
		KindOfWeapon main = belongings.equippedWeapon();
		if (main instanceof Weapon && ((Weapon) main).hasEnchant(Lamp.class, this) && buff(Blindness.class) == null) {
			distance += Lamp.viewBonus((Weapon) main, this);
		}
		if (viewDistance == distance) return false;
		viewDistance = distance;
		return true;
	}

	public void ready() {
		if (sprite.looping()) sprite.idle();
		curAction = null;
		damageInterrupt = true;
		waitOrPickup = false;
		ready = true;
		canSelfTrample = true;

		// 不耗时换装可能直接回到就绪状态，不经过下一次 act。
		if (updateViewDistance()) {
			Dungeon.observe();
			if (fieldOfView == Dungeon.level.heroFOV) checkVisibleMobs();
		}
		AttackIndicator.updateState();

		Muramasa.refresh(this);
		// 列表等待本回合结束，期间遇袭或发现新敌人就取消。
		if (pickupWindowCell >= 0) {
			int cell = pickupWindowCell;
			pickupWindowCell = -1;
			Heap heap = Dungeon.level == null ? null : Dungeon.level.heaps.get(cell);
			if (heap != null && !heap.isEmpty() && heap.type == Heap.Type.HEAP) {
				int revision = pickupRevision;
				Game.runOnRenderThread(() -> {
					if (canSelectPickup(heap, cell, revision)) {
						GameScene.show(new WndHeapSelect(Hero.this, heap, cell, revision));
					}
				});
			}
		}

		GameScene.ready();
		if (Dungeon.level instanceof VaultLevel && HP * 3 < HT) ((VaultLevel) Dungeon.level).warnInjured();

		// 推进附魔：待处理的突进询问
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Propulsion.onHeroReady( this );
		// 脉冲附魔：装备期间即开始计时
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Pulse.onHeroReady( this );
	}

	public void interrupt() {
		if (isAlive() && curAction != null &&
				((curAction instanceof HeroAction.Move && curAction.dst != pos) ||
						(curAction instanceof HeroAction.LvlTransition))) {
			lastAction = curAction;
		}
		curAction = null;
		GameScene.resetKeyHold();
		resting = false;
	}

	public void resume() {
		curAction = lastAction;
		lastAction = null;
		damageInterrupt = false;
		next();
	}

	private boolean canSelfTrample = false;
	public boolean canSelfTrample(){
		return canSelfTrample && !rooted && !flying &&
				(Dungeon.level.map[pos] == Terrain.HIGH_GRASS ||
						(heroClass != HeroClasses.HUNTRESS && Dungeon.level.map[pos] == Terrain.FURROWED_GRASS) ||
						Dungeon.level.plants.get(pos) != null);
	}

	private boolean actMove( HeroAction.Move action ) {

		if (getCloser( action.dst )) {
			canSelfTrample = false;
			return true;

		} else if (pos == action.dst && canSelfTrample()){
			canSelfTrample = false;
			Dungeon.level.pressCell(pos);
			spendAndNext( 1 / speed() );
			return false;
		} else {
			ready();
			return false;
		}
	}

	private boolean actInteract( HeroAction.Interact action ) {

		Char ch = action.ch;

		if (ch.isAlive() && ch.canInteract(this)) {

			ready();
			sprite.turnTo( pos, ch.pos );
			return ch.interact(this);

		} else {

			if (fieldOfView[ch.pos] && getCloser( ch.pos )) {

				return true;

			} else {
				ready();
				return false;
			}

		}
	}

	private boolean actBuy( HeroAction.Buy action ) {
		int dst = action.dst;
		if (pos == dst) {

			ready();

			Heap heap = Dungeon.level.heaps.get( dst );
			if (heap != null && heap.type == Type.FOR_SALE && heap.size() == 1) {
				Game.runOnRenderThread(new Callback() {
					@Override
					public void call() {
						GameScene.show( new WndTradeItem( heap ) );
					}
				});
			}

			return false;

		} else if (getCloser( dst )) {

			return true;

		} else {
			ready();
			return false;
		}
	}

	private boolean actAlchemy( HeroAction.Alchemy action ) {
		int dst = action.dst;
		if (Dungeon.level.distance(dst, pos) <= 1) {

			ready();

			AlchemistsToolkit.kitEnergy kit = buff(AlchemistsToolkit.kitEnergy.class);
			if (kit != null && kit.isCursed()){
				GLog.w( Messages.get(AlchemistsToolkit.class, "cursed"));
				return false;
			}

			AlchemyScene.clearToolkit();
			ShatteredPixelDungeon.switchScene(AlchemyScene.class);
			return false;

		} else if (getCloser( dst )) {

			return true;

		} else {
			ready();
			return false;
		}
	}

	// 即使等待或拾取失败，也要消耗一次行动时间。
	public boolean waitOrPickup = false;

	//多物品堆拾取：弹出选择窗口后记录玩家选中的物品，抵达后拾取该物品
	public Item pendingPickupItem = null;

	private int pickupWindowCell = -1;
	private volatile int pickupRevision;

	// 同时取消等待中的下一次选择、已排队的渲染回调和已打开的列表。
	public void interruptPickup() {
		pickupWindowCell = -1;
		pickupRevision++;
	}

	public boolean canSelectPickup(Heap heap, int cell, int revision) {
		return pickupRevision == revision && this == Dungeon.hero && pos == cell && isAlive()
				&& Dungeon.level != null && Dungeon.level.heaps.get(cell) == heap
				&& heap.type == Heap.Type.HEAP && !heap.isEmpty() && SPDSettings.pickupPrompt();
	}

	private boolean actPickUp( HeroAction.PickUp action ) {
		int dst = action.dst;
		Heap heap = Dungeon.level.heaps.get(dst);
		Wheelchair chair = pos == dst ? null : Wheelchair.withinReach(this, heap);
		if (pos == dst || chair != null) {
			if (heap != null) {
				Item item = chair;
				boolean windowPick = false;
				//商品堆最底下那件要花钱买，这里永远不捡它，只捡叠在它上面的东西
				Item forSale = heap.forSaleItem();
				if (pendingPickupItem != null) {
					//从选择窗口记录中取出选中的物品（堆可能已变化，找不到则回退到堆顶）
					if (item == null && pendingPickupItem != forSale && heap.items.contains(pendingPickupItem)) {
						item = pendingPickupItem;
						windowPick = true;
					}
					pendingPickupItem = null;
				}
				if (item == null && !heap.isEmpty()) {
					//多物品堆自动拾取：弹出选择窗口，选择要自动拾取哪个物品
					//商品堆不弹窗：窗口会把商品也列出来，改为从上往下一件件捡
					if (heap.size() > 1 && forSale == null && SPDSettings.pickupPrompt()) {
						pickupWindowCell = pos;
						ready();
						return false;
					}
					item = heap.peek();
				}
				int revision = pickupRevision;
				if (heap.isEmpty() || item == forSale) {
					ready();
				} else if (item.doPickUp(this, dst)) {
					heap.pickUp(item);

					if (windowPick && revision == pickupRevision && !heap.isEmpty() && SPDSettings.pickupPrompt()) {
						pickupWindowCell = pos;
					} else {
						pickupWindowCell = -1;
					}

					if (item instanceof Dewdrop
							|| item instanceof TimekeepersHourglass.sandBag
							|| item instanceof DriedRose.Petal
							|| item instanceof Key
							|| (item instanceof DwarfToken && Imp.Quest.mirrorUsed)
							|| item instanceof Guidebook) {
					} else if (item instanceof DarkGold) {
						DarkGold existing = belongings.getItem(DarkGold.class);
						if (existing != null){
							if (existing.quantity() >= 40) {
								GLog.p(Messages.get(DarkGold.class, "you_now_have", existing.quantity()));
							} else {
								GLog.i(Messages.get(DarkGold.class, "you_now_have", existing.quantity()));
							}
						}
					} else {

						boolean important = item.unique && item.isIdentified() &&
								(item instanceof Scroll || item instanceof Potion);
						if (important) {
							GLog.p( Messages.capitalize(Messages.get(this, "you_now_have", item.name())) );
						} else {
							GLog.i( Messages.capitalize(Messages.get(this, "you_now_have", item.name())) );
						}
					}

					curAction = null;
				} else {

					if (waitOrPickup) {
						spendAndNextConstant(TIME_TO_REST);
					}

					// 拾取失败仍允许通过脚下的楼梯。
					if (dst == pos && Dungeon.level.getTransition(pos) != null){
						throwItems();
					} else {
						heap.sprite.drop();
					}

					if (item instanceof Dewdrop
							|| item instanceof TimekeepersHourglass.sandBag
							|| item instanceof DriedRose.Petal
							|| item instanceof Key) {
					} else {
						GLog.newLine();
						GLog.n(Messages.capitalize(Messages.get(this, "you_cant_have", item.name())));
					}

					ready();
				}
			} else {
				ready();
			}

			return false;

		} else if (getCloser( dst )) {

			return true;

		} else {
			ready();
			return false;
		}
	}

	private boolean actOpenChest( HeroAction.OpenChest action ) {
		int dst = action.dst;
		if (Dungeon.level.adjacent( pos, dst ) || pos == dst) {
			path = null;

			Heap heap = Dungeon.level.heaps.get( dst );
			if (heap != null && (heap.type != Type.HEAP && heap.type != Type.FOR_SALE)) {

				if ((heap.type == Type.LOCKED_CHEST && Notes.keyCount(new GoldenKey(Dungeon.depth)) < 1)
						|| (heap.type == Type.CRYSTAL_CHEST && Notes.keyCount(new CrystalKey(Dungeon.depth)) < 1)){

					GLog.w( Messages.get(this, "locked_chest") );
					ready();
					return false;

				}

				switch (heap.type) {
					case TOMB:
						Sample.INSTANCE.play( Assets.Sounds.TOMB );
						PixelScene.shake( 1, 0.5f );
						break;
					case SKELETON:
					case REMAINS:
						break;
					default:
						Sample.INSTANCE.play( Assets.Sounds.UNLOCK );
				}

				sprite.operate( dst );

			} else {
				ready();
			}

			return false;

		} else if (getCloser( dst )) {

			return true;

		} else {
			ready();
			return false;
		}
	}

	private boolean actUnlock( HeroAction.Unlock action ) {
		int doorCell = action.dst;
		if (Dungeon.level.adjacent( pos, doorCell )) {
			path = null;

			// 从视野外点门会先按地形寻路，走到门前才能确定是徽记门。
			Char occupant = Actor.findChar(doorCell);
			if (occupant instanceof VaultTokenDoor) {
				return actInteract(new HeroAction.Interact(occupant));
			}

			boolean hasKey = false;
			int door = Dungeon.level.map[doorCell];

			if (door == Terrain.LOCKED_DOOR
					&& Notes.keyCount(new IronKey(Dungeon.depth)) > 0) {

				hasKey = true;

			} else if (door == Terrain.CRYSTAL_DOOR
					&& Notes.keyCount(new CrystalKey(Dungeon.depth)) > 0) {

				hasKey = true;

			} else if (door == Terrain.LOCKED_EXIT
					&& Notes.keyCount(new SkeletonKey(Dungeon.depth)) > 0) {

				hasKey = true;

			}

			if (hasKey) {

				sprite.operate( doorCell );

				Sample.INSTANCE.play( Assets.Sounds.UNLOCK );

			} else {
				GLog.w( Messages.get(this, "locked_door") );
				ready();
			}

			return false;

		} else if (getCloser( doorCell )) {

			return true;

		} else {
			ready();
			return false;
		}
	}

	private boolean actMine(HeroAction.Mine action){
		if (Dungeon.level.adjacent(pos, action.dst)){
			path = null;
			if ((Dungeon.level.map[action.dst] == Terrain.WALL
					|| Dungeon.level.map[action.dst] == Terrain.WALL_DECO
					|| Dungeon.level.map[action.dst] == Terrain.MINE_CRYSTAL
					|| Dungeon.level.map[action.dst] == Terrain.MINE_BOULDER)
					&& Dungeon.level.insideMap(action.dst)){
				sprite.attack(action.dst, new Callback() {
					@Override
					public void call() {

						boolean crystalAdjacent = false;
						for (int i : PathFinder.NEIGHBOURS8) {
							if (Dungeon.level.map[action.dst + i] == Terrain.MINE_CRYSTAL){
								crystalAdjacent = true;
								break;
							}
						}

						if (Dungeon.level.map[action.dst] == Terrain.WALL_DECO){
							DarkGold gold = new DarkGold();
							if (gold.doPickUp( Dungeon.hero )) {
								DarkGold existing = Dungeon.hero.belongings.getItem(DarkGold.class);
								if (existing != null && existing.quantity()%5 == 0){
									if (existing.quantity() >= 40) {
										GLog.p(Messages.get(DarkGold.class, "you_now_have", existing.quantity()));
									} else {
										GLog.i(Messages.get(DarkGold.class, "you_now_have", existing.quantity()));
									}
								}
								spend(-Actor.TICK);
							} else {
								Dungeon.level.drop( gold, pos ).sprite.drop();
							}
							PixelScene.shake(0.5f, 0.5f);
							CellEmitter.center( action.dst ).burst( Speck.factory( Speck.STAR ), 7 );
							Sample.INSTANCE.play( Assets.Sounds.EVOKE );
							Level.set( action.dst, Terrain.EMPTY_DECO );

							crystalAdjacent = false;

						} else if (Dungeon.level.map[action.dst] == Terrain.WALL){
							Hunger hunger = buff(Hunger.class);
							if (hunger != null) hunger.affectHunger(-3);
							PixelScene.shake(0.5f, 0.5f);
							CellEmitter.get( action.dst ).burst( Speck.factory( Speck.ROCK ), 2 );
							Sample.INSTANCE.play( Assets.Sounds.MINE );
							Level.set( action.dst, Terrain.EMPTY_DECO );

						} else if (Dungeon.level.map[action.dst] == Terrain.MINE_CRYSTAL){
							Splash.at(action.dst, 0xFFFFFF, 5);
							Sample.INSTANCE.play( Assets.Sounds.SHATTER );
							Level.set( action.dst, Terrain.EMPTY );

						} else if (Dungeon.level.map[action.dst] == Terrain.MINE_BOULDER){
							Splash.at(action.dst, 0x555555, 5);
							Sample.INSTANCE.play( Assets.Sounds.MINE, 0.6f );
							Level.set( action.dst, Terrain.EMPTY_DECO );
						}

						for (int i : PathFinder.NEIGHBOURS9) {
							Dungeon.level.discoverable[action.dst + i] = true;
						}
						for (int i : PathFinder.NEIGHBOURS9) {
							GameScene.updateMap( action.dst+i );
						}

						if (crystalAdjacent){
							sprite.parent.add(new Delayer(0.2f){
								@Override
								protected void onComplete() {
									boolean broke = false;
									for (int i : PathFinder.NEIGHBOURS8) {
										if (Dungeon.level.map[action.dst+i] == Terrain.MINE_CRYSTAL){
											Splash.at(action.dst+i, 0xFFFFFF, 5);
											Level.set( action.dst+i, Terrain.EMPTY );
											broke = true;
										}
									}
									if (broke){
										Sample.INSTANCE.play( Assets.Sounds.SHATTER );
									}

									for (int i : PathFinder.NEIGHBOURS9) {
										GameScene.updateMap( action.dst+i );
									}
									spendAndNext(TICK);
									ready();
								}
							});
						} else {
							spendAndNext(TICK);
							ready();
						}

						Dungeon.observe();
					}
				});
			} else {
				ready();
			}
			return false;
		} else if (getCloser( action.dst )) {

			return true;

		} else {
			ready();
			return false;
		}
	}

	private boolean actEnterDoor( HeroAction.EnterDoor action ) {
		int cell = action.dst;
		com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoor door =
				com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoors.get(Dungeon.level, cell);

		if (rooted) {
			PixelScene.shake(1, 1f);
			ready();
			return false;
		}

		//不在门前：先走到门格旁，到位后的下一次动作再判定开启/提示
		if (door != null && !Dungeon.level.adjacent(pos, cell) && getCloser(cell)) {
			return true;
		}

		if (door == null || !Dungeon.level.adjacent(pos, cell) || Actor.findChar(cell) != null
				|| !com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoors.allowsOpen(
						Dungeon.level, cell, pos)) {
			String message = com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoors.blockMessage(door);
			if (message != null) {
				GLog.w(message);
			}
			ready();
			return false;
		}

		com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoors.open(Dungeon.level, cell);
		path = null;

		float speed = speed();
		sprite.move(pos, cell);
		move(cell);
		spend(1 / speed);
		justMoved = true;
		search(false);
		return true;
	}

	private boolean actTransition(HeroAction.LvlTransition action ) {
		int stairs = action.dst;
		LevelTransition transition = Dungeon.level.getTransition(stairs);

		if (rooted) {
			PixelScene.shake(1, 1f);
			ready();
			return false;

		} else if (!Dungeon.level.locked && transition != null && transition.inside(pos)) {

			SpecialStair stair = SpecialStairs.of(Dungeon.level, transition);
			TransitionUseAttemptEvent attempt = new TransitionUseAttemptEvent(this, transition, stair);
			EventManager.emit(attempt);
			if (attempt.isCancelled()) {
				String message = stair != null ? SpecialStairs.blockMessage(stair) : null;
				if (message != null) {
					GLog.w(message);
				}
				ready();
				return false;
			}

			if (Dungeon.level.activateTransition(this, transition)){
				curAction = null;
			} else {
				ready();
			}

			return false;

		} else if (getCloser( stairs )) {

			return true;

		} else {
			ready();
			return false;
		}
	}

	private boolean actAttack( HeroAction.Attack action ) {

		enemy = action.target;

		// 魅惑判定和原版一样放在最前面。以前它排在锁链分支后面的 else if 里，
		// 拿着锁链时永远走不到：被魅惑也照样能攻击（或拉过来）魅惑自己的那只怪
		if (isCharmedBy( enemy )){
			GLog.w( Messages.get(Charm.class, "cant_attack"));
			ready();
			return false;
		}

		// 长柄、锁链和蓄力都属于近战，在武器处理攻击动作前拦截。
		if (fearBlocksMelee()) {
			GLog.w( Messages.get(Hero.class, "fear_no_melee"));
			ready();
			return false;
		}

		// 检查武器是否可以攻击（特殊武器如斩舰刀可能在此等待）
		// 这个方法里都用 weapon() 而不是字段：丢失背包期间没被保留的武器不生效（空手不该还能等待蓄力、甩锁链）
		if (belongings.weapon() != null && !belongings.weapon().actAttack(hero, enemy, action)) {
			// 武器需要等待，已处理等待逻辑
			return false;
		}

		if(belongings.weapon() instanceof LockChain) {
			LockChain lk = (LockChain) belongings.weapon();
			if(Dungeon.level.distance( enemy.pos, pos ) <= 1){
				sprite.attack(enemy.pos);
			} else if(Dungeon.level.distance( enemy.pos,pos ) <= lk.RCH
					|| Seeking.canPursue(this, enemy)) {
				if (!chain(enemy.pos)) {
					ready();
					GLog.w( Messages.get(LockChain.class, "cant_attack_2"));
				}
			} else {
				ready();
				GLog.w( Messages.get(LockChain.class, "cant_attack"));
			}
			return false;
		}

		if (enemy.isAlive() && canAttack( enemy ) && enemy.invisible == 0) {

			if (isSphereSkin() && sphereRotateTo( 0f )){
				return false;
			}

			sprite.attack( enemy.pos );

			// 攻击成功后，移除斩舰刀的等待 buff
			if (belongings.weapon() instanceof KillBoatSword) {
				Buff buff = buff(KillBoatSwordWaitBuff.class);
				if (buff != null) {
					buff.detach();
				}
			}

			return false;

		} else {

			if (fieldOfView[enemy.pos] && getCloser( enemy.pos )) {

				return true;

			} else {
				ready();
				return false;
			}

		}
	}

	public Char enemy(){
		return enemy;
	}

	private boolean fearBlocksMelee(){
		if (buff(Terror.class) == null) return false;
		if (enemy == null) return false;
		KindOfWeapon w = belongings.attackingWeapon();
		return w == null || w instanceof MeleeWeapon || w instanceof LegacyItemWeapon;
	}

 	public void rest( boolean fullRest ) {
		if (Muramasa.blocksAction(this)) return;
		if (!fullRest) ModEffects.repairOnWait(this);

		// 庇护：原地等待时获得（3+等级）点护盾（覆盖式，不叠加）
		com.shatteredpixel.shatteredpixeldungeon.items.armor.SecondaryArmor shelterArmor = belongings.secondaryArmor();
		if (shelterArmor instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.Shelter
				&& STR() >= shelterArmor.STRReq()) {
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(
					this, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier.class)
					.setShield(3 + shelterArmor.buffedLvl());
		}
		// 圆球皮肤：等待时若角度不正确，用至多 1 回合的等待时间旋转回正确方向
		if (isSphereSkin()){
			sphereRotateWhileWaiting( Math.min( sphereRotationTime( 0f ), TIME_TO_REST ) );
		}
		spendAndNextConstant( TIME_TO_REST );
		if (hasTalent(Talent.HOLD_FAST)){
			Buff.affect(this, HoldFast.class);
		}

		if(hasTalent(Talent.BRACE_YOURSELF) && buff(Preparation.class)!=null){
			Buff.affect(this, BraceYourself.class);
		}

		if (hasTalent(Talent.PATIENT_STRIKE)){
			Buff.affect(Dungeon.hero, Talent.PatientStrikeTracker.class).pos = Dungeon.hero.pos;
		}

		if(hero.belongings.weapon() instanceof KillBoatSword && hero.buff(KillBoatSwordWaitBuff.class) == null) {
			Buff.affect(this, KillBoatSwordWaitBuff.class);
			hero.sprite.centerEmitter().burst(EnergyParticle.FACTORY, 15);
			Sample.INSTANCE.play(Assets.Sounds.KILL_BOAT_SWORD_SWING);

			hero.sprite.showStatus(CharSprite.WARNING, Messages.get(KillBoatSword.class, "ready"));
		};
		if (!fullRest) {
			if (sprite != null) {
				sprite.showStatus(CharSprite.DEFAULT, Messages.get(this, "wait"));
			}
		}
		resting = fullRest;
	}

	public void WandOfCorrectNoTime(float chargesPerCast,Char mob){
		if(Random.Float()<=chargesPerCast){
			int fixedDamage = WandOfCorret.baseSmiteDamage();
			hero.sprite.parent.add(new Beam.DeathRay(hero.sprite.center(), DungeonTilemap.raisedTileCenterToWorld( mob.pos )));
			if (mob.properties().contains(Property.DEMONIC) || mob.properties().contains(Property.UNDEAD)) {
				fixedDamage = (int) (fixedDamage * 1.25f);
			}
			mob.damage(DamageInfo.of(fixedDamage, DamageType.MAGICAL, this, this));
			mob.sprite.centerEmitter().burst(PurpleParticle.BURST, Random.IntRange(1, 2));
			mob.sprite.flash();
		}
	}

	@Override
	public int attackProc( final Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );

		// 黑带：空手攻击使敌人虚弱（2+等级）回合，空手伤害 +（2+等级）
		com.shatteredpixel.shatteredpixeldungeon.items.armor.SecondaryArmor blackBelt = belongings.secondaryArmor();
		if (blackBelt instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.BlackBelt
				&& STR() >= blackBelt.STRReq()
				&& belongings.weapon() == null && enemy != null) {
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(
					enemy, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple.class, 2 + blackBelt.buffedLvl());
			damage += 2 + blackBelt.buffedLvl();
		}

		// 冠军腰带：对精英与 Boss 的伤害 +（10+5*等级）%
		com.shatteredpixel.shatteredpixeldungeon.items.armor.SecondaryArmor champBelt = belongings.secondaryArmor();
		if (champBelt instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.ChampionBelt
				&& STR() >= champBelt.STRReq() && enemy != null
				&& (enemy.properties.contains(Char.Property.BOSS)
					|| enemy.properties.contains(Char.Property.MINIBOSS)
					|| !enemy.buffs(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy.class).isEmpty())) {
			damage = Math.round(damage * (1f + (10 + 5 * champBelt.buffedLvl()) / 100f));
		}

		if (buff(Talent.SpiritBladesTracker.class) != null
				&& Random.Int(10) < 3*pointsInTalent(Talent.SPIRIT_BLADES)){
			SpiritBow bow = belongings.getItem(SpiritBow.class);
			if (bow != null) damage = bow.proc( this, enemy, damage );
			buff(Talent.SpiritBladesTracker.class).detach();
		}


		KindOfWeapon wep;
		wep = belongings.attackingWeapon();

		if (heroClass != HeroClasses.CARDTRICKSTER) {
			int protection = pointsInTalent(Talent.BLANK_PROTECTION);
			if (protection > 0 && wep instanceof MissileWeapon
					&& buff(Talent.CardProtectionCooldown.class) == null) {
				int shield = protection == 1 ? 2 : 4;
				Barrier barrier = Buff.affect(this, Barrier.class);
				barrier.setShield(barrier.shielding() + shield);
				Buff.affect(this, Talent.CardProtectionCooldown.class, 20f);
			}
			int hormone = pointsInTalent(Talent.HORMONE_CARD);
			if (hormone > 0 && Random.Float() < (hormone == 1 ? 0.1f : 0.2f)) {
				Buff.affect(this, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline.class, 1f);
			}
		}

		if (wep != null){
			com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle bundle =
					com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle.active();
			damage = bundle != null ? wep.proc( bundle, damage ) : wep.proc( this, enemy, damage );
			if (wep instanceof JutteChampionWeapon) {
				((JutteChampionWeapon) wep).onSuccessfulHit(this, enemy);
			}
		}

		damage = Talent.onAttackProc( this, enemy, damage );

		// 子职业命中钩子只在方法末尾统一调用一次；Jumble 的两个子职业这里各自再调一次
		if (heroClass == HeroClasses.JUMBLE && subClass == HeroSubClasses.JUMBLE) {
			boolean subWasEnemy = enemy.alignment == Alignment.ENEMY
					|| (enemy instanceof Mimic && enemy.alignment == Alignment.NEUTRAL);
			jumbleFirst.onAttackProc(this, enemy, damage, true, subWasEnemy);
			jumbleSecond.onAttackProc(this, enemy, damage, true, subWasEnemy);
		}

		if (wep instanceof MeleeWeapon || wep == null) {
			switch (hero.pointsInTalent(Talent.PHARCIS_BLESS)){
				case 1:
					WandOfCorrectNoTime(0.13f,enemy);
					break;
				case 2:
					WandOfCorrectNoTime(0.26f,enemy);
					break;
				case 3:
					WandOfCorrectNoTime(0.40f,enemy);
					break;
			}
		}


		if (hasSubClass(HeroSubClasses.SNIPER)
				&& !StormAttackArrow.isFollowUp()) {

			if (!sniperSpecial && wep instanceof MissileWeapon && enemy != this
					&& !(wep instanceof SpiritBow.SpiritArrow || wep instanceof SpiritBow.ALTSpiritArrow)) {
				queueThrownMark(enemy, wep);
			} else if(!(sniperSpecial) && (wep instanceof SpiritBow.SpiritArrow ||wep instanceof SpiritBow.ALTSpiritArrow)  && enemy != this){
					if(hasTalent(Talent.BOW_DULES) && pointsInTalent(Talent.BOW_DULES)>=2) {
						boolean ranged = enemy instanceof Tengu || enemy instanceof YogDzewa || enemy instanceof Mayfly || enemy instanceof DM100 || enemy instanceof Shaman || enemy instanceof GnollZealot || enemy instanceof Warlock || enemy instanceof Elemental.FireElemental || enemy instanceof Elemental.ChaosElemental || enemy instanceof Elemental.FrostElemental || enemy instanceof Elemental.ShockElemental || enemy instanceof Artillerist || enemy instanceof Scorpio || enemy instanceof Eye;

                        if (enemy instanceof Mob && (((Mob) enemy).surprisedBy(this)) ||(pointsInTalent(Talent.BOW_DULES)>=3 && ranged)){

							Actor.add(new Actor() {

								{
									actPriority = VFX_PRIO;
								}

								@Override
								protected boolean act() {
									if (enemy.isAlive()) {
										int bonusTurns = hasTalent(Talent.SHARED_UPGRADES) ? wep.buffedLvl() : 0;
										if (!hero.hasTalent(Talent.BOW_DULES)) {
											Buff.prolong(Hero.this, SnipersMark.class, SnipersMark.DURATION + bonusTurns).set(enemy.id(), bonusTurns);
										} else if (hero.buff(SnipersMark.class) != null) {
											Buff.prolong(Hero.this, SnipersMark.class, SnipersMark.DURATION + bonusTurns).setSec(enemy.id(), bonusTurns);
										}
									}
									Actor.remove(this);
									return true;
								}
							});
						}
					}
				}
			}

		damage = TieredToyEffects.attackProc(this, enemy, damage);

		// 子职业命中钩子：必须传入真实伤害（魔武士附加魔法伤害、影舞者双重打击等）。
		// 只在这里调用一次：方法前段原先还调用过一次，会导致所有子职业的命中钩子结算两次。
		if (subClass != null && enemy != null) {
			subClass.onAttackProc(this, enemy, damage, true,
					enemy.alignment == Char.Alignment.ENEMY
							|| (enemy instanceof Mimic && enemy.alignment == Char.Alignment.NEUTRAL));
		}

		return damage;
	}


	// 投牌没有武器等级，不能把主手的等级算给狙击标记。
	public void queueThrownMark(Char enemy, KindOfWeapon source) {
		if (!hasSubClass(HeroSubClasses.SNIPER) || sniperSpecial || StormAttackArrow.isFollowUp()) return;
		Actor.add(new Actor() {
			{ actPriority = VFX_PRIO; }

			@Override
			protected boolean act() {
				if (enemy.isAlive()) {
					int bonus = source != null && hasTalent(Talent.SHARED_UPGRADES) ? source.buffedLvl() : 0;
					boolean second = hasTalent(Talent.BOW_DULES) && buff(SnipersMark.class) != null;
					SnipersMark mark = Buff.prolong(Hero.this, SnipersMark.class, SnipersMark.DURATION + bonus);
					if (second) mark.setSec(enemy.id(), bonus);
					else mark.set(enemy.id(), bonus);
				}
				Actor.remove(this);
				return true;
			}
		});
	}

	public void SlowHealDamage(int damage){
		if(hero.buff(Talent.SlowHealingDeadCooldown.class) == null){
			Buff.affect(hero, Healing.class).setHeal(damage, 0.05f, 0);
		}
	}

	@Override
	public int defenseProc( Char enemy, int damage ) {


		if (surprisedBy(enemy)) {
			Surprise.hit(this);
		}

		if (belongings.armor() != null) {
			damage = belongings.armor().proc( enemy, this, damage );
		}

		SecondaryArmor secondary = belongings.secondaryArmor();
		if (this == Dungeon.hero && secondary != null) secondary.onHit(this);

		subClass.onDefenseProc(this, enemy, damage);
		if (heroClass == HeroClasses.JUMBLE && subClass == HeroSubClasses.JUMBLE) {
			jumbleFirst.onDefenseProc(this, enemy, damage);
			jumbleSecond.onDefenseProc(this, enemy, damage);
		}

		WandOfLivingEarth.RockArmor rockArmor = buff(WandOfLivingEarth.RockArmor.class);
		if (rockArmor != null) {
			damage = rockArmor.absorb(damage);
		}

		// 战术投掷（老魔杖灌注灵壤法杖）给的是它自己的那个灵壤护甲 buff，以前这里没接上：
		// 它的 absorb() 没有任何地方调用，既不挡伤害、护甲量也永远不减少
		TacticalThrowTalen4Battlemage.RockArmor throwRockArmor = buff(TacticalThrowTalen4Battlemage.RockArmor.class);
		if (throwRockArmor != null) {
			damage = throwRockArmor.absorb(damage);
		}

		return super.defenseProc( enemy, damage );
	}

	@Override
	public int wandLevel() {
		int total = 0;
		for (Wand w : belongings.getAllItems(Wand.class)) {
			total += w.buffedLvl();
		}
		return total;
	}

	@Override
	protected void collectDamageModifiers(List<IncomingDamageModifier> out) {
		if (Dungeon.isChallenged(Challenges.BAD_POINT)) out.add(badPointFloor);
		super.collectDamageModifiers(out);
		addDamageModifier(out, belongings.armor());
		collectArmorGlyphs(out, belongings.armor(), this);
		addDamageModifier(out, belongings.weapon());
		addDamageModifier(out, belongings.artifact());
		addDamageModifier(out, belongings.misc());
		addDamageModifier(out, belongings.ring());
		addDamageModifier(out, belongings.secondWep());
		for (Item it : belongings) {
			if (it instanceof Trinket) addDamageModifier(out, it);
		}
	}

	private static boolean monsterHit(DamageInfo info) {
		return info.getType() == DamageType.PHYSICAL
				&& (info.getSource() instanceof Mob || info.getAttacker() instanceof Mob);
	}

	// 进伤害管线前的普通减伤不能把弱点洞悉判作完全免疫。实际下限留到抗性之后计算。
	private static int reducedDamage(DamageInfo info, int before, int after) {
		if (after > 0) return after;
		return before > 0 && Dungeon.isChallenged(Challenges.BAD_POINT) && monsterHit(info) ? 1 : 0;
	}

	// 保底在抗性和最终乘算后生效，必须早于黏稠、力场等对结算结果的分摊或吸收。
	private final IncomingDamageModifier badPointFloor = new IncomingDamageModifier() {
		@Override
		public int onAllCalculationFinished(int dmg, DamageInfo info) {
			if (!monsterHit(info) || info.getDamage() <= 0
					|| isImmuneTo(DamageType.PHYSICAL) || isImmune(info.getSource().getClass())) {
				return dmg;
			}
			int region = Dungeon.challengeRegion();
			int minDmg = region == 5 ? 15 : region == 4 ? 10 : region == 3 ? 6 : region == 2 ? 3 : 1;
			return Math.max(dmg, minDmg);
		}
	};

	private void reactToDamage(int dmg) {
		if (dmg >= 10) {
			switch (hero.pointsInTalent(Talent.BEN_WORK)) {
				case 1:
					SlowHealDamage((int) (dmg * 0.5f));
					if (hero.buff(Talent.SlowHealingDeadCooldown.class) == null)
						Buff.affect(hero, Talent.SlowHealingDeadCooldown.class, 50f);
					break;
				case 2:
					SlowHealDamage((int) (dmg * 0.7f));
					if (hero.buff(Talent.SlowHealingDeadCooldown.class) == null)
						Buff.affect(hero, Talent.SlowHealingDeadCooldown.class, 40f);
					break;
				case 3:
					SlowHealDamage((int) (dmg * 0.9f));
					if (hero.buff(Talent.SlowHealingDeadCooldown.class) == null)
						Buff.affect(hero, Talent.SlowHealingDeadCooldown.class, 30f);
					break;
			}
		}

		if (this.buff(Drowsy.class) != null){
			Buff.detach(this, Drowsy.class);
			GLog.w( Messages.get(this, "pain_resist") );
		}
	}

	@Override
	public void damage( DamageInfo info ) {
		int dmg = info.getDamage();
		Object src = info.getSource();
		if (buff(TimekeepersHourglass.timeStasis.class) != null)
			return;

		// 远程法术等可以绕过 Char.attack 直接结算。
		if ((info.getAttacker() != null && info.getAttacker() != this) || src instanceof Mob) {
			interruptPickup();
		}

		if (Armor.baseOf(belongings.armor()) instanceof PrismArmor) {
			PrismArmor.PrismBuff prism = buff(PrismArmor.PrismBuff.class);
			if (prism != null && prism.tryReflect(info, dmg)) return;
		}

		RingOfDestruction.Destruction recoil = src instanceof RingOfDestruction.Destruction
				&& ((RingOfDestruction.Destruction) src).target == this ? (RingOfDestruction.Destruction) src : null;
		if (recoil == null && !(src instanceof Hunger || src instanceof Viscosity.DeferedDamage) && damageInterrupt) {
			interrupt();
			resting = false;
		}

		if (hero.pointsInTalent(Talent.MEDART_SPECIALIST) >= 4 ) {
			if(hero.belongings.thrownWeapon instanceof TippedDart){
				dmg = dmg*2;
			}
		}

		int reactionDamage = dmg;
		if (recoil == null) reactToDamage(dmg);

		if (buff(ScrollOfChallenge.ChallengeArena.class) != null) {
			dmg = Math.round(dmg * 0.67f);
		}

		// 次要护甲：护胫甲的物理伤害减免 / 纯洁者的无状态减伤（力量不足时效果失效）
		com.shatteredpixel.shatteredpixeldungeon.items.armor.SecondaryArmor secArmor = belongings.secondaryArmor();
		if (secArmor != null && STR() >= secArmor.STRReq()) {
			if (secArmor instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.Greaves
					&& info.getType() == com.shatteredpixel.shatteredpixeldungeon.damage.DamageType.PHYSICAL) {
				dmg = reducedDamage(info, dmg, Math.round(dmg * (1f - (10 + 2 * secArmor.buffedLvl()) / 100f)));
			}
			// 饥饿伤害每次只有 1 点，一并减掉的话没有状态时就永远饿不死，所以不减饥饿伤害
			if (secArmor instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.ThePure
					&& info.getType() != DamageType.HUNGER
					&& buffs().stream().noneMatch(buff -> buff.type != com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.buffType.NEUTRAL)) {
				dmg = reducedDamage(info, dmg, dmg - Math.round(2 + 0.2f * secArmor.buffedLvl()));
			}
			if (secArmor instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.WebBelt
					&& info.getType() == DamageType.PHYSICAL && dmg > 0
					&& com.watabou.utils.Random.Int(5) == 0) {
				GameScene.add(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.seed(pos, 20,
						com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web.class));
			}
		}

		CapeOfThorns.Thorns thorns = buff( CapeOfThorns.Thorns.class );
		int capeDamage = dmg;
		int deflected = 0;
		if (thorns != null) {
			if (recoil == null) {
				dmg = thorns.proc(dmg, (src instanceof Char ? (Char)src : null), this);
			} else {
				// 只掷一次，确认反伤生效后再为披风结算充能和经验。
				deflected = thorns.rollDeflection(dmg);
				dmg -= deflected;
			}
		}

		if (buff(Talent.WarriorFoodImmunity.class) != null){
			if (pointsInTalent(Talent.IRON_STOMACH) == 1) {
				dmg = reducedDamage(info, dmg, Math.round(dmg * 0.25f));
			} else if (pointsInTalent(Talent.IRON_STOMACH) == 2) {
				dmg = 0;
			}
		}
		if (hasTalent(Talent.IRON_MUSCLE) && pointsInTalent(Talent.IRON_MUSCLE)>3){
			if (HP*2<HT)  dmg = Math.round(dmg*0.75f);
		}



		int preHP = HP + shielding();
		int preTrueHP = HP;

		super.damage(info.withResolvedDamage(dmg));
		if (recoil != null) {
			if (recoil.cancelled()) return;
			if (thorns != null) thorns.applyDeflection(capeDamage, null, this, deflected);
			if (damageInterrupt) {
				interrupt();
				resting = false;
			}
			reactToDamage(reactionDamage);
		}
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TieredToyBuff toyState = buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TieredToyBuff.class);
		if (dmg > 0 && isAlive() && TieredToyEffects.has(com.shatteredpixel.shatteredpixeldungeon.items.toys.TieredToy.Spinach.class)
				&& toyState != null && !toyState.spinachUsed()) {
			toyState.useSpinach();
			TieredToyEffects.heal(this, 30);
		}
		int postHP = HP + shielding();
		int effectiveDamage = preHP - postHP;
		if (effectiveDamage <= 0) return;
		if (HP < preTrueHP) {
			Talent.onLightEternityHit(this, info.getAttacker());
			if (info.isPhysical() && hasTalent(Talent.EMERGENCY_PROTECTION)) {
				Buff.append(this, DeferredShield.class, 1f).inc(2 * pointsInTalent(Talent.EMERGENCY_PROTECTION));
			}
		}
		float percentDMG = effectiveDamage / (float)preHP;
		float percentHP = 1 - ((HT - postHP) / (float)HT);
		// 闪光强度主要随受伤比例增长，残血时进一步增强。
		float flashIntensity = 0.25f * (percentDMG * percentDMG) / percentHP;
		if (flashIntensity >= 0.05f){
			flashIntensity = Math.min(1/3f, flashIntensity);
			GameScene.flash( (int)(0xFF*flashIntensity) << 16 );
			if (isAlive()) {
				if (flashIntensity >= 1/6f) {
					Sample.INSTANCE.play(Assets.Sounds.HEALTH_CRITICAL, 1/3f + flashIntensity * 2f);
				} else {
					Sample.INSTANCE.play(Assets.Sounds.HEALTH_WARN, 1/3f + flashIntensity * 4f);
				}
				//hero gets interrupted on taking serious damage, regardless of any other factor
				// 原版的这两行在 2024-09 重写本方法后半段时丢了，这里补回：
				// 点过「继续移动」后普通伤害不打断移动，但严重伤害必须打断，否则英雄会顶着重伤一路走到目的地
				interrupt();
				damageInterrupt = true;
			}
		}
	}

	public void checkVisibleMobs() {
		ArrayList<Mob> visible = new ArrayList<>();

		boolean newMob = false;

		Mob target = null;
		for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (fieldOfView[ m.pos ] && m.alignment == Alignment.ENEMY) {
				visible.add(m);
				if (!visibleEnemies.contains( m )) {
					newMob = true;
				}

				if ((!mindVisionEnemies.contains(m) && QuickSlotButton.autoAim(m) != -1)
						|| (mindVisionEnemies.contains(m) && new Ballistica( pos, m.pos, Ballistica.PROJECTILE ).collisionPos == m.pos)) {
					if (target == null) {
						target = m;
					} else if (distance(target) > distance(m)) {
						target = m;
					}
					if (m instanceof Snake && Dungeon.level.distance(m.pos, pos) <= 4
							&& !Document.ADVENTURERS_GUIDE.isPageRead(Document.GUIDE_EXAMINING)){
						GLog.p(Messages.get(Guidebook.class, "hint"));
						GameScene.flashForDocument(Document.ADVENTURERS_GUIDE, Document.GUIDE_EXAMINING);
						// 先标记已读，避免重复弹出同一提示。
						Document.ADVENTURERS_GUIDE.readPage(Document.GUIDE_EXAMINING);
					}
				}
			}
		}

		Char lastTarget = QuickSlotButton.lastTarget;
		if (target != null && (lastTarget == null ||
				!lastTarget.isAlive() || !lastTarget.isActive() ||
				lastTarget.alignment == Alignment.ALLY ||
				!fieldOfView[lastTarget.pos])){
			QuickSlotButton.target(target);
		}

		if (newMob) {
			interruptPickup();
			if (resting){
				Dungeon.observe();
			}
			interrupt();
		}

		visibleEnemies = visible;
	}

	public int visibleEnemies() {
		return visibleEnemies.size();
	}

	public Mob visibleEnemy( int index ) {
		return visibleEnemies.get(index % visibleEnemies.size());
	}

	public ArrayList<Mob> getVisibleEnemies(){
		return new ArrayList<>(visibleEnemies);
	}

	private boolean walkingToVisibleTrapInFog = false;
	
	private boolean detourConfirmed = false;
	private int detourTarget = -1;

	public boolean justMoved = false;

	private boolean getCloser( final int target ) {

		if (target == pos)
			return false;

		if (rooted) {
			PixelScene.shake( 1, 1f );
			return false;
		}

		BeforeHeroMoveEvent beforeMoveEvent = new BeforeHeroMoveEvent(this, pos, target);
		EventManager.emit(beforeMoveEvent);
		if (beforeMoveEvent.isCancelled()) {
			return false;
		}

		int step = -1;

		if (Dungeon.level.adjacent( pos, target )) {

			path = null;

			if (Actor.findChar( target ) == null) {
				if (Dungeon.level.passable[target] || Dungeon.level.avoid[target]) {
					step = target;
				}
				if (walkingToVisibleTrapInFog
						&& Dungeon.level.traps.get(target) != null
						&& Dungeon.level.traps.get(target).visible){
					return false;
				}
			}

		} else {

			boolean newPath = false;
			if (path == null || path.isEmpty() || !Dungeon.level.adjacent(pos, path.getFirst()))
				newPath = true;
			else if (path.getLast() != target)
				newPath = true;
			else {
				if (!Dungeon.level.passable[path.get(0)] || Actor.findChar(path.get(0)) != null) {
					newPath = true;
				}
			}

			if (newPath) {

				int len = Dungeon.level.length();
				boolean[] p = Dungeon.level.passable;
				boolean[] v = Dungeon.level.visited;
				boolean[] m = Dungeon.level.mapped;
				boolean[] passable = new boolean[len];
				for (int i = 0; i < len; i++) {
					passable[i] = p[i] && (v[i] || m[i]);
				}

				PathFinder.Path newpath = Dungeon.findPath(this, target, passable, fieldOfView, true);
				
				int directDist = Dungeon.level.distance(pos, target);
				if (newpath != null && directDist <= 8 && newpath.size() > directDist * 3 && SPDSettings.detourPrompt()) {
					if (!detourConfirmed || detourTarget != target) {
						final int finalTarget = target;
						final PathFinder.Path finalNewpath = newpath;
						Game.runOnRenderThread(new Callback() {
							@Override
							public void call() {
								GameScene.show(new WndOptions(
										Messages.get(Hero.class, "detour_title"),
										Messages.get(Hero.class, "detor_desc"),
										Messages.get(Hero.class, "detour_yes"),
										Messages.get(Hero.class, "detour_no")) {
									@Override
									protected void onSelect(int index) {
										if (index == 0) {
											detourConfirmed = true;
											detourTarget = finalTarget;
											path = finalNewpath;
											curAction = new HeroAction.Move(finalTarget);
											lastAction = null;
											ready = false;
											Hero.this.next();
										} else {
											detourConfirmed = false;
											detourTarget = -1;
											interrupt();
										}
									}
								});
							}
						});
						return false;
					}
					path = newpath;
				} else if (newpath != null && path != null && newpath.size() > 2*path.size()){
					path = null;
				} else {
					path = newpath;
				}
			}

			if (path == null) return false;
			step = path.removeFirst();

		}

		if (step != -1) {

			int from = pos;
			float pursuit = DeadKnight.pursuitSpeed(this, from, step);
			float delay = 1 / (speed() * pursuit);

			if (Dungeon.level.pit[step] && !Dungeon.level.solid[step]
					&& (!flying || buff(Levitation.class) != null && buff(Levitation.class).detachesWithinDelay(delay))){
				canSelfTrample = false;
				if (!Chasm.jumpConfirmed){
					Chasm.heroJump(this);
					interrupt();
				} else {
					flying = false;
					remove(buff(Levitation.class));
					if (!SpaceFragment.tryAbyssTeleport(this)) {
						Chasm.heroFall(target);
						returningFromPit = Dungeon.level instanceof TrollGodLevel && isAlive() && Pushing.pushingExistsForChar(this);
						return returningFromPit;
					}
				}
				return false;
			}

            // 仅在确认实际迈步后触发移动钩子，避免障碍或深渊确认重复触发。
            subclassMove();
			if (hasTalent(Talent.MOVING_DEFENSE)){
				if (Random.Float()<0.33f*pointsInTalent(Talent.MOVING_DEFENSE)+0.01f){
					if (buff(Barrier.class)==null || buff(Barrier.class).shielding()<lvl)
						Buff.affect(this, Barrier.class).incShield(1);
				}
			}
			if (buff(Preparation.class)!=null){
				buff(Preparation.class).stay=false;
			}
			float speed = speed();
			float speedAdj=1f;
			if (buff(CrabArmor.likeCrab.class)!=null){
				if (pos/Dungeon.level.width()== step/Dungeon.level.width())	speedAdj=1.75f;
				else speedAdj=5f/6f;
			}
			if (speedAdj * speed * pursuit > 4f && pointsInTalent(Talent.STORM_RUSH) > 3) Buff.affect(this, Levitation.class,1f);

			sprite.move(pos, step);
			move(step);

			// 眩晕或门可能改变这一步的落点，按实际接近的方向计算耗时。
			if (pos != step) pursuit = DeadKnight.pursuitSpeed(this, from, pos);
			spend(1 / (speed * speedAdj * pursuit));
			justMoved = true;

			search(false);

			return true;

		} else {

			return false;

		}

	}

	public boolean handle( int cell ) {

		if (cell == -1) {
			return false;
		}

		if (Muramasa.refresh(this)) {
			Char target = Actor.findChar(cell);
			if (!Muramasa.canStrike(this, target)) {
				Muramasa.warn();
				return false;
			}
			curAction = new HeroAction.Attack(target);
			return true;
		}

		// 特殊门：单向门需要手动开启，锁定/封死的门只提示不移动
		com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoor specialDoor =
				com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoors.get(Dungeon.level, cell);
		if (specialDoor != null && Dungeon.level.map[cell] == Terrain.DOOR) {
			boolean adjacent = Dungeon.level.adjacent(pos, cell);
			if (specialDoor.oneWay) {
				if (adjacent) {
					if (com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoors
							.allowsOpen(Dungeon.level, cell, pos)) {
						curAction = new HeroAction.EnterDoor(cell);
						return true;
					}
					GLog.w(com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoors
							.blockMessage(specialDoor));
					return false;
				}
				//不在门前：同样由 EnterDoor 走过去，到位后提示只能从另一侧推开
				curAction = new HeroAction.EnterDoor(cell);
				return true;
			}

			com.shatteredpixel.shatteredpixeldungeon.events.DoorEnterAttemptEvent attempt =
					new com.shatteredpixel.shatteredpixeldungeon.events.DoorEnterAttemptEvent(
							this, specialDoor, pos, cell);
			com.shatteredpixel.shatteredpixeldungeon.events.EventManager.emit(attempt);
			String blocked = attempt.isCancelled() && !attempt.getBlockedMessage().isEmpty()
					? attempt.getBlockedMessage()
					: com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoors
							.blockMessage(specialDoor);
			if (blocked != null) {
				if (adjacent) {
					GLog.w(blocked);
					return false;
				}
				//无法解锁也要走到门前交互，EnterDoor 在到位后给出真实解锁条件
				curAction = new HeroAction.EnterDoor(cell);
				return true;
			}
		}

		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()){
			fieldOfView = new boolean[Dungeon.level.length()];
			Dungeon.level.updateFieldOfView( this, fieldOfView );
		}

		Char ch = Actor.findChar( cell );
		Heap heap = Dungeon.level.heaps.get( cell );

		if (fieldOfView[cell] && ch instanceof WhitePlasticChair) {
			GameScene.examineObject(ch);
			return false;

		} else if (Dungeon.level.map[cell] == Terrain.ALCHEMY && cell != pos) {

			curAction = new HeroAction.Alchemy( cell );

		} else if (fieldOfView[cell] && ch instanceof Mob) {

			if (((Mob) ch).heroShouldInteract()) {
				curAction = new HeroAction.Interact( ch );
			} else {
				curAction = new HeroAction.Attack( ch );
			}

		} else if (Pickaxe.inMine() &&
				(Dungeon.level.map[cell] == Terrain.WALL
						|| Dungeon.level.map[cell] == Terrain.WALL_DECO
						|| Dungeon.level.map[cell] == Terrain.MINE_CRYSTAL
						|| Dungeon.level.map[cell] == Terrain.MINE_BOULDER)
				&& Pickaxe.miningTool(this) != null){

			curAction = new HeroAction.Mine( cell );

		} else if (heap != null
				// 敌人在场时只限制普通物品堆的自动拾取，不限制开箱。
				&& (visibleEnemies.size() == 0 || cell == pos || Wheelchair.withinReach(this, heap) != null ||
				(heap.type != Type.HEAP && heap.type != Type.FOR_SALE))) {

			switch (heap.type) {
				case HEAP:
					pendingPickupItem = null;
					pickupWindowCell = -1;
					curAction = new HeroAction.PickUp( cell );
					break;
				case FOR_SALE:
					// 只剩商品一件时才是购买；商品上面还叠着别的东西时先把它们捡走，
					// 商品本身捡不走（见 actPickUp）
					if (heap.size() == 1) {
						curAction = new HeroAction.Buy( cell );
					} else {
						pendingPickupItem = null;
						pickupWindowCell = -1;
						curAction = new HeroAction.PickUp( cell );
					}
					break;
				default:
					curAction = new HeroAction.OpenChest( cell );
			}

		} else if (Dungeon.level.map[cell] == Terrain.LOCKED_DOOR || Dungeon.level.map[cell] == Terrain.CRYSTAL_DOOR || Dungeon.level.map[cell] == Terrain.LOCKED_EXIT) {

			curAction = new HeroAction.Unlock( cell );

		} else if (Dungeon.level.map[cell] == Terrain.DOOR && andromedaSeenFoes >= 3
				&& belongings.secondaryArmor() instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.Andromeda
				&& STR() >= belongings.secondaryArmor().STRReq()) {

			final int doorCell = cell;
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					GameScene.show(new WndOptions(
							Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.Andromeda.class, "name"),
							Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.Andromeda.class, "warning"),
							Messages.get(Hero.class, "detour_yes"),
							Messages.get(Hero.class, "detour_no")) {
						@Override
						protected void onSelect(int index) {
							if (index == 0) {
								curAction = new HeroAction.Move(doorCell);
								lastAction = null;
								ready = false;
								next();
							} else {
								interrupt();
							}
						}
					});
				}
			});

		} else if (Dungeon.level.getTransition(cell) != null) {
			LevelTransition transition = Dungeon.level.getTransition(cell);
			SpecialStair stair = SpecialStairs.of(Dungeon.level, transition);
			TransitionUseAttemptEvent attempt = new TransitionUseAttemptEvent(this, transition, stair);
			EventManager.emit(attempt);
			String blocked = attempt.isCancelled() && !attempt.getBlockedMessage().isEmpty()
					? attempt.getBlockedMessage()
					: SpecialStairs.blockMessage(stair);
			if (blocked != null && cell == pos) {
				GLog.w(blocked);
				return false;
			}

			//环境条件不满足或为不可传送的单向特殊楼梯时按普通移动处理
			boolean blockedTransition = blocked != null || (stair != null && cell != pos);
			if ((visibleEnemies.size() == 0 || cell == pos)
					&& !blockedTransition
					&& !Dungeon.level.locked
					&& !Dungeon.level.plants.containsKey(cell)
					&& (Dungeon.depth < Dungeon.layout.last || transition.type == LevelTransition.Type.REGULAR_ENTRANCE)) {
				curAction = new HeroAction.LvlTransition( cell );
			} else {
				curAction = new HeroAction.Move( cell );
			}

		}  else {

			if (!Dungeon.level.visited[cell] && !Dungeon.level.mapped[cell]
					&& Dungeon.level.traps.get(cell) != null && Dungeon.level.traps.get(cell).visible) {
				walkingToVisibleTrapInFog = true;
			} else {
				walkingToVisibleTrapInFog = false;
			}

			curAction = new HeroAction.Move( cell );
			lastAction = null;

		}

		return true;
	}

	public int expTenths() {
		return exp * 10 + expRemainder;
	}

	public static String formatExp(int tenths) {
		return tenths % 10 == 0 ? Integer.toString(tenths / 10) : tenths / 10 + "." + tenths % 10;
	}

	public String expProgress() {
		return exp + "/" + maxExp();
	}

	// 面板与击杀浮字均显示计入上次余数后，这次能入账的整数点数。
	public int killExpPoints(int tenths) {
		return (tenths + expRemainder) / 10;
	}

	public void earnKillExp(int base, Mob mob) {
		int tenths = mob.experienceTenths(base);
		int points = killExpPoints(tenths);
		if (points > 0 && sprite != null) {
			sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(points), FloatingText.EXPERIENCE);
		}
		// 杀怪升级按十分之一点累积。装备充能、鉴定和天赋仍按原经验触发。
		expRemainder = (tenths + expRemainder) % 10;
		Druid.onKill(this);
		earnExp(base, mob.getClass(), points);
	}

	public void earnExp( int exp, Class source ) {
		earnExp(exp, source, exp);
	}

	private void earnExp(int exp, Class source, int levelExp) {

		// 扬升挑战的经验只触发获取经验效果，不计入升级进度。
		if (source != AscensionChallenge.class) {
			this.exp += levelExp;
		}

		EventManager.emit(new HeroGainExperienceEvent(this, exp, source));


		if (superstitionCounter != null) {
			com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.heroes.Rector.gainSuperstitionBelief(this, exp);
		}

		float percent = exp/(float)maxExp();

		EtherealChains.chainsRecharge chains = buff(EtherealChains.chainsRecharge.class);
		if (chains != null) chains.gainExp(percent);

		CloakOfConcealment.conceal concealment = buff(CloakOfConcealment.conceal.class);
		if (concealment!=null) concealment.gainExp(exp);

		HornOfPlenty.hornRecharge horn = buff(HornOfPlenty.hornRecharge.class);
		if (horn != null) horn.gainCharge(percent);

		AlchemistsToolkit.kitEnergy kit = buff(AlchemistsToolkit.kitEnergy.class);
		if (kit != null) kit.gainCharge(percent);

		MasterThievesArmband.Thievery armband = buff(MasterThievesArmband.Thievery.class);
		if (armband != null) armband.gainCharge(percent);

		Berserk berserk = buff(Berserk.class);
		if (berserk != null) berserk.recover(percent);

		if (source != PotionOfExperience.class) {
			for (Item i : belongings) {
				i.onHeroGainExp(percent, this);
			}
			if (buff(Talent.RejuvenatingStepsFurrow.class) != null){
				buff(Talent.RejuvenatingStepsFurrow.class).countDown(percent*200f);
				if (buff(Talent.RejuvenatingStepsFurrow.class).count() <= 0){
					buff(Talent.RejuvenatingStepsFurrow.class).detach();
				}
			}
			if (buff(ElementalStrike.ElementalStrikeFurrowCounter.class) != null){
				buff(ElementalStrike.ElementalStrikeFurrowCounter.class).countDown(percent*20f);
				if (buff(ElementalStrike.ElementalStrikeFurrowCounter.class).count() <= 0){
					buff(ElementalStrike.ElementalStrikeFurrowCounter.class).detach();
				}
			}
		}

		boolean levelUp = false;
		while (this.exp >= maxExp()) {
			this.exp -= maxExp();
			if (lvl < MAX_LEVEL) {
				lvl++;
				levelUp = true;

				if (buff(ElixirOfMight.HTBoost.class) != null){
					buff(ElixirOfMight.HTBoost.class).onLevelUp();
				}

				updateHT( true );
				attackSkill++;
				defenseSkill++;

			} else {
				Buff.prolong(this, Bless.class, Bless.DURATION);
				this.exp = 0;
				expRemainder = 0;

				GLog.newLine();
				GLog.p( Messages.get(this, "level_cap"));
				// 满级后仍需重算生命上限，以应用强壮肉体的成长。
				updateHT(false);
				Sample.INSTANCE.play( Assets.Sounds.LEVELUP );
			}

		}

		if (levelUp) {

			if (sprite != null) {
				GLog.newLine();
				GLog.p( Messages.get(this, "new_level") );
				sprite.showStatus( CharSprite.POSITIVE, Messages.get(Hero.class, "level_up") );
				Sample.INSTANCE.play( Assets.Sounds.LEVELUP );
				if (lvl < Talent.tierLevelThresholds[Talent.MAX_TALENT_TIERS+1]){
					GLog.newLine();
					GLog.p( Messages.get(this, "new_talent") );
					StatusPane.talentBlink = 10f;
					WndHero.lastIdx = 1;
				}
			}

			EventManager.emit(new HeroLevelUpEvent(this, lvl - 1, lvl));

			Item.updateQuickslot();

			Badges.validateLevelReached();

			if (WndDiceMageTalentChoice.canShow()) {
				WndDiceMageTalentChoice.show();
			}
		}
	}

	public int maxExp() {
		return maxExp( lvl );
	}

	public static int maxExp( int lvl ){
		return 5 + lvl * 5;
	}

	public boolean isStarving() {
		return Buff.affect(this, Hunger.class).isStarving();
	}

	@Override
	public boolean add( Buff buff ) {

		if (buff(TimekeepersHourglass.timeStasis.class) != null) {
			return false;
		}

		boolean added = super.add( buff );

		if (sprite != null && added) {
			String msg = buff.heroMessage();
			if (msg != null){
				GLog.w(msg);
			}

			if (buff instanceof Paralysis || buff instanceof Vertigo) {
				interrupt();
			}

		}

		BuffIndicator.refreshHero();

		return added;
	}

	@Override
	public boolean remove( Buff buff ) {
		if (super.remove( buff )) {
			BuffIndicator.refreshHero();
			return true;
		}
		return false;
	}

	@Override
	public float stealth() {
		float stealth = super.stealth();

		if (belongings.armor() != null){
			stealth = belongings.armor().stealthFactor(this, stealth);
		}

		if (buff(CloakOfConcealment.Disposed.class)!=null)
			stealth-=4f;
		for (Buff b : buffs()) {
			stealth += b.stealthBonus();
		}
		return stealth;
	}

	@Override
	public void die( Object cause ) {

		curAction = null;

		Ankh ankh = null;

		for (Ankh i : belongings.getAllItems(Ankh.class)){
			if (ankh == null || i.isBlessed()) {
				ankh = i;
			}
		}

		if (ankh != null) {
			interrupt();

			if (ankh.isBlessed()) {
				this.HP = HT / 4;

				PotionOfHealing.cure(this);
				Buff.prolong(this, AnkhInvulnerability.class, AnkhInvulnerability.DURATION);

				SpellSprite.show(this, SpellSprite.ANKH);
				GameScene.flash(0x80FFFF40);
				Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
				GLog.w(Messages.get(this, "revive"));
				Statistics.ankhsUsed++;

				ankh.detach(belongings.backpack);

				for (Char ch : Actor.chars()) {
					if (ch instanceof DriedRose.GhostHero) {
						((DriedRose.GhostHero) ch).sayAnhk();
						return;
					}
				}
			} else {

				// 窗口延迟创建，先放置标记，防止死亡流程删除存档或提交排名。
				WndResurrect.instance = new Object();
				Ankh finalAnkh = ankh;
				Game.runOnRenderThread(new Callback() {
					@Override
					public void call() {
						GameScene.show( new WndResurrect(finalAnkh) );
					}
				});

				if (cause instanceof Hero.Doom) {
					((Hero.Doom)cause).onDeath();
				}

				SacrificialFire.Marked sacMark = buff(SacrificialFire.Marked.class);
				if (sacMark != null){
					sacMark.detach();
				}

			}
			return;
		}

		Actor.fixTime();
		super.die( cause );

		// 死亡原因由最后受到的伤害类型推导；凶手优先取 Char 来源，
		// 投射物类来源（LIGHTNING 弹等）丢失凶手身份时回退到 lastAttacker
		Char killer = cause instanceof Char ? (Char) cause : lastAttacker;
		HeroDeathEvent.DeathCause deathCause = HeroDeathEvent.DeathCause.fromDamageType( lastDamageType );
		if (deathCause == null) {
			deathCause = killer != null ? HeroDeathEvent.DeathCause.COMBAT : HeroDeathEvent.DeathCause.OTHER;
		}
		EventManager.emit( new HeroDeathEvent( this, killer, deathCause ) );

		reallyDie( cause );
	}

	public static void reallyDie( Object cause ) {

		int length = Dungeon.level.length();
		int[] map = Dungeon.level.map;
		boolean[] visited = Dungeon.level.visited;
		boolean[] discoverable = Dungeon.level.discoverable;

		for (int i=0; i < length; i++) {

			int terr = map[i];

			if (discoverable[i]) {

				visited[i] = true;
				if ((Terrain.flags[terr] & Terrain.SECRET) != 0) {
					Dungeon.level.discover( i );
				}
			}
		}

		Bones.leave();

		Dungeon.observe();
		GameScene.updateFog();

		Dungeon.hero.belongings.identify();

		int pos = Dungeon.hero.pos;

		ArrayList<Integer> passable = new ArrayList<>();
		for (Integer ofs : PathFinder.NEIGHBOURS8) {
			int cell = pos + ofs;
			if ((Dungeon.level.passable[cell] || Dungeon.level.avoid[cell]) && Dungeon.level.heaps.get( cell ) == null) {
				passable.add( cell );
			}
		}
		Collections.shuffle( passable );

		ArrayList<Item> items = new ArrayList<>(Dungeon.hero.belongings.backpack.items);
		for (Integer cell : passable) {
			if (items.isEmpty()) {
				break;
			}

			Item item = Random.element( items );
			Dungeon.level.drop( item, cell ).sprite.drop( pos );
			items.remove( item );
		}

		for (Char c : Actor.chars()){
			if (c instanceof DriedRose.GhostHero){
				((DriedRose.GhostHero) c).sayHeroKilled();
			}
		}

		Game.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				GameScene.gameOver();
				Sample.INSTANCE.play( Assets.Sounds.DEATH );
			}
		});

		if (cause instanceof Hero.Doom) {
			((Hero.Doom)cause).onDeath();
		}

		Dungeon.deleteGame( GamesInProgress.curSlot, true );
	}

	// 绘制时也会检查存活状态；缓存狂战 Buff，避免频繁查询及线程同步。
	private Berserk berserk;

	@Override
	public boolean isAlive() {

		if (HP <= 0){
			if (berserk == null) berserk = buff(Berserk.class);
			return berserk != null && berserk.berserking();
		} else {
			berserk = null;
			return super.isAlive();
		}
	}

	@Override
	public void move(int step, boolean travelling) {
		int fromPos = pos;
		boolean wasHighGrass = Dungeon.level.map[step] == Terrain.HIGH_GRASS;

		super.move( step, travelling);

		// 被门或其它规则拦下时位置没有变化，不能算一次移动
		if (fromPos != pos) {
			EventManager.emit(new HeroMoveEvent(this, fromPos, pos, travelling));
		}

		if (!flying && travelling) {
			if (Dungeon.level.water[pos]) {
				Sample.INSTANCE.play( Assets.Sounds.WATER, 1, Random.Float( 0.8f, 1.25f ) );
			} else if (Dungeon.level.map[pos] == Terrain.EMPTY_SP) {
				Sample.INSTANCE.play( Assets.Sounds.STURDY, 1, Random.Float( 0.96f, 1.05f ) );
			} else if (Dungeon.level.map[pos] == Terrain.GRASS
					|| Dungeon.level.map[pos] == Terrain.EMBERS
					|| Dungeon.level.map[pos] == Terrain.FURROWED_GRASS){
				if (step == pos && wasHighGrass) {
					Sample.INSTANCE.play(Assets.Sounds.TRAMPLE, 1, Random.Float( 0.96f, 1.05f ) );
				} else {
					Sample.INSTANCE.play( Assets.Sounds.GRASS, 1, Random.Float( 0.96f, 1.05f ) );
				}
			} else {
				Sample.INSTANCE.play( Assets.Sounds.STEP, 1, Random.Float( 0.96f, 1.05f ) );
			}
		}
	}

	@Override
	public void onAttackComplete() {

		if (enemy == null){
			curAction = null;
			super.onAttackComplete();
			return;
		}

		AttackIndicator.target(enemy);
		boolean wasEnemy = enemy.alignment == Alignment.ENEMY
				|| (enemy instanceof Mimic && enemy.alignment == Alignment.NEUTRAL);

		// 最后一次命中会消耗部件，仍按出手时的改装计算本次攻速。
		Item startWeapon = attackingWeapon();
		float modDelay = ModEffects.weaponDelay(startWeapon);
		// 击退、传送和击杀都可能改变目标位置，按出手时的距离计时。
		float rangeDelay = startWeapon instanceof HolyDecree
				? HolyDecree.rangeDelay(Dungeon.level.distance(pos, enemy.pos)) : 1f;
		boolean hit = attack( enemy );

		Invisibility.dispel();

		CancelAttackBuff cancelBuff = buff(CancelAttackBuff.class);
		if (cancelBuff != null) {
			Buff.detach(this, CancelAttackBuff.class);
			Buff.detach(this, Talent.LethalMomentumTracker.class);
		} else {
			boolean surpriseAttack = enemy instanceof Mob && ((Mob) enemy).surprisedBy(this);
			float multiplier = subClass.attackDelayMultiplier(this, enemy, surpriseAttack);
			if (heroClass == HeroClasses.JUMBLE && subClass == HeroSubClasses.JUMBLE) {
				multiplier *= jumbleFirst.attackDelayMultiplier(this, enemy, surpriseAttack);
				multiplier *= jumbleSecond.attackDelayMultiplier(this, enemy, surpriseAttack);
			}
			float delay = attackDelayBeforeKill() * multiplier * rangeDelay;
			if (startWeapon == attackingWeapon()) delay *= modDelay / ModEffects.weaponDelay(startWeapon);
			Talent.CardScrollConditioningTracker conditioning = buff(Talent.CardScrollConditioningTracker.class);
			if (conditioning != null) {
				delay *= 0.5f;
				conditioning.charges--;
				if (conditioning.charges <= 0) conditioning.detach();
			}
			spend(applyLethalMomentum(delay));
		}

		subClass.onAttackComplete(this, enemy, hit, wasEnemy);
		if (heroClass == HeroClasses.JUMBLE && subClass == HeroSubClasses.JUMBLE) {
			jumbleFirst.onAttackComplete(this, enemy, hit, wasEnemy);
			jumbleSecond.onAttackComplete(this, enemy, hit, wasEnemy);
		}

		if(!enemy.isAlive() && hero.hasTalent(Talent.ADRENAL_COMBAT) && hero != null){
			Buff.affect(hero, Adrenaline.class,2f+hero.pointsInTalent(Talent.ADRENAL_COMBAT));
		}
		if (!enemy.isAlive() && wasEnemy) {
			TieredToyEffects.onKill(this);
		}

		curAction = null;

		super.onAttackComplete();
	}

	@Override
	public void onMotionComplete() {
		GameScene.checkKeyHold();
	}

	@Override
	public void onOperateComplete() {

		if (curAction instanceof HeroAction.Unlock) {

			int doorCell = ((HeroAction.Unlock)curAction).dst;
			int door = Dungeon.level.map[doorCell];

			if (Dungeon.level.distance(pos, doorCell) <= 1) {
				boolean hasKey = true;
				if (door == Terrain.LOCKED_DOOR) {
					hasKey = Notes.remove(new IronKey(Dungeon.depth));
					if (hasKey) Level.set(doorCell, Terrain.DOOR);
				} else if (door == Terrain.CRYSTAL_DOOR) {
					hasKey = Notes.remove(new CrystalKey(Dungeon.depth));
					if (hasKey) {
						Level.set(doorCell, Terrain.EMPTY);
						Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
						CellEmitter.get( doorCell ).start( Speck.factory( Speck.DISCOVER ), 0.025f, 20 );
					}
				} else {
					hasKey = Notes.remove(new SkeletonKey(Dungeon.depth));
					if (hasKey) Level.set(doorCell, Terrain.UNLOCKED_EXIT);
				}

				if (hasKey) {
					GameScene.updateKeyDisplay();
					GameScene.updateMap(doorCell);
					spend(Key.TIME_TO_UNLOCK);
				}
			}

		} else if (curAction instanceof HeroAction.OpenChest) {

			Heap heap = Dungeon.level.heaps.get( ((HeroAction.OpenChest)curAction).dst );

			if (Dungeon.level.distance(pos, heap.pos) <= 1){
				boolean hasKey = true;
				if (heap.type == Type.SKELETON || heap.type == Type.REMAINS) {
					Sample.INSTANCE.play( Assets.Sounds.BONES );
				} else if (heap.type == Type.LOCKED_CHEST){
					hasKey = Notes.remove(new GoldenKey(Dungeon.depth));
				} else if (heap.type == Type.CRYSTAL_CHEST){
					hasKey = Notes.remove(new CrystalKey(Dungeon.depth));
				}

				if (hasKey) {
					GameScene.updateKeyDisplay();
					heap.open(this);
					spend(Key.TIME_TO_UNLOCK);
				}
			}

		}
		curAction = null;

		if (!ready) {
			super.onOperateComplete();
		}
	}

	@Override
	public boolean isImmune(Class effect) {
		if (effect == Burning.class
				&& belongings.armor() != null
				&& belongings.armor().hasGlyph(Brimstone.class, this)){
			return true;
		}

		if (hasTalent(Talent.STORM_RUSH) && pointsInTalent(Talent.STORM_RUSH)>2){
			if (effect == Cripple.class || effect == Chill.class || effect == Slow.class) return true;
		}

		return super.isImmune(effect);
	}

	@Override
	public boolean isInvulnerable(Class effect) {
		return super.isInvulnerable(effect) || buff(AnkhInvulnerability.class) != null;
	}

	public boolean search( boolean intentional ) {
		if (intentional && Muramasa.blocksAction(this)) return false;

		if (!isAlive()) return false;

		boolean smthFound = false;

		boolean circular = pointsInTalent(Talent.WIDE_SEARCH) == 1;
		int distance = heroClass.activeDefinition() == null ? 1 : heroClass.activeDefinition().sneakRadius();
		if (hasTalent(Talent.WIDE_SEARCH)) distance++;

		boolean foresight = buff(Foresight.class) != null;
		boolean foresightScan = foresight && !Dungeon.level.mapped[pos];

		if (foresightScan){
			Dungeon.level.mapped[pos] = true;
		}

		if (foresight) {
			distance = Foresight.DISTANCE;
			circular = true;
		}

		Point c = Dungeon.level.cellToPoint(pos);

		TalismanOfForesight.Foresight talisman = buff( TalismanOfForesight.Foresight.class );
		boolean cursed = talisman != null && talisman.isCursed();

		int[] rounding = ShadowCaster.rounding[distance];

		int left, right;
		int curr;
		for (int y = Math.max(0, c.y - distance); y <= Math.min(Dungeon.level.height()-1, c.y + distance); y++) {
			if (!circular){
				left = c.x - distance;
			} else if (rounding[Math.abs(c.y - y)] < Math.abs(c.y - y)) {
				left = c.x - rounding[Math.abs(c.y - y)];
			} else {
				left = distance;
				while (rounding[left] < rounding[Math.abs(c.y - y)]){
					left--;
				}
				left = c.x - left;
			}
			right = Math.min(Dungeon.level.width()-1, c.x + c.x - left);
			left = Math.max(0, left);
			for (curr = left + y * Dungeon.level.width(); curr <= right + y * Dungeon.level.width(); curr++){

				if ((foresight || fieldOfView[curr]) && curr != pos) {

					if ((foresight && (!Dungeon.level.mapped[curr] || foresightScan))){
						GameScene.effectOverFog(new CheckedCell(curr, foresightScan ? pos : curr));
					} else if (intentional) {
						GameScene.effectOverFog(new CheckedCell(curr, pos));
					}

					if (foresight){
						Dungeon.level.mapped[curr] = true;
					}

					if (Dungeon.level.secret[curr]){

						Trap trap = Dungeon.level.traps.get( curr );
						float chance;

						if (foresight){
							chance = 1f;

						} else if (trap != null && !trap.canBeSearched){
							chance = 0f;

						} else if (intentional){
							chance = 1f;

						} else if (cursed) {
							chance = 0f;

						} else if (Dungeon.level.map[curr] == Terrain.SECRET_TRAP) {
							chance = 0.4f - (Dungeon.ruleDepth() / 250f);

						} else {
							chance = 0.2f - (Dungeon.ruleDepth() / 100f);
						}

						if (SPDSettings.intro()){
							chance = 0;
						}

						if (Random.Float() < chance) {

							int oldValue = Dungeon.level.map[curr];

							GameScene.discoverTile( curr, oldValue );

							Dungeon.level.discover( curr );

							ScrollOfMagicMapping.discover( curr );

							if (fieldOfView[curr]) smthFound = true;

							if (talisman != null){
								if (oldValue == Terrain.SECRET_TRAP){
									talisman.charge(2);
								} else if (oldValue == Terrain.SECRET_DOOR){
									talisman.charge(10);
								}
							}
						}
					}
				}
			}
		}

		if (intentional) {
			sprite.showStatus( CharSprite.DEFAULT, Messages.get(this, "search") );
			sprite.operate( pos );
			if (!Dungeon.level.locked) {
				if (cursed) {
					GLog.n(Messages.get(this, "search_distracted"));
					Buff.affect(this, Hunger.class).affectHunger(TIME_TO_SEARCH - (2 * HUNGER_FOR_SEARCH));
				} else {
					Buff.affect(this, Hunger.class).affectHunger(TIME_TO_SEARCH - HUNGER_FOR_SEARCH);
				}
			}
			spendAndNext(TIME_TO_SEARCH);

		}

		if (smthFound) {
			GLog.w( Messages.get(this, "noticed_smth") );
			Sample.INSTANCE.play( Assets.Sounds.SECRET );
			interrupt();
		}

		if (foresight){
			GameScene.updateFog(pos, Foresight.DISTANCE+1);
		}

		if (talisman != null){
			talisman.checkAwareness();
		}

		return smthFound;
	}

	public void resurrect() {
		HP = HT;
		live();

		MagicalHolster holster = belongings.getItem(MagicalHolster.class);

		Buff.affect(this, LostInventory.class);

		Buff.affect(this, Invisibility.class, 3f);
		for (Item i : belongings){
			if (i instanceof EquipableItem && i.isEquipped(this)){
				((EquipableItem) i).activate(this);
			} else if (i instanceof CloakOfShadows && i.keptThroughLostInventory() && hasTalent(Talent.LIGHT_CLOAK)){
				((CloakOfShadows) i).activate(this);
			} else if (i instanceof Wand && i.keptThroughLostInventory()){
				if (holster != null && holster.contains(i)){
					((Wand) i).charge(this, MagicalHolster.HOLSTER_SCALE_FACTOR);
				} else {
					((Wand) i).charge(this);
				}
			} else if (i instanceof MagesStaff && i.keptThroughLostInventory()){
				((MagesStaff) i).applyWandChargeBuff(this);
			}
		}

		updateHT(false);
	}

	@Override
	public void next() {
		if (isAlive())
			super.next();
	}

	public static interface Doom {
		public void onDeath();
	}

	public void MoveBoatSword(){
		KillBoatSword w2 = (KillBoatSword) hero.belongings.weapon;
		if(w2 !=null) w2.delayAttack = false;
	}

	public int tier_for_image(){
		Armor armor = belongings.armor();
		if (armor == null ){
			return 0;
		// 四件新护甲的外观在第 18~21 行：StatusPane 的左上角头像就是靠这个返回值取行的
		} else if (ArmorOutfit.rowFor( armor ) >= 0 && ArmorOutfit.hasOutfit( heroClass )){
			return ArmorOutfit.rowFor( armor );
		} else if (armor instanceof ClassArmor){
			return 6;
		} else if (armor instanceof PrisonArmor){
			return 7;
		} else if (armor instanceof CrabArmor){
			return 8;
		} else if (armor instanceof DarkCoat){
			return 9;
		} else if (armor instanceof AfterGlow){
			return 10;
		} else if (armor instanceof CloakofGreyFeather){
			return 11;
		} else if (armor instanceof RatArmor){
			return 12;
		} else if (armor instanceof EnergyArmor){
			return ((EnergyArmor) armor).Energy();
		}
		else return armor.tier;
	}



	private boolean chain(int target){
		if (enemy.rooted || enemy.properties().contains(Property.IMMOVABLE))
			return false;

		Ballistica chain = new Ballistica(pos, target, Ballistica.PROJECTILE);

		if (chain.collisionPos != enemy.pos
				|| chain.path.size() < 2
				|| Dungeon.level.pit[chain.path.get(1)])
			return false;
		else {
			int newPos = -1;
			for (int i : chain.subPath(1, chain.dist)){
				if (!Dungeon.level.solid[i] && Actor.findChar(i) == null){
					newPos = i;
					break;
				}
			}

			if (newPos == -1){
				return false;
			} else {
				final int newPosFinal = newPos;

				if (sprite.visible || enemy.sprite.visible) {
					new Item().throwSound();
					Sample.INSTANCE.play(Assets.Sounds.CHAINS);
					sprite.parent.add(new Chains(sprite.center(),
							enemy.sprite.destinationCenter(),
							Effects.Type.CHAIN,
							new Callback() {
								public void call() {
									Actor.add(new Pushing(enemy, enemy.pos, newPosFinal, new Callback() {
										public void call() {
											pullEnemy(enemy, newPosFinal);
										}
									}));
									next();
								}
							}));
				} else {
					pullEnemy(enemy, newPos);
				}
			}
		}
		return true;
	}

	private void pullEnemy( Char enemy, int pullPos ){
		enemy.pos = pullPos;
		enemy.sprite.place(pullPos);
		Dungeon.level.occupyCell(enemy);
		Cripple.prolong(enemy, Cripple.class, 4f);
		if (enemy == Dungeon.hero) {
			Dungeon.hero.interrupt();
			Dungeon.observe();
			GameScene.updateFog();
		}
	}

	@Override
	public float sealGlyphMultiplier(Class<? extends Armor.Glyph> type) {
		if (pointsInTalent(Talent.RUNIC_TRANSFERENCE) < 2) return 1f;
		Armor armor = belongings.armor();
		BrokenSeal seal = armor == null ? null : armor.checkSeal();
		Armor.Glyph glyph = seal == null ? null : seal.getGlyph();
		// 同种刻印只由护甲触发一次，读档后仍按纹章上的刻印类型判定。
		return glyph != null && glyph.getClass() == type && !glyph.curse() ? 1.25f : 1f;
	}

}
