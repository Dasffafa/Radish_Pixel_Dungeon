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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.LoyalServants;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerLoot;
import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;
import static com.shatteredpixel.shatteredpixeldungeon.items.Item.updateQuickslot;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.challenge.SnakeBiteChallengeManager;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamagePipeline;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.damage.IncomingDamageModifier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AnkhInvulnerability;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BoundSoul;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PulseInfection;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HalomethaneBurning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HolyLowBurinng;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicPoint;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Preparation;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.VitaeBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.Belief;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.DeadKnight;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.dicemage.DiceMageSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.TalentRequirement;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.moonlight.FatedDraw;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Drake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollShamanKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ai.AIModifier;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SentryRoom;
import com.shatteredpixel.shatteredpixeldungeon.effects.*;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.DogLeg;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.AlchemyMaterial;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.MagicPaper;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.AfterGlow;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.CrabArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SecondaryArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.EliteBadge;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.ExoticPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfMight;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfWealth;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ExoticScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ExoticCrystals;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShardOfOblivion;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.YetWand.HolyLand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Lucky;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Beecomb;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.KillBoatSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scythe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.journal.MobBestiary;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnakeSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.GameMath;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.function.BooleanSupplier;

public abstract class Mob extends Char {

	{
		actPriority = MOB_PRIO;

		alignment = Alignment.ENEMY;
	}

	public AiState SLEEPING     = new Sleeping();
	public AiState HUNTING		= new Hunting();
	public AiState WANDERING	= new Wandering();
	public AiState FLEEING		= new Fleeing();
	public AiState PASSIVE		= new Passive();
	public AiState state = SLEEPING;

	protected boolean vertical = false;

	public Class<? extends CharSprite> spriteClass;

	protected int target = -1;

	public int defenseSkill = 0;

	public int EXP = 1;
	public int maxLvl = Hero.MAX_LEVEL-1;

	// 六层一区多一层普通楼。首层不补怪，保留清完第一批就能升级的经验。
	public int experienceTenths(int base) {
		if (Dungeon.layout != FloorLayout.EXPANDED || (Dungeon.depth == 1 && Branches.MAIN.equals(Dungeon.branchId))
				|| hasProp(this, Property.BOSS) || hasProp(this, Property.BOSS_MINION)
				|| (Dungeon.hero != null && Dungeon.hero.buff(AscensionChallenge.class) != null)) return 10 * base;
		return 9 * base;
	}

	protected Char enemy;
	protected int enemyID = -1; //used for save/restore
	protected boolean enemySeen;
	protected boolean alerted = false;

	protected static final float TIME_TO_WAKE_UP = 1f;

	protected boolean firstAdded = true;
	private boolean strengthened;

	// 只标记从普通出怪表抽出的敌人，不改变同类的首领随从、任务角色和玩家召唤物。
	public final void strengthenForRegion() {
		if (firstAdded && alignment == Alignment.ENEMY && !hasProp(this, Property.BOSS)
				&& !hasProp(this, Property.MINIBOSS) && !hasProp(this, Property.BOSS_MINION)
				&& !hasProp(this, Property.NPC)) strengthened = true;
	}

	protected final void inheritRegion(Mob other) {
		if (strengthened) other.strengthenForRegion();
	}

	public final float spawnPower() {
		return strengthened ? 1.125f : 1f;
	}

	private int spawnHealth() {
		if (!strengthened) return HT;
		float target = HT * spawnPower();
		int rounded = Math.round(target / 5) * 5;
		// 能落在 10%~15% 内才取五的倍数，避免 20 点生命直接跳到 25。
		return rounded * 100 >= HT * 110 && rounded * 100 <= HT * 115 ? rounded : Math.round(target);
	}
	public final MobEquipment mobEquipment = new MobEquipment(this);

	public boolean eyeAttack = false;
	protected void onAdd(){
		// 没有巡逻路线的宝库守卫以首次入场位置为岗，读档和复活时保留已记录的岗位。
		if (patrol != null && (patrol.cells == null || patrol.cells.length == 0)) {
			patrol.cells = new int[]{pos};
			patrol.index = 0;
		}
		if (firstAdded) {
			if (Dungeon.isChallenged(Challenges.REAL_INTELLIGENCE)
					&& alignment == Alignment.ENEMY && !(this instanceof KingAltars.Vessel)) {
				mobEquipment.generate();
			}
			//modify health for ascension challenge if applicable, only on first add
			float percent = HP / (float) HT;
			
			// Apply Ascension Challenge modifier
			float ascensionMod = AscensionChallenge.statModifier(this);
			
			// Apply Cross Level Challenge modifier (next region: -30%, prev region: +30%)
			float crossLevelMod = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CrossLevelChallenge.statModifier(this);
			
			// Apply both modifiers
			HT = Math.round(spawnHealth() * ascensionMod * crossLevelMod);
			HP = Math.round(HT * percent);
			float might = RingOfMight.HTMultiplier(this);
			if (might != 1f) {
				HT = Math.max(1, Math.round(HT * might));
				HP = Math.min(HT, Math.round(HT * percent));
			}
			firstAdded = false;
		}
		FireCrystalFlower.refreshPower(this);
	}

	private static final String STATE	= "state";
	private static final String SEEN	= "seen";
	private static final String TARGET	= "target";
	private static final String MAX_LVL	= "max_lvl";
	private static final String STRENGTHENED = "strengthened";

	private static final String EYEATTACK = "eye_attack";

	private static final String ENEMY_ID	= "enemy_id";
	private static final String MATERIAL_ORIGIN = "material_origin";
	private boolean materialDropPending;

	public void markNaturalSpawn() {
		materialDropPending = AlchemyMaterial.hasSource(this);
	}

	private static final String INK_TRIGGERED = "ink_triggered";
	public boolean inkTriggered;
	private static final String NAMELESS_TARGET = "nameless_target";
	public boolean struckByNameless;
	private static final String ONLY_ACTDOWN = "only_actdown";

	public boolean onlyActDown = true;

	public Notes.Landmark landmark(){
		return null;
	}

	@Override
	public boolean isInvulnerable(Class effect) {
		return super.isInvulnerable(effect) || buff(AnkhInvulnerability.class) != null;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {

		if (materialDropPending) bundle.put(MATERIAL_ORIGIN, id());
		super.storeInBundle( bundle );

		if (patrol != null) patrol.store(bundle);
		if (patrol != null && state == patrol.search) {
			bundle.put(STATE, "VAULT_SEARCH");
		} else if (state == SLEEPING) {
			bundle.put( STATE, Sleeping.TAG );
		} else if (state == WANDERING) {
			bundle.put( STATE, Wandering.TAG );
		} else if (state == HUNTING) {
			bundle.put( STATE, Hunting.TAG );
		} else if (state == FLEEING) {
			bundle.put( STATE, Fleeing.TAG );
		} else if (state == PASSIVE) {
			bundle.put( STATE, Passive.TAG );
		}
		bundle.put( SEEN, enemySeen );
		bundle.put( TARGET, target );
		bundle.put( MAX_LVL, maxLvl );
		if (strengthened) bundle.put(STRENGTHENED, true);
		bundle.put(EYEATTACK, eyeAttack);

		if (enemy != null) {
			bundle.put(ENEMY_ID, enemy.id() );
		}

		bundle.put(ONLY_ACTDOWN,onlyActDown);
		if (inkTriggered) bundle.put(INK_TRIGGERED, true);
		if (struckByNameless) bundle.put(NAMELESS_TARGET, id());
		mobEquipment.storeInBundle(bundle);

	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {

		super.restoreFromBundle( bundle );
		// 分身诅咒会整份复制怪物存档，但副本有新的角色编号，不能继承掉落资格。
		materialDropPending = bundle.contains(MATERIAL_ORIGIN) && bundle.getInt(MATERIAL_ORIGIN) == id();

		String state = bundle.getString( STATE );
		if (patrol != null) patrol.restore(bundle);
		if (patrol != null && state.equals("VAULT_SEARCH")) {
			this.state = patrol.search;
		} else if (state.equals( Sleeping.TAG )) {
			this.state = SLEEPING;
		} else if (state.equals( Wandering.TAG )) {
			this.state = WANDERING;
		} else if (state.equals( Hunting.TAG )) {
			this.state = HUNTING;
		} else if (state.equals( Fleeing.TAG )) {
			this.state = FLEEING;
		} else if (state.equals( Passive.TAG )) {
			this.state = PASSIVE;
		}

		enemySeen = bundle.getBoolean( SEEN );

		target = bundle.getInt( TARGET );

		if (bundle.contains(MAX_LVL)) maxLvl = bundle.getInt(MAX_LVL);
		strengthened = bundle.getBoolean(STRENGTHENED);

		if (bundle.contains(ENEMY_ID)) {
			enemyID = bundle.getInt(ENEMY_ID);
		}

		inkTriggered = bundle.getBoolean(INK_TRIGGERED);
		struckByNameless = bundle.contains(NAMELESS_TARGET) && bundle.getInt(NAMELESS_TARGET) == id();
		if(bundle.contains(ONLY_ACTDOWN)){
			onlyActDown = bundle.getBoolean(ONLY_ACTDOWN);
		}


		eyeAttack = bundle.getBoolean(EYEATTACK);
		mobEquipment.restoreFromBundle(bundle);
		//no need to actually save this, must be false
		firstAdded = false;
	}

	//mobs need to remember their targets after every actor is added
	public void restoreEnemy(){
		// 手术只记录召唤物编号，等英雄和本层角色都读完再恢复阵营，兼容旧档。
		MagicPoint magic = MagicPoint.inst();
		if (magic != null && magic.activeSurgerySummon() == id()) {
			alignment = Alignment.ALLY;
			FireCrystalFlower.refreshPower(this);
		}
		if (enemyID != -1 && enemy == null) enemy = (Char)Actor.findById(enemyID);
	}

	public CharSprite sprite() {
		// Snake Bite challenge: all mobs use snake sprite (except those with special sprites)
		if (SnakeBiteChallengeManager.shouldReplaceMobSprite(this)){
			return new SnakeSprite();
		}
		return Reflection.newInstance(spriteClass);
	}

	@Override
	protected boolean act() {

		super.act();




		boolean isSpMob = properties.contains(Property.DEMONIC) || properties.contains(Property.UNDEAD);
		if(Dungeon.level.map[pos] == Terrain.HOLY_LAND){
			if(isAlive()){
				if(isSpMob){
					Buff.affect(this, HolyLand.DemonSlowSpeed.class, 3f);
					Buff.affect(this, HolyLand.DemonDmage.class).set(100, 1);
				}
				if(!flying && !isSpMob){
					Buff.affect(this, HolyLand.MobSlowSpeed.class, 3f);
					if(Dungeon.hero.pointsInTalent(Talent.SKY_TOWER)>=3){
						Buff.affect(this, HolyLand.DemonDmage.class).set(100, 1);
					}
				}

				// DoggingDog on 20250818
				if(hero.hasTalent(Talent.SOUL_POSSESSION)){
					if(Random.Float(0,100)<1f+hero.pointsInTalent(Talent.SOUL_POSSESSION) * 0.5f){
						if (!this.isImmune(ScrollOfSirensSong.Enthralled.class)) {
							AllyBuff.affectAndLoot(this, hero, ScrollOfSirensSong.Enthralled.class);
							PotionOfHealing.heal(this);
						}
					}
				}
				//

			}
		} else {
			Buff.detach(this, HolyLand.DemonSlowSpeed.class);
			Buff.detach(this, HolyLand.MobSlowSpeed.class);
		}

		return actAfterTerrain();
	}

	// 需要等待同刻的其他行动时，从这里恢复，避免再次触发脚下地形的回合效果。
	protected boolean actAfterTerrain() {
		boolean justAlerted = alerted;
		alerted = false;

		if (justAlerted){
			sprite.showAlert();
		} else {
			sprite.hideAlert();
			sprite.hideLost();
		}

		if (paralysed > 0) {
			enemySeen = false;
			spend( TICK );
			return true;
		}

		if (buff(Terror.class) != null || buff(Dread.class) != null ){
			state = FLEEING;
		}

		enemy = chooseEnemy();

		boolean enemyInFOV = canSeeEnemy(enemy);

		//prevents action, but still updates enemy seen status
		if (buff(Feint.AfterImage.FeintConfusion.class) != null){
			enemySeen = enemyInFOV;
			spend( TICK );
			return true;
		}

		// 特殊追击也先检查诱饵。首领仍按原先的规则，仅在普通追击寻路时考虑诱饵。
		if (Dungeon.level.mayHaveLures && (state == HUNTING || state == WANDERING)
				&& !isLureBoss() && canTakeBait()) {
			int oldPos = pos;
			if (followLure()) {
				enemySeen = state == HUNTING && enemyInFOV;
				return finishStep(oldPos);
			}
		}
		return state.act( enemyInFOV, justAlerted );
	}

	protected boolean canSeeEnemy(Char ch) {
		return ch != null && ch.isAlive() && fieldOfView[ch.pos] && ch.invisible <= 0
				&& (ch != Dungeon.hero || !com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Profane.hides(this, Dungeon.hero));
	}

	//FIXME this is sort of a band-aid correction for allies needing more intelligent behaviour
	protected boolean intelligentAlly = false;

	protected Char chooseEnemy() {

		Dread dread = buff( Dread.class );
		if (dread != null) {
			Char source = (Char)Actor.findById( dread.object );
			if (source != null) {
				return source;
			}
		}

		Terror terror = buff( Terror.class );
		if (terror != null) {
			Char source = (Char)Actor.findById( terror.object );
			if (source != null) {
				return source;
			}
		}

		//if we are an alert enemy, auto-hunt a target that is affected by aggression, even another enemy
		if ((alignment == Alignment.ENEMY || buff(Amok.class) != null ) && state != PASSIVE && state != SLEEPING) {
			if (enemy != null && enemy.buff(StoneOfAggression.Aggression.class) != null){
				state = HUNTING;
				return enemy;
			}
			for (Char ch : Actor.chars()) {
				if (ch != this && fieldOfView[ch.pos] &&
						ch.buff(StoneOfAggression.Aggression.class) != null) {
					state = HUNTING;
					return ch;
				}
			}
		}

		//find a new enemy if..
		boolean newEnemy = false;
		//we have no enemy, or the current one is dead/missing
		if ( enemy == null || !enemy.isAlive() || !Actor.chars().contains(enemy) || state == WANDERING) {
			newEnemy = true;
			//We are amoked and current enemy is the hero
		} else if (buff( Amok.class ) != null && enemy == Dungeon.hero) {
			newEnemy = true;
			//We are charmed and current enemy is what charmed us
		} else if (buff(Charm.class) != null && buff(Charm.class).object == enemy.id()) {
			newEnemy = true;
		}

		//additionally, if we are an ally, find a new enemy if...
		if (!newEnemy && alignment == Alignment.ALLY){
			//current enemy is also an ally
			if (enemy.alignment == Alignment.ALLY){
				newEnemy = true;
				//current enemy is invulnerable
			} else if (enemy.isInvulnerable(getClass())){
				newEnemy = true;
			}
		}

		if ( newEnemy ) {

			HashSet<Char> enemies = new HashSet<>();

			//if we are amoked...
			if ( buff(Amok.class) != null) {
				//try to find an enemy mob to attack first.
				for (Mob mob : Dungeon.level.mobs)
					if (mob.alignment == Alignment.ENEMY && mob != this
							&& fieldOfView[mob.pos] && mob.invisible <= 0) {
						enemies.add(mob);
					}

				if (enemies.isEmpty()) {
					//try to find ally mobs to attack second.
					for (Mob mob : Dungeon.level.mobs)
						if (mob.alignment == Alignment.ALLY && mob != this
								&& fieldOfView[mob.pos] && mob.invisible <= 0) {
							enemies.add(mob);
						}

					if (enemies.isEmpty()) {
						//try to find the hero third
						if (fieldOfView[Dungeon.hero.pos] && Dungeon.hero.invisible <= 0) {
							enemies.add(Dungeon.hero);
						}
					}
				}

				//if we are an ally...
			} else if ( alignment == Alignment.ALLY ) {
				//look for hostile mobs to attack
				for (Mob mob : Dungeon.level.mobs)
					if (mob.alignment == Alignment.ENEMY && fieldOfView[mob.pos]
							&& mob.invisible <= 0 && !mob.isInvulnerable(getClass()))
						//do not target passive mobs
						//intelligent allies also don't target mobs which are wandering or asleep
						if (mob.state != mob.PASSIVE &&
								(!intelligentAlly || (mob.state != mob.SLEEPING && mob.state != mob.WANDERING))) {
							enemies.add(mob);
						}

				//if we are an enemy...
			} else if (alignment == Alignment.ENEMY) {
				//look for ally mobs to attack
				for (Mob mob : Dungeon.level.mobs)
					if (mob.alignment == Alignment.ALLY && fieldOfView[mob.pos] && mob.invisible <= 0)
						enemies.add(mob);

				//and look for the hero
				if (fieldOfView[Dungeon.hero.pos] && Dungeon.hero.invisible <= 0) {
					enemies.add(Dungeon.hero);
				}

			}

			//do not target anything that's charming us
			Charm charm = buff( Charm.class );
			if (charm != null){
				Char source = (Char)Actor.findById( charm.object );
				if (source != null && enemies.contains(source) && enemies.size() > 1){
					enemies.remove(source);
				}
			}

			//neutral characters in particular do not choose enemies.
			if (enemies.isEmpty()){
				return null;
			} else {
				//go after the closest potential enemy, preferring enemies that can be reached/attacked, and the hero if two are equidistant
				PathFinder.buildDistanceMap(pos, Dungeon.findPassable(this, Dungeon.level.passable, fieldOfView, true));
				Char closest = null;

				for (Char curr : enemies){
					if (closest == null){
						closest = curr;
					} else if (canAttack(closest) && !canAttack(curr)){
						continue;
					} else if ((canAttack(curr) && !canAttack(closest))
							|| (PathFinder.distance[curr.pos] < PathFinder.distance[closest.pos])){
						closest = curr;
					} else if ( curr == Dungeon.hero &&
							(PathFinder.distance[curr.pos] == PathFinder.distance[closest.pos]) || (canAttack(curr) && canAttack(closest))){
						closest = curr;
					}
				}
				//if we were going to target the hero, but an afterimage exists, target that instead
				if (closest == Dungeon.hero){
					for (Char ch : enemies){
						if (ch instanceof Feint.AfterImage){
							closest = ch;
							break;
						}
					}
				}

				return closest;
			}

		} else
			return enemy;
	}

	@Override
	public boolean add( Buff buff ) {
		if (super.add( buff )) {
			if (buff instanceof Amok || buff instanceof AllyBuff) {
				state = HUNTING;
			} else if (buff instanceof Terror || buff instanceof Dread) {
				state = FLEEING;
			} else if (buff instanceof Sleep) {
				state = SLEEPING;
				postpone(Sleep.SWS);
			}
			return true;
		}
		return false;
	}

	@Override
	public boolean remove( Buff buff ) {
		if (super.remove( buff )) {
			if ((buff instanceof Terror && buff(Dread.class) == null)
					|| (buff instanceof Dread && buff(Terror.class) == null)) {
				if (enemySeen) {
					sprite.showStatus(CharSprite.WARNING, Messages.get(this, "rage"));
					state = HUNTING;
				} else {
					state = WANDERING;
				}
			}
			return true;
		}
		return false;
	}

	protected boolean canAttack( Char enemy ) {
		if (Dungeon.level.adjacent( pos, enemy.pos )){
			return true;
		}
		if (mobEquipment.weapon != null && mobEquipment.weapon.canReach(this, enemy.pos)) {
			return true;
		}
		for (ChampionEnemy buff : buffs(ChampionEnemy.class)){
			if (buff.canAttackWithExtraReach( enemy )){
				return true;
			}
		}
		return false;
	}

	private boolean cellIsPathable( int cell ){
		if (!Dungeon.level.passable[cell]){
			if (flying || buff(Amok.class) != null){
				if (!Dungeon.level.avoid[cell]){
					return false;
				}
			} else {
				return false;
			}
		}
		if (Char.hasProp(this, Char.Property.LARGE) && !Dungeon.level.openSpace[cell]){
			return false;
		}
		if (Actor.findChar(cell) != null){
			return false;
		}

		return true;
	}

	protected boolean getCloser( int target ) {

		if (rooted || target == pos || !Dungeon.level.insideMap(target)) {
			return false;
		}

		int step = -1;

		if (Dungeon.level.adjacent( pos, target )) {

			path = null;

			if (cellIsPathable(target)) {
				step = target;
			}

		} else {

			boolean newPath = false;
			// 游荡沿用原来的容忍度，追击、调查等状态更早检查同伴让出的捷径。
			float detour = state == WANDERING ? 2f : 1.33f;
			if (path == null || path.isEmpty()
					|| !Dungeon.level.adjacent(pos, path.getFirst())
					|| path.size() > detour * Dungeon.level.distance(pos, target))
				newPath = true;
			else if (path.getLast() != target) {
				//if the new target is adjacent to the end of the path, adjust for that
				//rather than scrapping the whole path.
				if (Dungeon.level.adjacent(target, path.getLast())) {
					int last = path.removeLast();

					if (path.isEmpty()) {

						//shorten for a closer one
						if (Dungeon.level.adjacent(target, pos)) {
							path.add(target);
							//extend the path for a further target
						} else {
							path.add(last);
							path.add(target);
						}

					} else {
						//if the new target is simply 1 earlier in the path shorten the path
						if (path.getLast() == target) {

							//if the new target is closer/same, need to modify end of path
						} else if (Dungeon.level.adjacent(target, path.getLast())) {
							path.add(target);

							//if the new target is further away, need to extend the path
						} else {
							path.add(last);
							path.add(target);
						}
					}

				} else {
					newPath = true;
				}

			}

			//checks if the next cell along the current path can be stepped into
			if (!newPath) {
				int nextCell = path.removeFirst();
				if (!cellIsPathable(nextCell)) {

					newPath = true;
					//If the next cell on the path can't be moved into, see if there is another cell that could replace it
					if (!path.isEmpty()) {
						for (int i : PathFinder.NEIGHBOURS8) {
							if (Dungeon.level.adjacent(pos, nextCell + i) && Dungeon.level.adjacent(nextCell + i, path.getFirst())) {
								if (cellIsPathable(nextCell+i)) {
									path.addFirst(nextCell+i);
									newPath = false;
									break;
								}
							}
						}
					}
				} else {
					path.addFirst(nextCell);
				}
			}

			//generate a new path
			if (newPath) {
				// 追击和宝库调查可以等同伴让路，普通巡逻仍按完整路线走。
				PathFinder.Path full = Dungeon.findPath(this, target, Dungeon.level.passable, fieldOfView, true);
				if (state != HUNTING && !investigatingVault()) {
					path = full;
				} else {
					//otherwise, check if other characters are forcing us to take a very slow route
					// and don't try to go around them yet in response, basically assume their blockage is temporary
					PathFinder.Path ignoreChars = Dungeon.findPath(this, target, Dungeon.level.passable, fieldOfView, false);
					if (ignoreChars != null && (full == null || (full.size() > 2*ignoreChars.size()
							&& !BreakBallEntity.blocksShortcut(this, ignoreChars)))){
						//check if first cell of shorter path is valid. If it is, use new shorter path. Otherwise do nothing and wait.
						path = ignoreChars;
						if (!cellIsPathable(ignoreChars.getFirst())) {
							return false;
						}
					} else {
						path = full;
					}
				}
			}

			if (path != null) {
				step = path.removeFirst();
			} else {
				return false;
			}
		}
		if (step != -1) {
			vertical= step / Dungeon.level.width() != pos / Dungeon.level.width();
			move( step );
			return true;
		} else {
			return false;
		}
	}

	protected boolean getFurther( int target ) {
		if (rooted || target == pos) {
			return false;
		}

		int step = Dungeon.flee( this, target, Dungeon.level.passable, fieldOfView, true );
		if (step != -1) {
			vertical= step / Dungeon.level.width() != pos / Dungeon.level.width();
			move( step );
			return true;
		} else {
			return false;
		}
	}

	@Override
	public void updateSpriteState() {
		super.updateSpriteState();
		if (Dungeon.hero.buff(TimekeepersHourglass.timeFreeze.class) != null
				|| Dungeon.hero.buff(Swiftthistle.TimeBubble.class) != null)
			sprite.add( CharSprite.State.PARALYSED );
	}

	// 和水晶尖塔一样，每次重新瞄准只计算一次。极慢动作结束前仍保留一次躲避机会。
	protected static float warningDelay(float base) {
		return GameMath.gate(base, (int) Math.ceil(Dungeon.hero.cooldown()), 3*base);
	}

	protected final void spendWarningTurn() {
		spendConstant(warningDelay(TICK));
		postpone(Dungeon.hero.cooldown());
	}

	protected final void spendWarningAttack(float delay) {
		spend(warningDelay(delay));
		postpone(Dungeon.hero.cooldown());
	}

	// 只用于会跟着施法者位移的危险区域。固定落点的招式不需要重新瞄准。
	public interface MovingWarning {
		void refreshWarning();
	}

	private volatile int cellWarningId;

	// 默认红框按秒淡出。需要玩家走位的标记随本次瞄准结束，重建精灵时替换旧标记。
	protected final void showWarningCells(Iterable<Integer> cells, BooleanSupplier warningValid) {
		final int id = ++cellWarningId;
		for (int cell : cells) {
			showWarningCell(cell, () -> id == cellWarningId && warningValid.getAsBoolean());
		}
	}

	// 落石由各自的延迟效果控制，不能让下一次瞄准清掉仍未落下的石头。
	final void showWarningCell(int cell, BooleanSupplier warningValid) {
		Level level = Dungeon.level;
		if (level == null || sprite == null || sprite.parent == null || !level.insideMap(cell)) return;
		TargetedCell warning = new TargetedCell(cell, 0xFF0000) {
			@Override
			public void update() {
				if (Dungeon.level != level || !level.mobs.contains(Mob.this)
						|| !warningValid.getAsBoolean()) killAndErase();
				else visible = level.heroFOV[cell];
			}
		};
		warning.visible = level.heroFOV[cell];
		sprite.parent.addToBack(warning);
	}

	public float attackDelay() {
		float delay = 1f;
		if ( buff(Adrenaline.class) != null) delay /= 1.5f;
		if (mobEquipment.weapon != null) {
			delay *= mobEquipment.weapon.delayFactor(this);
		} else {
			delay /= RingOfFuror.attackSpeedMultiplier(this);
		}
		return delay;
	}

	// 只在普通武器攻击前调用。返回 true 时本次行动已经耗时，没有需要等待的动画回调。
	protected final boolean windUpWeapon() {
		if (!mobEquipment.beginWindup()) return false;
		if (sprite != null && sprite.visible && sprite.parent != null) {
			sprite.showStatus(CharSprite.DEFAULT, Messages.get(Hero.class, "wait"));
			Sample.INSTANCE.play(Assets.Sounds.KILL_BOAT_SWORD_SWING);
		}
		spend(TICK);
		return true;
	}

	protected boolean doAttack( Char enemy ) {
		if (windUpWeapon()) return true;

		if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
			sprite.attack( enemy.pos );
			return false;

		} else {
			attack( enemy );
			Invisibility.dispel(this);
			spend( attackDelay() );
			return true;
		}
	}

	@Override
	public void onAttackComplete() {
		attack( enemy );
		Invisibility.dispel(this);
		spend( attackDelay() );
		super.onAttackComplete();
	}

	@Override
	public int defenseSkill( Char enemy ) {
		if ( !surprisedBy(enemy)
				&& paralysed == 0
				&& !(alignment == Alignment.ALLY && enemy == Dungeon.hero)) {
			return this.defenseSkill;
		} else {
			return 0;
		}
	}

		@Override
		public int defenseProc( Char enemy, int damage ) {

			// 拉莱耶反弹已迁移至 Rlyeh 订阅 AttackEvent 处理

			if (enemy instanceof Hero
					&& ((Hero) enemy).belongings.attackingWeapon() instanceof MissileWeapon){
				Statistics.thrownAttacks++;
				Badges.validateHuntressUnlock();
			}

			if (surprisedBy(enemy)) {
				Statistics.sneakAttacks++;
				Badges.validateRogueUnlock();
				//TODO this is somewhat messy, it would be nicer to not have to manually handle delays here
				// playing the strong hit sound might work best as another property of weapon?
				if (Dungeon.hero.belongings.attackingWeapon() instanceof SpiritBow.SpiritArrow
						|| Dungeon.hero.belongings.attackingWeapon() instanceof Dart){
					Sample.INSTANCE.playDelayed(Assets.Sounds.HIT_STRONG, 0.125f);
				} else {
					Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG);
				}
				if (enemy.buff(Preparation.class) != null) {
					Wound.hit(this);
				} else {
					Surprise.hit(this);
				}
			}

			//if attacked by something else than current target, and that thing is closer, switch targets
			if (this.enemy == null
					|| (enemy != this.enemy && (Dungeon.level.distance(pos, enemy.pos) < Dungeon.level.distance(pos, this.enemy.pos)))) {
				aggro(enemy);
				target = enemy.pos;
			}

			if (buff(SoulMark.class) != null) {
				int restoration = Math.min(damage, HP+shielding());

				//physical damage that doesn't come from the hero is less effective
				if (enemy != Dungeon.hero){
					restoration = Math.round(restoration * 0.4f*Dungeon.hero.pointsInTalent(Talent.SOUL_SIPHON)/3f);
				}

				if (restoration > 0) {
					Buff.affect(Dungeon.hero, Hunger.class).affectHunger(restoration*Dungeon.hero.pointsInTalent(Talent.SOUL_EATER)/3f);

					if(hero.hasTalent(Talent.DESPERATE_POWER)){
						float mulRate =mul4DesperatePower(this);
						restoration = (int)(restoration * mulRate);
					}

					if (hero.heal((int) Math.ceil(restoration * 0.4f)) > 0) {
						if (hero.buff(AfterGlow.Warmth.class) != null) {
							hero.buff(AfterGlow.Warmth.class).getWarmth();
						}
						hero.sprite.emitter().burst(Speck.factory(Speck.HEALING), 1);
					}
				}

			}

			return super.defenseProc(enemy, damage);
		}

		@Override
		public float speed() {
			float speed = super.speed() * AscensionChallenge.enemySpeedModifier(this);
			if (mobEquipment.armor != null) speed = mobEquipment.armor.speedFactor(this, speed);
			return speed * RingOfHaste.speedMultiplier(this)
					* com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.Warden.grassSpeedFactor(this);
		}

		public final boolean surprisedBy( Char enemy ){
			return surprisedBy( enemy, true);
		}

		public boolean surprisedBy( Char enemy, boolean attacking ){
			return enemy == Dungeon.hero
					&& (enemy.invisible > 0 || !enemySeen || (fieldOfView != null && fieldOfView.length == Dungeon.level.length() && !fieldOfView[enemy.pos])
						|| (attacking && com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.LittleKnight.shieldPoke( enemy )))
					&& (!attacking || enemy.canSurpriseAttack());
		}

		//whether the hero should interact with the mob (true) or attack it (false)
		public boolean heroShouldInteract(){
			return alignment != Alignment.ENEMY && buff(Amok.class) == null;
		}

		public void aggro( Char ch ) {
			aggroDirectly( ch );
		}

		// 已逐个检查即时视野的效果只改变自身目标，不向召唤物转发。
		public final void aggroDirectly( Char ch ) {
			enemy = ch;
			if (state != PASSIVE){
				state = HUNTING;
			}
		}

		public void clearEnemy(){
			enemy = null;
		enemySeen = false;
		if (state == HUNTING) state = WANDERING;
	}

	public boolean isTargeting( Char ch){
		return enemy == ch;
	}

	public Char getEnemy(){
		return enemy;
	}

	/** 只区分走普通攻击结算的射击。长柄、精英额外触及距离仍属近战。 */
	public boolean usesRangedAttack(Char target) {
		return false;
	}

	// 镜像和玫瑰幽灵各自结算伤害和附魔。借用的武器只补充出手前摇和命中特效，
	// 若交给 attackingWeapon()，会覆盖镜像的半伤计算并重复结算附魔。
	public Item borrowedWeapon() {
		return null;
	}

	@Override
	public Item attackingWeapon() {
		return mobEquipment.weapon != null ? mobEquipment.weapon : super.attackingWeapon();
	}

	@Override
	public Armor armor() {
		return mobEquipment.armor != null ? mobEquipment.armor : super.armor();
	}

	@Override
	protected void collectDamageModifiers(java.util.List<IncomingDamageModifier> out) {
		super.collectDamageModifiers(out);
		// 经攻击武器访问器收集：Statue / RoyalGuard 等持有独立武器字段的怪无需再覆写
		addDamageModifier(out, attackingWeapon());
		addDamageModifier(out, mobEquipment.artifact);
		addDamageModifier(out, mobEquipment.misc);
		addDamageModifier(out, mobEquipment.ring);
	}

	@Override
	public int damageRoll() {
		if (mobEquipment.weapon == null) {
			return RingOfForce.damageRoll(this);
		}
		return super.damageRoll();
	}

	/** 查找当前可影响 AI 的修改器：先看 Buff，再看攻击武器的 aiTag。 */
	public AIModifier aiModifier() {
		for (Buff b : buffs()) {
			if (b instanceof AIModifier) return (AIModifier) b;
		}
		Item w = attackingWeapon();
		if (w instanceof Weapon) return ((Weapon) w).aiModifier();
		return null;
	}

	/** AIModifier 执行原语：朝目标移动一步（走原有路径/开门逻辑），返回是否成功移动。 */
	public boolean aiMoveTo(int target) {
		int oldPos = pos;
		if (getCloser(target)) {
			spend(1f / speed());
			moveSprite(oldPos, pos);
			return true;
		}
		return false;
	}

	/** AIModifier 执行原语：原地等待一段时间。 */
	public void aiWait(float time) {
		spend(time);
	}

	@Override
	public void damage( DamageInfo info ) {
		if (banished) return;
		Object src = info.getSource();
		if (!isInvulnerable(src.getClass())) {
			if (state == SLEEPING) {
				state = WANDERING;
			}
			if (state != HUNTING && !(src instanceof Corruption)) {
				alerted = true;
			}
		}

		// 次要护甲对这次伤害的修正与触发，各件的规则在 SecondaryArmor 及其子类里
		SecondaryArmor.procMobDamage(this, info);

		if(buff(HolyLowBurinng.class) !=null || buff(HalomethaneBurning.class)!=null){
			info.addFinalMultModifier(1.3f, "holy burn");
		}

		super.damage( info );
	}


	// 度化不经过 die 和 destroy，既不掉落也不触发击杀统计、经验或升天奖励。
	public void banish() {
		if (!isActive() || !Dungeon.level.mobs.remove(this)) return;
		banished = true;
		removeFromWorld();
		if (sprite != null) sprite.fadeAway();
		Dungeon.observe();
		GameScene.updateFog(pos, 2);
	}

	@Override
	public void destroy() {
		if (banished) return;

		super.destroy();

		Dungeon.level.mobs.remove( this );

		if (Dungeon.hero.buff(MindVision.class) != null || Dungeon.hero.hasTalent(Talent.SOUL_NOWIFI) && !(HP > HT *  (hero.pointsInTalent(Talent.SOUL_NOWIFI)>=2 ? 0.4 : 0.25)  )){
			Dungeon.observe();
			GameScene.updateFog(pos, 2);
		}

		if (Dungeon.hero.isAlive()) {

			if (alignment == Alignment.ENEMY) {
				Statistics.enemiesSlain++;
				Badges.validateMonstersSlain();
				Statistics.qualifiedForNoKilling = false;
				MobBestiary.setSeen(getClass());
				MobBestiary.countEncounter(getClass());

				AscensionChallenge.processEnemyKill(this);

				int exp = Dungeon.hero.lvl <= maxLvl ? EXP : 0;

				//during ascent, under-levelled enemies grant 10 xp each until level 30
				// after this enemy kills which reduce the amulet curse still grant 10 effective xp
				// for the purposes of on-exp effects, see AscensionChallenge.processEnemyKill
				if (Dungeon.hero.buff(AscensionChallenge.class) != null &&
						exp == 0 && maxLvl > 0 && EXP > 0 && Dungeon.hero.lvl < Hero.MAX_LEVEL){
					exp = Math.round(10 * spawningWeight());
				}

				float Rbelief = Dungeon.hero.lvl <= maxLvl ? 1f+0.2f*Dungeon.floorScalingDepth()/5f : 0f;
				Belief belief = hero.buff(Belief.class);
				if (belief != null && hero.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.quest.SmallWoodenCross.class) != null) {
					belief.getBelief(Rbelief);
					if (hero.hasSubClass(HeroSubClasses.REDCARDINAL) && exp >= 10) {
						belief.getBelief(1f);
					}
				}

				if(hero.pointsInTalent(Talent.IRON_SUN)>=3){
					int expBarrier = Dungeon.hero.lvl <= maxLvl ? exp : 0;
					if(expBarrier != 0){
						Buff.affect(hero, Barrier.class).setShield( expBarrier );
					}

				}

				if (exp == 0 && Dungeon.level instanceof VaultLevel && Dungeon.hero.belongings.ring() != null) {
					Dungeon.hero.belongings.ring().onHeroGainExp(0.2f, Dungeon.hero);
				}
				hero.earnKillExp(hero.rectorDeadKngithDeadMode ? 0 : exp, this);

				if (Dungeon.hero.hasSubClass(HeroSubClasses.MONK)){
					Buff.affect(Dungeon.hero, MonkEnergy.class).gainEnergy(this);
				}
			}
		}
	}

	@Override
	public void die( Object cause ) {
		if (banished) return;
		// 尸鬼断链时已从本层移除。临时倒地、度化和变身不经过此入口。
		PulseInfection infection = buff(PulseInfection.class);
		if (infection != null) infection.died();
		boolean inCourt = Dungeon.level instanceof CityBossLevel
				&& (Dungeon.level.mobs.contains(this) || cause instanceof Ghoul.GhoulLifeLink);
		BoundSoul soul = buff(BoundSoul.class);
		if (soul != null) soul.release();
		boolean rollMaterial = materialDropPending;
		materialDropPending = false;

		MagicPoint magicPoint = hero == null ? null : hero.buff(MagicPoint.class);
		if (hero != null && hero.hasSubClass(HeroSubClasses.DICE_MAGE) && magicPoint == null
				&& alignment == Alignment.ENEMY
				&& (Dungeon.level.heroFOV[pos] || cause == hero || cause instanceof Weapon
					|| cause instanceof Wand || cause instanceof DiceMageSpell)) {
			magicPoint = Buff.affect(hero, MagicPoint.class);
		}
		if (magicPoint != null && TalentRequirement.isActive(hero, MagicPoint.class)
				&& alignment == Alignment.ENEMY) {
			if (cause == hero || cause instanceof Weapon || cause instanceof Wand || cause instanceof DiceMageSpell) {
				magicPoint.recordKill(getClass());
			}
			if (Dungeon.level.heroFOV[pos]) magicPoint.gainKillPoint();
		}

		//怪正占着回合（比如攻击动画播到一半、在等动画回调）时被别的东西打死，死亡动画会顶掉原来的动画，
		//那个回调永远不来，回合就永久卡在这只死怪身上。所以死的时候如果正轮到它，就把回合交出去。
		//next() 只在「当前行动者就是自己」时才起作用，其它情况是空操作；怪在自己回合里正常死掉时多调一次也无害。
		//这句原来只对狙击手生效（给疾风骤雨的追加箭兜底），其它在回合外结算伤害的效果照样会卡死。
		next();


		if(cause instanceof Wand && hero.pointsInTalent(Talent.SMART_BLESSING)>=2){
			Belief creaditSkills = hero.buff(Belief.class);
			if (creaditSkills != null) {
				creaditSkills.getBelief(0.33f);
			}
		}

		//执行模式
		if(hero.rectorDeadKngithDeadMode && cause == hero){
			DeadKnight.onExecution(hero, this);
			for (Mob mob : Dungeon.level.mobs.toArray( new Mob[0] )) {
				if (mob.alignment == Char.Alignment.ENEMY && Dungeon.level.heroFOV[mob.pos]) {
					CellEmitter.center( mob.pos ).start( ShadowParticle.UP, 0.05f, 10 );
					mob.damage(DamageInfo.indirect(mob.EXP, DamageType.LIGHTNING, this, new DM100.LightningBolt()));
					//流血和闪电打的是同一批目标（视野内的敌人）；放在外面会连盟友、NPC 和看不见的怪一起流血
					if(mob.isAlive() && hero.hasTalent(Talent.BLACK_LOVE)){
						Buff.affect(mob, Bleeding.class).set(2 * hero.pointsInTalent(Talent.BLACK_LOVE));
					}
				}
			}
			int needTotal = Dungeon.floorScalingDepth();
			if(hero.lvl <= needTotal){
				switch (hero.pointsInTalent(Talent.EXP_IMPOTION)){
					case 1:
						Dungeon.hero.earnExp(6, getClass());
						Buff.affect(hero, VitaeBuff.class).addVitae(2);
						break;
					case 2:
						Dungeon.hero.earnExp(9, getClass());
						Buff.affect(hero, VitaeBuff.class).addVitae(2);
						break;
					case 3:
						Dungeon.hero.earnExp(12, getClass());
						Buff.affect(hero, VitaeBuff.class).addVitae(2);
						break;
				}
			}
		}


		//击杀boss会直接获取15点信仰值
		Belief belief = hero.buff(Belief.class);
		if (belief != null && TalentRequirement.isActive(hero, Belief.class)
				&& properties.contains(Property.BOSS)) {
			belief.getBelief(15f);
		}

		//恩惠之雨 牧师
		if (hero.hasTalent(Talent.RAIN_GRACE) && cause == hero && alignment == Alignment.ENEMY){
			if(hero.buff(Talent.Rain_Grace_Cooldown.class) == null){
				for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])){
					if (Dungeon.level.heroFOV[mob.pos] && mob != this && !DwarfMech.closedCockpit(mob)){
						if (mob.heal(hero.pointsInTalent(Talent.RAIN_GRACE)) > 0) {
							mob.sprite.emitter().start( Speck.factory( Speck.HEALING ), 0.4f, 4 );
						}
					}
				}
				if (hero.heal(hero.pointsInTalent(Talent.RAIN_GRACE)) > 0) {
					hero.sprite.emitter().start( Speck.factory( Speck.HEALING ), 0.4f, 4 );
				}
				Buff.affect(hero, Talent.Rain_Grace_Cooldown.class, 5f);
			}
		}

		Talent.PowerRecycleTracker prTracker = Dungeon.hero.buff(Talent.PowerRecycleTracker.class);
		if (prTracker != null ){
			int p=Dungeon.hero.pointsInTalent(Talent.POWER_RECYCLE);
			Buff.affect(Dungeon.hero, Recharging.class,4f);
			if (p>1) Buff.affect( Dungeon.hero, ArtifactRecharge.class).set(2f).ignoreHornOfPlenty = false;
			if (p>2) Dungeon.hero.buff(Hunger.class).satisfy(25f);
			ScrollOfRecharging.charge( Dungeon.hero );
		}

		if (Dungeon.hero.hasTalent(Talent.STORM_RUSH)){
			Buff.affect(Dungeon.hero, Haste.class,3f);
		}

		if (cause == Chasm.class){
			//50% chance to round up, 50% to round down
			if (EXP % 2 == 1) EXP += Random.Int(2);
			EXP /= 2;
		}

		if (alignment == Alignment.ENEMY){
			if (!(this instanceof KingAltars.Vessel)) {
				MagicPaper.dropOnKill(hero, this, cause);
				EngineerLoot.onDeath(hero, this);
				rollToDropLoot();
				mobEquipment.dropAll();
				if (rollMaterial) AlchemyMaterial.drop(this);
			}

			if (cause == Dungeon.hero || cause instanceof Weapon || cause instanceof Weapon.Enchantment){

				if (Dungeon.hero.hasTalent(Talent.LETHAL_MOMENTUM)) {
					Char attacker = DamagePipeline.activeAttacker(cause);
					if (attacker == null || attacker == Dungeon.hero) {
						Buff.affect(Dungeon.hero, Talent.LethalMomentumTracker.class, 1f);
					}
				}

				if (Dungeon.hero.hasTalent(Talent.IRON_WILL)){
					Buff.affect(Dungeon.hero, Barrier.class).setShield (1+Dungeon.hero.pointsInTalent(Talent.IRON_WILL));
				}

				if (Dungeon.hero.belongings.weapon() instanceof Beecomb) {
					Beecomb bc = (Beecomb) Dungeon.hero.belongings.weapon;
					bc.getCharge();
					updateQuickslot();
				} else if (Dungeon.hero.belongings.weapon instanceof Scythe){
					Buff.affect(Dungeon.hero, Scythe.scytheSac.class,5f);
				}
			}

		}

		if (Dungeon.hero.isAlive()) {
			// 空转和陷阱卡不经过投牌伤害，按击杀来源统一结算一次。
			boolean cardKill = alignment == Alignment.ENEMY && (cause instanceof Card || cause instanceof CardDeck
					|| cause instanceof Trap && ((Trap) cause).fromJokerCard
					|| cause instanceof Bomb && ((Bomb) cause).fromJokerCard);
			if (!Dungeon.level.heroFOV[pos]) {
				GLog.i(Messages.get(this, "died"));
			} else if (cardKill) {
				GLog.i(Messages.capitalize(Messages.get(Char.class, "defeat", name())));
			}
			if (cardKill) {
				CardEffects.BoneToGold gold = Dungeon.hero.buff(CardEffects.BoneToGold.class);
				if (gold != null) gold.onCardKill(Dungeon.hero, pos);
			}
		}

		boolean soulMarked = buff(SoulMark.class) != null;

		super.die( cause );
		if (inCourt) KingAltars.onDeath(this);

		EliteBadgeGetEnergy();

		if (!(this instanceof Wraith)
				&& soulMarked
				&& Random.Float() < (0.4f*Dungeon.hero.pointsInTalent(Talent.NECROMANCERS_MINIONS)/3f)){
			Wraith w = Wraith.spawnAt(pos, Wraith.class);
			if (w != null) {
				Buff.affect(w, Corruption.class);
				if (Dungeon.level.heroFOV[pos]) {
					CellEmitter.get(pos).burst(ShadowParticle.CURSE, 6);
					Sample.INSTANCE.play(Assets.Sounds.CURSED);
				}
			}
		}
	}

	public float lootChance(){
		float lootChance = this.lootChance;

		float dropBonus = RingOfWealth.dropChanceMultiplier( Dungeon.hero );

		Talent.BountyHunterTracker bhTracker = Dungeon.hero.buff(Talent.BountyHunterTracker.class);
		if (bhTracker != null){
			Preparation prep = Dungeon.hero.buff(Preparation.class);
			if (prep != null){
				// 2/4/8/16% per prep level, multiplied by talent points
				float bhBonus = 0.02f * (float)Math.pow(2, prep.attackLevel()-1);
				bhBonus *= Dungeon.hero.pointsInTalent(Talent.BOUNTY_HUNTER);
				dropBonus += bhBonus;
			}
		}

		dropBonus += ShardOfOblivion.lootChanceMultiplier()-1f;

		// 皮甲特效：对豺狼类敌人增加掉落率
		Armor armor = Armor.baseOf(Dungeon.hero.belongings.armor());
		if (armor instanceof LeatherArmor && properties().contains(Char.Property.GNOLL)) {
			dropBonus += ((LeatherArmor) armor).gnollLootBonus();
		}

		return lootChance * dropBonus;
	}

	public void rollToDropLoot(){
		if (Dungeon.hero.lvl > maxLvl + 2) return;

		MasterThievesArmband.StolenTracker stolen = buff(MasterThievesArmband.StolenTracker.class);
		if (stolen == null || !stolen.itemWasStolen()) {
			if (Random.Float() < lootChance()) {
				Item loot = createLoot();
				if (loot != null) {
					Dungeon.level.drop(loot, pos).sprite.drop();
				}
			}
		}

		//ring of wealth logic
		if (Ring.getBuffedBonus(Dungeon.hero, RingOfWealth.Wealth.class) > 0) {
			int rolls = 1;
			if (properties.contains(Property.BOSS)) rolls = 15;
			else if (properties.contains(Property.MINIBOSS)) rolls = 5;
			ArrayList<Item> bonus = RingOfWealth.tryForBonusDrop(Dungeon.hero, rolls);
			if (bonus != null && !bonus.isEmpty()) {
				for (Item b : bonus) Dungeon.level.drop(b, pos).sprite.drop();
				RingOfWealth.showFlareForBonusDrop(sprite);
			}
		}

		//lucky enchant logic
		if (buff(Lucky.LuckProc.class) != null){
			Dungeon.level.drop(buff(Lucky.LuckProc.class).genLoot(), pos).sprite.drop();
			Lucky.showFlare(sprite);
		}

		//soul eater talent
		if (buff(SoulMark.class) != null &&
				Random.Int(10) < Dungeon.hero.pointsInTalent(Talent.SOUL_EATER)){
			// 击杀进食：恢复饥饿并触发进食相关天赋
			float soulFood = Hunger.STARVING / 6f;
			Buff.affect(Dungeon.hero, Hunger.class).satisfy(soulFood);
			Talent.onFoodEaten(Dungeon.hero, soulFood, null);
		}

		//搜刮地皮天赋：注定一抽消耗次数产生掉落
		FatedDraw.FatedDrawTracker fatedTracker = Dungeon.hero.buff(FatedDraw.FatedDrawTracker.class);
		if (fatedTracker != null && Dungeon.hero.hasTalent(Talent.LOOT_GROUND)) {
			Item lootItem = fatedTracker.tryGenLootGroundDrop(Dungeon.hero);
			if (lootItem != null) {
				Dungeon.level.drop(lootItem, pos).sprite.drop();
				RingOfWealth.showFlareForBonusDrop(sprite);
			}
		}

	}

	protected Object loot = null;
	protected float lootChance = 0;

	@SuppressWarnings("unchecked")
	public Item createLoot() {
		Item item;
		if (loot instanceof Generator.Category) {

			item = Generator.randomUsingDefaults( (Generator.Category)loot );

		} else if (loot instanceof Class<?>) {

			if (ExoticPotion.regToExo.containsKey(loot)){
				if (Random.Float() < ExoticCrystals.consumableExoticChance()){
					return Generator.random(ExoticPotion.regToExo.get(loot));
				}
			} else if (ExoticScroll.regToExo.containsKey(loot)){
				if (Random.Float() < ExoticCrystals.consumableExoticChance()){
					return Generator.random(ExoticScroll.regToExo.get(loot));
				}
			}

			item = Generator.random( (Class<? extends Item>)loot );

		} else {

			item = (Item)loot;

		}
		return item;
	}

	//how many mobs this one should count as when determining spawning totals
	public float spawningWeight(){
		return 1;
	}

	public boolean reset() {
		return false;
	}

	public void beckon( int cell ) {

		notice();

		if (state != HUNTING && state != FLEEING) {
			state = WANDERING;
		}
		target = cell;
	}

	/**
	 * 返回距此怪物最近、且在吸引范围(DogLeg.LURE_RANGE)内的一根活跃狗腿诱饵的位置；
	 * 没有则返回 -1。只有敌对怪物会被狗腿吸引。
	 */
	public int nearestLure() {
		if (!Dungeon.level.mayHaveLures || alignment != Alignment.ENEMY || hasProp(this, Property.IMMOVABLE)) return -1;

		int nearest = -1;
		int bestDist = Integer.MAX_VALUE;
		for (Heap heap : Dungeon.level.heaps.valueList()) {
			int d = Dungeon.level.distance(pos, heap.pos);
			if (d <= DogLeg.LURE_RANGE && d < bestDist && DogLeg.activeIn(heap) != null && Actor.findChar(heap.pos) == null) {
				bestDist = d;
				nearest = heap.pos;
			}
		}
		return nearest;
	}

	private boolean isLureBoss() {
		return hasProp(this, Property.BOSS) || hasProp(this, Property.MINIBOSS);
	}

	// 已承诺的技能由对应怪物先结算，不能被一次试走或脚下投掷取消。
	public boolean canTakeBait() {
		return alignment == Alignment.ENEMY && (state == SLEEPING || state == WANDERING || state == HUNTING)
				&& !hasProp(this, Property.IMMOVABLE) && buff(Terror.class) == null && buff(Dread.class) == null;
	}

	public void eatBaitInPlace() {
		// 直接扔在脚下时没有走路的那一步。不叠加到尚未结束的行动上。
		if (!isLureBoss()) postpone(1f / speed());
	}

	private boolean followLure() {
		int lure = nearestLure();
		if (lure == -1 || rooted) return false;

		// 按游荡寻路，避免蝎子等把诱饵当作需要拉开距离的敌人。走不通时仍可正常行动。
		AiState previous = state;
		state = WANDERING;
		try {
			if (!getCloser(lure)) return false;
			target = lure;
			return true;
		} finally {
			if (state == WANDERING) state = previous;
		}
	}

	private boolean finishStep(int oldPos) {
		float speedAdj = 1f;
		if (buff(CrabArmor.likeCrab.class) != null) speedAdj = vertical ? 5f / 6f : 1.75f;
		spend(1 / (speed() * speedAdj));
		return moveSprite(oldPos, pos);
	}

	public String description() {
		return Messages.get(this, "desc");
	}

	// 图鉴用的是临时实例。携带随机装备、倒计时等场上信息的怪物可以只展示通用介绍。
	public String journalDesc() {
		return description();
	}

	public String info(){
		String desc = description();
		if (mobEquipment.bladeReady()) desc += "\n\n" + Messages.get(KillBoatSword.class, "mob_ready");

		for (Buff b : buffs(ChampionEnemy.class)){
			desc += "\n\n_" + Messages.titleCase(b.name()) + "_\n" + b.desc();
		}

		return desc;
	}

	public void notice() {
		sprite.showAlert();
	}

	public void yell( String str ) {
		GLog.newLine();
		GLog.n( "%s: \"%s\" ", Messages.titleCase(name()), str );
	}

	public interface AiState {
		boolean act( boolean enemyInFOV, boolean justAlerted );
	}

	// 宝库守卫沿预设路线巡逻，发现英雄后先调查一回合。
	private VaultPatrol patrol;

	@Override
	public void move(int step, boolean travelling) {
		int from = pos;
		super.move(step, travelling);
		if (pos != from) mobEquipment.cancelWindup();
		if (patrol == null || !travelling || from == pos || !isAlive() || sprite == null
				|| sprite.visible || Dungeon.level.distance(pos, Dungeon.hero.pos) > 6) return;

		if (!Dungeon.level.visited[pos] && !Dungeon.level.mapped[pos]) {
			PathFinder.buildDistanceMap(Dungeon.hero.pos, Dungeon.level.passable, 6);
			if (PathFinder.distance[pos] != Integer.MAX_VALUE) {
				Dungeon.level.visited[pos] = true;
				GameScene.updateFog(pos, 1);
			}
		}
		sprite.showPatrolStep(from, pos);
	}

	protected void enableVaultPatrol() {
		boolean asleep = state == SLEEPING;
		boolean wandering = state == WANDERING;
		patrol = new VaultPatrol();
		WANDERING = patrol;
		SLEEPING = new Sleeping() {
			@Override
			protected void awaken(boolean inView) {
				super.awaken(inView);
				if (state == HUNTING) patrol.investigate();
			}
		};
		if (asleep) state = SLEEPING;
		if (wandering) state = WANDERING;
	}

	public void setupStealthGameplayWanderPositions(int[] cells, int index) {
		if (patrol == null) enableVaultPatrol();
		patrol.cells = cells;
		patrol.index = index;
	}

	public boolean investigatingVault() {
		return patrol != null && state == patrol.search;
	}

	private class VaultPatrol extends Wandering {
		int[] cells;
		int index, turns, previous = -1;

		void store(Bundle b) {
			if (cells != null) b.put("patrol_cells", cells);
			b.put("patrol_index", index);
			b.put("patrol_turns", turns);
			b.put("patrol_previous", previous);
		}

		void restore(Bundle b) {
			if (b.contains("patrol_cells")) cells = b.getIntArray("patrol_cells");
			index = b.getInt("patrol_index");
			turns = b.getInt("patrol_turns");
			previous = b.getInt("patrol_previous");
		}

		final AiState search = new Wandering() {
			@Override
			public boolean act(boolean inView, boolean justAlerted) {
				if (inView) {
					target = enemy.pos;
					float chance = 1f / (distance(enemy) / 2f + enemy.stealth());
					if (++turns == 1 && chance <= 1) chance -= 0.33f;
					if (justAlerted || Random.Float() < chance) return noticeEnemy();
				} else {
					turns = 0;
					if (target < 0 || Dungeon.level.distance(pos, target) <= 1) {
						sprite.showLost();
						state = WANDERING;
						target = patrol.randomDestination();
						spend(TICK);
						return true;
					}
				}
				return continueWandering();
			}
		};

		void investigate() {
			state = search;
			alerted = false;
			turns = 0;
			sprite.showLost();
		}

		@Override
		protected int randomDestination() {
			if (cells == null || cells.length == 0) return pos;
			index = (index + 1) % cells.length;
			return cells[index];
		}

		@Override
		public boolean act(boolean inView, boolean justAlerted) {
			if (inView && (justAlerted || Random.Float() < detection())) {
				noticeEnemy();
				investigate();
				spend(TICK);
				return true;
			}
			previous = pos;
			return continueWandering();
		}

		private float detection() {
			float d = distance(enemy), stealth = enemy.stealth();
			if (previous < 0 || !Dungeon.level.adjacent(previous, pos)) return 1f / (d + stealth);
			int width = Dungeon.level.width();
			double heading = Math.atan2(pos / width - previous / width, pos % width - previous % width);
			double bearing = Math.atan2(enemy.pos / width - pos / width, enemy.pos % width - pos % width);
			double angle = Math.toDegrees(Math.acos(Math.cos(heading - bearing)));
			if (angle <= 37.5 && d <= 6) return 1f / (d / 2 + stealth);
			if (angle <= 75) return 1f / (d + stealth);
			float chance = 1f / (float)Math.pow(d + stealth, 3);
			return chance < 0.1f ? 0 : chance;
		}
	}

	protected class Sleeping implements AiState {

		public static final String TAG	= "SLEEPING";

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {

			//debuffs cause mobs to wake as well
			for (Buff b : buffs()){
				if (b.type == Buff.buffType.NEGATIVE){
					awaken(enemyInFOV);
					if (state == SLEEPING){
						spend(TICK); //wait if we can't wake up for some reason
					}
					return true;
				}
			}

			if (enemyInFOV) {

				float enemyStealth = enemy.stealth();

				if (enemy instanceof Hero && ((Hero) enemy).hasTalent(Talent.SILENT_STEPS)){
					if (Dungeon.level.distance(pos, enemy.pos) >= 4 - ((Hero) enemy).pointsInTalent(Talent.SILENT_STEPS)) {
						enemyStealth = Float.POSITIVE_INFINITY;
					}
				}

				float range = distance(enemy) + enemyStealth;
				if (patrol == null ? Random.Float(range) < 1 : range * range <= 10 && Random.Float(range * range) < 1) {
					awaken(enemyInFOV);
					if (state == SLEEPING){
						spend(TICK); //wait if we can't wake up for some reason
					}
					return true;
				}

			}

			enemySeen = false;
			spend( TICK );

			return true;
		}

		protected void awaken( boolean enemyInFOV ){
			if (enemyInFOV) {
				enemySeen = true;
				notice();
				state = HUNTING;
				target = enemy.pos;
			} else {
				notice();
				state = WANDERING;
				target = Dungeon.level.randomDestination( Mob.this );
			}

			if (enemyInFOV) alertSwarm();

			spend(TIME_TO_WAKE_UP);
		}
	}

	private void alertSwarm() {
		if (alignment != Alignment.ENEMY || !Dungeon.isChallenged(Challenges.SWARM_INTELLIGENCE)) return;
		for (Mob mob : Dungeon.level.mobs) {
			if (mob.alignment == Alignment.ENEMY && mob.paralysed <= 0 && mob.state != mob.HUNTING
					&& !(mob instanceof Drake) && Dungeon.level.distance(pos, mob.pos) <= 8) {
				mob.beckon(target);
			}
		}
	}

	protected class Wandering implements AiState {

		public static final String TAG	= "WANDERING";

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			if (enemyInFOV && (justAlerted || Random.Float( distance( enemy ) / 2f + enemy.stealth() ) < 1)) {

				return noticeEnemy();

			} else {

				AIModifier ai = aiModifier();
				if (ai != null && ai.onWander(Mob.this)) {
					return true;
				}

				return continueWandering();

			}
		}

		protected boolean noticeEnemy(){
			enemySeen = true;

			notice();
			alerted = true;
			state = HUNTING;
			target = enemy.pos;

			alertSwarm();

			return true;
		}

		protected boolean continueWandering(){
			enemySeen = false;

			int oldPos = pos;
			if (target != -1 && getCloser( target )) {
				return finishStep(oldPos);
			} else {
				//走子类可以覆写的 randomDestination()：任务怪朝英雄靠拢、豺狼守卫守在原地都靠它
				target = randomDestination();
				spend( TICK );
			}

			return true;
		}

		protected int randomDestination(){
			return Dungeon.level.randomDestination( Mob.this );
		}

	}

	protected class Hunting implements AiState {

		public static final String TAG	= "HUNTING";

		//prevents rare infinite loop cases
		private boolean recursing = false;

		// 普攻动画结束时默认攻击 enemy。清障只打面前这颗球，不改变追击对象。
		protected boolean attackBall(BreakBallEntity ball) {
			if (windUpWeapon()) return true;
			CharSprite attacker = sprite;
			if (attacker != null && (attacker.visible || ball.sprite != null && ball.sprite.visible)) {
				attacker.attack(ball.pos, () -> {
					attacker.idle();
					hitBall(ball);
					next();
				});
				return false;
			}
			hitBall(ball);
			return true;
		}

		private void hitBall(BreakBallEntity ball) {
			if (!isActive() || Dungeon.level == null || !Dungeon.level.mobs.contains(Mob.this)) return;
			// 有些怪物从 enemy 读取距离和状态来计算伤害或耗时。清障期间这两项都按球结算。
			Char pursued = enemy;
			enemy = ball;
			try {
				if (ball.isActive() && Dungeon.level.mobs.contains(ball) && Dungeon.level.adjacent(pos, ball.pos)) {
					attack(ball);
				}
				Invisibility.dispel(Mob.this);
				spend(attackDelay());
			} finally {
				if (enemy == ball) enemy = pursued;
			}
		}

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			enemySeen = enemyInFOV;
			if (enemyInFOV && !isCharmedBy( enemy ) && canAttack( enemy )) {

				target = enemy.pos;
				return doAttack( enemy );

			} else {

				int lure = Dungeon.level.mayHaveLures && isLureBoss() && canTakeBait() ? nearestLure() : -1;
				if (lure != -1) {
					target = lure;
				} else if (enemyInFOV) {
					target = enemy.pos;
				} else if (enemy == null) {
					sprite.showLost();
					state = WANDERING;
					target = ((Mob.Wandering)WANDERING).randomDestination();
					spend( TICK );
					return true;
				}

				int oldPos = pos;
				if (target != -1 && getCloser( target )) {
					return finishStep(oldPos);
				} else {

					//if moving towards an enemy isn't possible, try to switch targets to another enemy that is closer
					//unless we have already done that and still can't move toward them, then move on.
					if (!recursing) {
						Char oldEnemy = enemy;
						enemy = null;
						enemy = chooseEnemy();
						if (enemy != null && enemy != oldEnemy) {
							recursing = true;
							boolean result = act(enemyInFOV, justAlerted);
							recursing = false;
							return result;
						}
					}

					if (lure == -1) {
						BreakBallEntity ball = BreakBallEntity.blocking(Mob.this, path);
						if (ball != null) return attackBall(ball);
					}

					spend( TICK );
					if (!enemyInFOV) {
						sprite.showLost();
						state = WANDERING;
						target = ((Mob.Wandering)WANDERING).randomDestination();
					}
					return true;
				}
			}
		}
	}

	protected class Fleeing implements AiState {
		protected void escaped(){
			//does nothing by default, some enemies have special logic for this
		}
		public static final String TAG	= "FLEEING";

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			enemySeen = enemyInFOV;
			//triggers escape logic when 0-dist rolls a 6 or greater.
			if (enemy == null || !enemyInFOV && 1 + Random.Int(Dungeon.level.distance(pos, target)) >= 6){
				//小偷带着赃物消失、水晶宝箱怪逃走都写在子类的 escaped() 里
				escaped();
				if (state != FLEEING){
					spend( TICK );
					return true;
				}

				//if enemy isn't in FOV, keep running from their previous position.
			} else if (enemyInFOV) {
				target = enemy.pos;
			}

			int oldPos = pos;
			if (target != -1 && getFurther( target )) {

				float speedAdj=1f;
				if (buff(CrabArmor.likeCrab.class)!= null){
					if (vertical) speedAdj=5f/6f;
					else speedAdj=1.75f;
				}
				spend( 1 / (speed() * speedAdj));
				return moveSprite( oldPos, pos );

			} else {

				spend( TICK );
				nowhereToRun();

				return true;
			}
		}

		//enemies will turn and fight if they have nowhere to run and aren't affect by terror
		protected void nowhereToRun() {
			if (buff( Terror.class ) == null
					&& buffs( AllyBuff.class ).isEmpty()
					&& buff( Dread.class ) == null) {
				if (enemySeen) {
					sprite.showStatus(CharSprite.WARNING, Messages.get(Mob.class, "rage"));
					state = HUNTING;
				} else {
					state = WANDERING;
				}
			}
		}
	}

	protected class Passive implements AiState {

		public static final String TAG	= "PASSIVE";

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			enemySeen = enemyInFOV;
			spend( TICK );
			return true;
		}
	}


	private static ArrayList<Mob> heldAllies = new ArrayList<>();

	public static void holdAllies(Level level, LevelTransition next) {
		holdAllies(level);
		LoyalServants.hold(level, next, heldAllies);
	}

	public static void holdAllies( Level level ){
		holdAllies(level, Dungeon.hero.pos);
	}

	public static void holdAllies( Level level, int holdFromPos ){
		heldAllies.clear();
		for (Mob mob : level.mobs.toArray( new Mob[0] )) {
			//preserve directable allies no matter where they are
			if (mob instanceof DirectableAlly) {
				((DirectableAlly) mob).clearDefensingPos();
				level.mobs.remove( mob );
				heldAllies.add(mob);

				//preserve intelligent allies if they are near the hero
			} else if (mob.alignment == Alignment.ALLY
					&& mob.intelligentAlly
					&& Dungeon.level.distance(holdFromPos, mob.pos) <= 5){
				level.mobs.remove( mob );
				heldAllies.add(mob);
			}
		}
	}

	public static void restoreAllies( Level level, int pos ){
		restoreAllies(level, pos, -1);
	}

	public static void restoreAllies( Level level, int pos, int gravitatePos ){
		if (!heldAllies.isEmpty()){

			ArrayList<Integer> candidatePositions = new ArrayList<>();
			for (int i : PathFinder.NEIGHBOURS8) {
				if (level.insideMap(i+pos) && level.passable[i+pos] && !level.solid[i+pos]
						&& !level.avoid[i+pos] && level.findMob(i+pos) == null){
					candidatePositions.add(i+pos);
				}
			}

			//gravitate pos sets a preferred location for allies to be closer to
			if (gravitatePos == -1) {
				Collections.shuffle(candidatePositions);
			} else {
				Collections.sort(candidatePositions, new Comparator<Integer>() {
					@Override
					public int compare(Integer t1, Integer t2) {
						return Dungeon.level.distance(gravitatePos, t1) -
								Dungeon.level.distance(gravitatePos, t2);
					}
				});
			}

			for (Mob ally : heldAllies) {
				boolean large = Char.hasProp(ally, Char.Property.LARGE);
				int slot = 0;
				while (slot < candidatePositions.size() && large && !level.openSpace[candidatePositions.get(slot)]) {
					slot++;
				}
				ally.pos = slot < candidatePositions.size()
						? candidatePositions.remove(slot) : LoyalServants.findSpace(level, pos, ally);
				level.mobs.add(ally);
				ally.state = ally.WANDERING;
				if (ally.sprite != null) ally.sprite.place(ally.pos);

				if (ally.fieldOfView == null || ally.fieldOfView.length != level.length()){
					ally.fieldOfView = new boolean[level.length()];
				}
				Dungeon.level.updateFieldOfView( ally, ally.fieldOfView );

			}
		}
		heldAllies.clear();
	}

		//精英证章充能方法
		private void EliteBadgeGetEnergy(){
			EliteBadge.badgeRecharge bad = Dungeon.hero.buff(EliteBadge.badgeRecharge.class);
			if (bad != null && this.alignment==Alignment.ENEMY) {
				int ge=10;
				float gc=0.5f+bad.itemLevel()*0.1f;
				boolean iselite=false;
				for (Buff b:buffs()){
					if (b instanceof ChampionEnemy){
						iselite=true;
					}
				}
				if (iselite) {
					ge=(5+(Dungeon.scalingDepth()-1)/5)*10;
					gc=4f+bad.itemLevel()*0.4f;
				}
				if ( this instanceof RipperDemon || this instanceof Ghoul){
					ge/=2;
					gc/=2f;
				}
				if (!(this instanceof Wraith)) {
					bad.gainExp(ge);
					bad.gainCharge(gc*0.85f);
				}
			}
		}

		@Override
		public int attackProc( final Char enemy, int damage ) {
			damage = super.attackProc(enemy,damage);
			if (mobEquipment.weapon instanceof Weapon) {
				boolean wasAlive = enemy.isAlive();
				com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle bundle =
						com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle.active();
				Weapon w = (Weapon) mobEquipment.weapon;
				damage = bundle != null ? w.proc(bundle, damage) : w.proc(this, enemy, damage);
				// 附魔先杀死主目标时，Char.attack 会提前返回。若骨爆等已由其他攻击者致死，保留原死因。
				if (wasAlive && enemy == Dungeon.hero && !enemy.isAlive()
						&& (enemy.lastAttacker == null || enemy.lastAttacker == this)) {
					Dungeon.fail(getClass());
					GLog.n(heroKilledMessage());
				}
			}

			return damage;
		}


		public float mul4DesperatePower(Char enemy){
		float lvDesPow = (float) hero.pointsInTalent(Talent.DESPERATE_POWER);
		float stolenHpRate = ((float) this.HT-(float) this.HP)/(float) this.HT*2f;
		float howMobDesperateThanBeforeMul = 1/(1-lvDesPow*0.125f) - 1;

		stolenHpRate = stolenHpRate>1?1:stolenHpRate;
		howMobDesperateThanBeforeMul *= stolenHpRate;
		howMobDesperateThanBeforeMul = howMobDesperateThanBeforeMul>1?1:howMobDesperateThanBeforeMul;

		return 1+howMobDesperateThanBeforeMul;
	}

	public static void clearHeldAllies(){
		heldAllies.clear();
	}
}
