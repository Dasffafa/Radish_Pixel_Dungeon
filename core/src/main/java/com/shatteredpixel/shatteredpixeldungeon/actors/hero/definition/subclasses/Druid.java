package com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidBear;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidBoar;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidOakSage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidPlant;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidSunflower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidVines;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidWolf;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.custom.utils.RangeMap;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.BArray;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 德鲁伊：女猎手的第三转职。
 *
 * 通过踩踏绿草或击败敌人收集自然能量，消耗能量召唤动物伙伴、植物与释放自然法术。
 */
public class Druid extends HeroSubClass {

	public Druid() {
		super("DRUID", HeroIcon.DRUID);
	}

	@Override
	public Talent[] subclassT3() {
		return new Talent[]{ Talent.ANIMAL_COMPANION, Talent.NATURE_BOND, Talent.ELEMENTAL_MASTERY };
	}

	@Override
	public Talent[] subclassT4() {
		return new Talent[]{ Talent.REGROUP, Talent.GUARDING_ROOTS };
	}

	// ===== 自然能量 =====

	public static float energy( Hero hero ) {
		DruidEnergy e = hero.buff( DruidEnergy.class );
		return e == null ? 0f : e.energy;
	}

	public static float maxEnergy( Hero hero ) {
		// 最深层保存的是主线实际层号，按本局布局折回进度。测试场和早期存档可能尚未记录。
		int depth = Statistics.deepestFloor > 0
				? Dungeon.layout.rules(Statistics.deepestFloor) : Dungeon.floorScalingDepth();
		return (hero == null ? 1 : hero.lvl) + depth + 10;
	}

	public static void gainEnergy( Hero hero, float amount ) {
		try {
            if (hero == null || !hero.hasSubClass(HeroSubClasses.DRUID)) {
                return;
            }
			Buff.affect( hero, DruidEnergy.class ).gain( amount );
		} catch (Throwable t) {
		}
	}

	public static boolean spendEnergy( Hero hero, float amount ) {
		try {
            if (hero == null || !hero.hasSubClass(HeroSubClasses.DRUID)) {
                return false;
            }
			DruidEnergy e = hero.buff( DruidEnergy.class );
			return e != null && e.useEnergy( amount );
		} catch (Throwable t) {
			return false;
		}
	}

	@Override
	public void onMove( Hero hero ) {
		// 自然能量的踩草回复改由 HeroTrampleGrassEvent 处理（onMove 在位移前触发，读不到落点）
	}

	@com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent(
			event = com.shatteredpixel.shatteredpixeldungeon.events.HeroTrampleGrassEvent.class, priority = 0)
	public static void onTrampleGrass( com.shatteredpixel.shatteredpixeldungeon.events.HeroTrampleGrassEvent event ) {
		Hero hero = event.getHero();
        if (hero == null
                || !hero.hasSubClass(HeroSubClasses.DRUID)) {
            return;
        }
		gainEnergy( hero, 0.5f );
	}

	/** 击杀敌人时由 Hero.earnExp 调用。 */
	public static void onKill( Hero hero ) {
		if (!hero.hasSubClass(HeroSubClasses.DRUID)) return;
		int depth = hero.buff(AscensionChallenge.class) != null ? 25 : Dungeon.floorScalingDepth();
		gainEnergy( hero, 1f + 0.1f * depth );
	}

	// ===== 召唤动物 =====

	private static boolean isAnimal( Char ch ) {
		return ch instanceof DruidBoar || ch instanceof DruidWolf || ch instanceof DruidBear;
	}

	private static final int[] REGROUP_COOLDOWNS = {36, 24, 16, 10};

	public static boolean regroup( Hero hero ) {
		int rank = hero.pointsInTalent( Talent.REGROUP );
		if (rank == 0 || !hero.hasSubClass( HeroSubClasses.DRUID ) || !hero.isAlive()
				|| hero.buff( Talent.RegroupCooldown.class ) != null) return false;

		ArrayList<Mob> animals = new ArrayList<>();
		for (Mob mob : Dungeon.level.mobs) {
			if (isAnimal( mob ) && mob.isAlive() && mob.alignment == Char.Alignment.ALLY
					&& !Dungeon.level.adjacent( hero.pos, mob.pos ) && !ScrollOfTeleportation.blocksExternalTeleport( mob )) {
				animals.add( mob );
			}
		}
		if (animals.isEmpty()) return false;
		// 空地有限时优先召回离得最远的伙伴。
		animals.sort( (a, b) -> {
			int distance = Integer.compare( hero.distance( b ), hero.distance( a ) );
			return distance != 0 ? distance : Integer.compare( a.pos, b.pos );
		} );
		boolean moved = false;
		ArrayList<Mob> none = new ArrayList<>();
		for (int offset : PathFinder.NEIGHBOURS8) {
			if (animals.isEmpty()) break;
			int cell = hero.pos + offset;
			if (!Dungeon.level.insideMap( cell ) || !Dungeon.level.passable[cell] || Dungeon.level.solid[cell]
					|| Dungeon.level.avoid[cell] || Dungeon.level.pit[cell] || Dungeon.level.traps.get( cell ) != null
					|| Dungeon.level.plants.get( cell ) != null || Dungeon.level.map[cell] == Terrain.DOOR
					|| !isVacant( cell, none )) continue;
			for (int i = 0; i < animals.size(); i++) {
				Mob mob = animals.get( i );
				if (Char.hasProp( mob, Char.Property.LARGE ) && !Dungeon.level.openSpace[cell]) continue;
				ScrollOfTeleportation.appear( mob, cell );
				animals.remove( i );
				moved = true;
				break;
			}
		}
		if (!moved) return false;
		Buff.affect( hero, Talent.RegroupCooldown.class, REGROUP_COOLDOWNS[rank - 1] );
		return true;
	}

	private static void guardCompanion( Hero hero ) {
		int rank = hero.pointsInTalent( Talent.GUARDING_ROOTS );
		if (rank == 0 || !hero.isAlive()) return;
		Mob target = null;
		for (Mob mob : Dungeon.level.mobs) {
			// 橡木智者免疫伤害，也不能获得护盾。
			if (!isAnimal( mob ) && !(mob instanceof DruidVines) && !(mob instanceof DruidSunflower)) continue;
			if (mob.alignment != Char.Alignment.ALLY || !mob.isAlive() || mob.HT <= 0 || !Dungeon.level.heroFOV[mob.pos]) continue;
			if (target == null) {
				target = mob;
				continue;
			}
			int ratio = Long.compare( (long) mob.HP * target.HT, (long) target.HP * mob.HT );
			if (ratio < 0 || (ratio == 0 && mob.pos < target.pos)) target = mob;
		}
		if (target == null) return;
		Barrier shield = Buff.affect( target, Barrier.class );
		if (shield != null && shield.shielding() < 2 * rank) shield.setShieldAndShow( 2 * rank );
	}

	private static float animalPower( Hero hero ) {
		return hero.pointsInTalent( Talent.ANIMAL_COMPANION ) >= 1 ? 1.25f : 1f;
	}

	public static boolean summonBoar( Hero hero ) {
		DruidBoar boar = new DruidBoar();
		boar.lvl = hero.lvl;
		boar.power = animalPower( hero );
		boar.HP = boar.HT = Math.round( (30 + hero.lvl * 1.5f) * boar.power );
		return Animal.BOAR.summon( hero, boar );
	}

	public static boolean summonWolves( Hero hero ) {
		DruidWolf[] pack = new DruidWolf[3];
		for (int i = 0; i < pack.length; i++) {
			DruidWolf wolf = new DruidWolf();
			wolf.lvl = hero.lvl;
			wolf.power = animalPower( hero );
			wolf.HP = wolf.HT = Math.round( (22 + hero.lvl / 2f) * wolf.power );
			pack[i] = wolf;
		}
		return Animal.WOLVES.summon( hero, pack );
	}

	public static boolean summonBear( Hero hero ) {
		DruidBear bear = new DruidBear();
		bear.lvl = hero.lvl;
		bear.power = animalPower( hero );
		bear.HP = bear.HT = Math.round( (60 + hero.lvl * 2.2f) * bear.power );
		return Animal.BEAR.summon( hero, bear );
	}

	public enum Animal {
		BOAR( DruidBoar.class, 12 ),
		WOLVES( DruidWolf.class, 16 ),
		BEAR( DruidBear.class, 20 );

		private final Class<? extends Mob> type;
		private final int base;

		Animal( Class<? extends Mob> type, int base ) {
			this.type = type;
			this.base = base;
		}

		public int cost( Hero hero ) {
			return plan( hero, null );
		}

		private boolean summon( Hero hero, Mob... fresh ) {
			ArrayList<Mob> replaced = new ArrayList<>();
			int cost = plan( hero, replaced );
			return Druid.summon( hero, cost, replaced, null, fresh );
		}

		// 法术书与施法按本次召唤后仍会留下的其他种类计价。同种重召不叠加，整群狼只占一类。
		private int plan( Hero hero, ArrayList<Mob> replaced ) {
			int allowed = Math.max( 1, hero.pointsInTalent( Talent.ANIMAL_COMPANION ) );
			java.util.HashSet<Class<?>> others = new java.util.HashSet<>();
			for (Char ch : Actor.chars()) {
				if (!isAnimal( ch )
						|| !ch.isAlive()) continue;
				if (ch.getClass() != type) others.add( ch.getClass() );
				if (replaced != null) replaced.add( (Mob) ch );
			}
			// 现有种类已占满名额时，沿用整队替换的规则。
			if (others.size() >= allowed) return base;
			if (replaced != null) replaced.removeIf( mob -> mob.getClass() != type );
			return base + 2 * others.size();
		}
	}

	// 植物同一时间只留一株，新召唤的会顶替场上已有的任何一种
	private static ArrayList<Mob> plantsToReplace() {
		ArrayList<Mob> replaced = new ArrayList<>();
		for (Char ch : Actor.chars()) {
			if (ch.alignment == Char.Alignment.ALLY && (ch instanceof DruidOakSage || ch instanceof DruidPlant)) {
				replaced.add( (Mob) ch );
			}
		}
		return replaced;
	}

	// 所有召唤共用的结算。顺序不能换：先确认能量够、周围有落点，然后才扣能量、顶替旧召唤物。
	// 反过来做的话，周围没有空位时旧召唤物已经白白消失，狼群还会照扣能量却一只都不出来。
	private static boolean summon( Hero hero, float cost, ArrayList<Mob> replaced, Integer target, Mob... fresh ) {
		if (energy( hero ) < cost) {
			GLog.w( Messages.get( HeroSubClass.class, "druid_no_energy" ) );
			return false;
		}
		List<Integer> spots;
		if (target == null) {
			spots = findSpots( hero, replaced, fresh.length );
		} else {
			if (!Dungeon.level.insideMap(target) || !Dungeon.level.adjacent(hero.pos, target)
					|| !Dungeon.level.heroFOV[target] || !Dungeon.level.passable[target]
					|| Dungeon.level.solid[target] || !isVacant(target, replaced)) {
				GLog.w(Messages.get(HeroSubClass.class, "druid_plant_invalid"));
				return false;
			}
			spots = Collections.singletonList(target);
		}
		if (spots.isEmpty()) {
			GLog.w( Messages.get( HeroSubClass.class, "druid_no_space" ) );
			return false;
		}
		if (!spendEnergy( hero, cost )) {
			return false;
		}
		for (Mob old : replaced) {
			old.die( null );
		}
		// 落点比要召唤的数量少时，能放几个放几个（只有狼群会遇到）
		for (int i = 0; i < fresh.length && i < spots.size(); i++) {
			int c = spots.get( i );
			fresh[i].pos = c;
			GameScene.add( fresh[i] );
			CellEmitter.get( c ).burst( Speck.factory( Speck.STAR ), 10 );
		}
		return true;
	}

	// 在英雄周围两圈内由近到远找落点，最多找 amount 个。
	// vacating 里的旧召唤物马上会被顶替，它们站着的格子也算空位。
	private static ArrayList<Integer> findSpots( Hero hero, ArrayList<Mob> vacating, int amount ) {
		ArrayList<Integer> spots = new ArrayList<>();
		int w = Dungeon.level.width();
		int hx = hero.pos % w, hy = hero.pos / w;
		for (int radius = 1; radius <= 2; radius++) {
			for (int dy = -radius; dy <= radius; dy++) {
				for (int dx = -radius; dx <= radius; dx++) {
					if (Math.max( Math.abs( dx ), Math.abs( dy ) ) != radius) {
						continue;
					}
					int nx = hx + dx, ny = hy + dy;
					if (nx < 0 || ny < 0 || nx >= w || ny >= Dungeon.level.height()) {
						continue;
					}
					int c = ny * w + nx;
					if (spots.size() < amount
							&& Dungeon.level.passable[c] && !Dungeon.level.solid[c]
							&& (radius == 1 || hasSummonPath( hero.pos, c ))
							&& isVacant( c, vacating )) {
						spots.add( c );
					}
				}
			}
		}
		return spots;
	}

	// 第二圈的落点要有一条两步内的通路。角色可以挡住落点，但不会像墙和关着的门那样隔开房间。
	private static boolean hasSummonPath( int from, int to ) {
		for (int offset : PathFinder.NEIGHBOURS8) {
			int via = from + offset;
			if (Dungeon.level.insideMap(via) && Dungeon.level.adjacent(via, to)
					&& Dungeon.level.passable[via] && !Dungeon.level.solid[via]) {
				return true;
			}
		}
		return false;
	}

	// 沿用原先的双重检查：既查回合循环里登记的角色，也查本层的怪物列表
	private static boolean isVacant( int cell, ArrayList<Mob> vacating ) {
		Char ch = Actor.findChar( cell );
		if (ch != null && !vacating.contains( ch )) {
			return false;
		}
		for (Mob m : Dungeon.level.mobs) {
			if (m.pos == cell && !vacating.contains( m )) {
				return false;
			}
		}
		return true;
	}

	// ===== 召唤植物 =====

	public static boolean summonOakSage( Hero hero ) {
		DruidOakSage sage = new DruidOakSage();
		int pts = hero.pointsInTalent( Talent.NATURE_BOND );
		sage.lifespan = 200 + pts * 50;
		return summon( hero, 15f, plantsToReplace(), null, sage );
	}

	public static boolean summonVines( Hero hero, int cell ) {
		DruidVines vines = new DruidVines();
		vines.grassTiles = countGrass( hero.pos, 1 );
		vines.lvl = hero.lvl;
		int pts = hero.pointsInTalent( Talent.NATURE_BOND );
		float hpMul = pts >= 1 ? 1.5f : 1f;
		vines.HP = vines.HT = Math.max( 1, Math.round( (30 + hero.lvl * 2.2f) * hpMul ) );
		return summon( hero, 10f, plantsToReplace(), cell, vines );
	}

	public static boolean summonSunflower( Hero hero, int cell ) {
		DruidSunflower flower = new DruidSunflower();
		flower.grassTiles = countGrass( hero.pos, 2 );
		int pts = hero.pointsInTalent( Talent.NATURE_BOND );
		float hpMul = pts >= 2 ? 1.5f : 1f;
		flower.HP = flower.HT = Math.round( (80 + Dungeon.floorScalingDepth() * 1.5f) * hpMul );
		flower.power = pts >= 2 ? 1.5f : 1f;
		return summon( hero, 30f, plantsToReplace(), cell, flower );
	}

	private static int countGrass( int center, int radius ) {
		int w = Dungeon.level.width();
		int cx = center % w, cy = center / w;
		int count = 0;
		for (int y = cy - radius; y <= cy + radius; y++) {
			for (int x = cx - radius; x <= cx + radius; x++) {
				if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()) {
					continue;
				}
				int c = y * w + x;
				int t = Dungeon.level.map[c];
				if (t == Terrain.GRASS || t == Terrain.HIGH_GRASS || t == Terrain.FURROWED_GRASS) {
					count++;
				}
			}
		}
		return count;
	}

	// ===== 自然法术 =====

	public static float spellCost( Hero hero, float base ) {
		int pts = hero.pointsInTalent( Talent.ELEMENTAL_MASTERY );
		float reduce = pts >= 3 ? 2f : (pts >= 1 ? 1f : 0f);
		return Math.max( 0f, base - reduce );
	}

	public static boolean castEnchantArrow( Hero hero ) {
		if (!spendEnergy( hero, spellCost( hero, 5f ) )) {
			GLog.w( Messages.get( HeroSubClass.class, "druid_no_energy" ) );
			return false;
		}
		Buff.affect( hero, EnchantArrow.class, 20f );
		guardCompanion( hero );
		return true;
	}

	public static boolean castFirestorm( Hero hero, int cell ) {
		if (!spendEnergy( hero, spellCost( hero, 10f ) )) {
			return false;
		}
		int dmg = 12 + hero.lvl;
		// 被击退的敌人可能落到火束后面的格子上，每个敌人只结算一次
		java.util.HashSet<Char> hit = new java.util.HashSet<>();
		for (int pos : firestormCells( hero.pos, cell )) {
			Char ch = Actor.findChar( pos );
			if (ch != null && ch.alignment == Char.Alignment.ENEMY && ch.isAlive() && hit.add( ch )) {
				ch.damage( new DamageInfo( dmg, DamageType.MAGICAL, hero, null, hero ) );
				ignite(ch, hero);
				if (hero.pointsInTalent( Talent.ELEMENTAL_MASTERY ) >= 1 && ch.isAlive()) {
					knockBack( ch, hero.pos );
				}
			}
			// 施法本身就会消耗一轮火焰。重叠时只续到三轮，保留更久的火。
			if (Dungeon.level.insideMap( pos )) {
				int duration = 3 - Blob.volumeAt( pos, FirestormFire.class );
				if (duration > 0) GameScene.add( Blob.seed( pos, duration, FirestormFire.class ) );
			}
			if (Dungeon.level.heroFOV[pos]) {
				CellEmitter.get( pos ).burst( Speck.factory( Speck.INFERNO ), 4 );
			}
		}
		com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter.get( hero.pos ).burst(
				com.shatteredpixel.shatteredpixeldungeon.effects.Speck.factory( com.shatteredpixel.shatteredpixeldungeon.effects.Speck.INFERNO ), 6 );
		com.watabou.noosa.audio.Sample.INSTANCE.play( com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.BURNING );
		guardCompanion( hero );
		return true;
	}

	public static boolean castThundercloud( Hero hero, int cell ) {
		if (!spendEnergy( hero, spellCost( hero, 16f ) )) {
			return false;
		}
		com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter.get( cell ).burst(
				com.shatteredpixel.shatteredpixeldungeon.effects.Speck.factory( com.shatteredpixel.shatteredpixeldungeon.effects.Speck.STORM ), 12 );
		com.watabou.noosa.audio.Sample.INSTANCE.play( com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.ZAP );
		ThunderField f = Buff.affect( hero, ThunderField.class );
		f.cell = cell;
		f.turns = 10;
		f.remainingBolts = 5 + (hero.pointsInTalent( Talent.ELEMENTAL_MASTERY ) >= 2 ? 3 : 0);
		f.depth = Dungeon.depth;
		f.branch = Dungeon.branchId;
		f.fx( true );
		guardCompanion( hero );
		return true;
	}

	@com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent(
			event = com.shatteredpixel.shatteredpixeldungeon.events.AttackHitEvent.class, priority = -500)
	public static void onSpiritBowHit( com.shatteredpixel.shatteredpixeldungeon.events.AttackHitEvent event ) {
		if (!(event.getAttacker() instanceof Hero)
				|| !(event.getAttackerWeapon() instanceof SpiritBow.SpiritArrow
				|| event.getAttackerWeapon() instanceof SpiritBow.ALTSpiritArrow)) return;
		Hero hero = (Hero) event.getAttacker();
		Char defender = event.getDefender();
		ThunderField field = hero.buff( ThunderField.class );
		if (field != null && field.turns > 0 && defender.isAlive() && defender.alignment == Char.Alignment.ENEMY
				&& onCastFloor( field.depth, field.branch ) && field.inRange( defender )) {
			field.strike( hero, defender );
		}

		// 灵箭和雷云结算后再触发植物，避免同一次命中立即打破冰冠花的冻结。
		if (hero == Dungeon.hero && hero.hasSubClass(HeroSubClasses.DRUID)
				&& hero.pointsInTalent(Talent.NATURE_BOND) >= 3 && Random.Float() < 0.16f) {
			SpiritBow.activateHarmfulPlant(defender);
		}
	}

	public static boolean castCataclysm( Hero hero, int cell ) {
		if (!spendEnergy( hero, spellCost( hero, 30f ) )) {
			return false;
		}
		CellEmitter.get( cell ).burst( Speck.factory( Speck.ROCK ), 16 );
		com.watabou.noosa.audio.Sample.INSTANCE.play( com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.ROCKS );
		VolcanoField v = Buff.affect( hero, VolcanoField.class );
		v.clearWarnings();
		v.cell = cell;
		v.turns = 50 + (hero.pointsInTalent( Talent.ELEMENTAL_MASTERY ) >= 3 ? 25 : 0);
		v.turnsUntilImpact = 2;
		v.depth = Dungeon.depth;
		v.branch = Dungeon.branchId;
		guardCompanion( hero );
		return true;
	}

	// 雷场和火山是放在某一层地面上的，但它们的 buff 挂在英雄身上，会跟着英雄换层。
	// 所以施放时记下楼层与分支，英雄不在那一层时让场地消散；
	// 否则它会在新楼层的同一个格子编号上继续打怪，位置和原来毫无关系。
	private static boolean onCastFloor( int depth, String branch ) {
		return depth == Dungeon.depth && java.util.Objects.equals( branch, Dungeon.branchId );
	}

	// 只 Buff.affect 而不 reignite 的燃烧剩余时间是 0，烧一跳就熄灭；这里按原版火系效果的写法补上 reignite。
	// 已被这次伤害打死的目标不再点燃，免得给尸体挂上燃烧特效。
	private static void ignite(Char ch, Hero hero) {
		if (ch.isAlive()) {
			Buff.affect( ch, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning.class ).reigniteFrom(ch, hero);
		}
	}

	private static final int FIRESTORM_SEGMENT = 3;
	private static final int FIRESTORM_SPLITS = 3;
	private static final double FIRESTORM_SPLIT_ANGLE = Math.toRadians( 45 );

	// 每段末尾保留原方向并向两侧分叉。交叠格只结算一次。
	public static java.util.ArrayList<Integer> firestormCells( int from, int target ) {
		java.util.LinkedHashSet<Integer> cells = new java.util.LinkedHashSet<>();
		if (from != target) {
			int w = Dungeon.level.width();
			double angle = Math.atan2( target / w - from / w, target % w - from % w );
			firestormBranch( from % w + 0.5, from / w + 0.5, angle, 0, cells );
		}
		cells.remove( from );
		return new java.util.ArrayList<>( cells );
	}

	private static void firestormBranch( double x, double y, double angle, int splits, java.util.Set<Integer> cells ) {
		int w = Dungeon.level.width(), h = Dungeon.level.height();
		double dx = Math.cos( angle ) * 0.25, dy = Math.sin( angle ) * 0.25;
		int last = (int) y * w + (int) x;
		int steps = 0;
		while (steps < FIRESTORM_SEGMENT) {
			x += dx;
			y += dy;
			if (x < 0 || y < 0 || x >= w || y >= h) {
				return;
			}
			int c = (int) y * w + (int) x;
			if (c == last) {
				continue;
			}
			// 斜着穿过两堵墙的夹角也算被挡住
			if (Dungeon.level.solid[c]
					|| (c % w != last % w && c / w != last / w
						&& Dungeon.level.solid[last / w * w + c % w] && Dungeon.level.solid[c / w * w + last % w])) {
				return;
			}
			cells.add( c );
			last = c;
			steps++;
		}
		if (splits < FIRESTORM_SPLITS) {
			double cx = last % w + 0.5, cy = last / w + 0.5;
			firestormBranch( cx, cy, angle, splits + 1, cells );
			firestormBranch( cx, cy, angle - FIRESTORM_SPLIT_ANGLE, splits + 1, cells );
			firestormBranch( cx, cy, angle + FIRESTORM_SPLIT_ANGLE, splits + 1, cells );
		}
	}

	// 击退统一走 WandOfBlastWave.throwChar：推动动画、落点压格（陷阱、门、草），以及首领减半、
	// 被定身或不可移动的单位不动、大体型不进窄道这些规则都在那里，不要在这里手写改坐标。
	private static void knockBack( Char ch, int from ) {
		// 先画一条从施法者穿过目标的弹道，再截取目标身后的那一段作为击退路线
		Ballistica trajectory = new Ballistica( from, ch.pos, Ballistica.STOP_TARGET );
		trajectory = new Ballistica( trajectory.collisionPos,
				trajectory.path.get( trajectory.path.size() - 1 ), Ballistica.PROJECTILE );
		// 天赋文本写明击退 2 格；文本没有提撞墙伤害，所以不结算碰撞伤害与麻痹
		WandOfBlastWave.throwChar( ch, trajectory, 2, true, false, Dungeon.hero );
	}

	/** 附魔箭：持续期间灵能弓附魔效率提升并转为法术伤害。 */
	// 选格法术入口（供技能面板/侧边栏使用）
	public static void promptTargeted( Hero hero, int which ) {
		float base = which == 0 ? 10f : which == 1 ? 16f : 30f;
		if (energy( hero ) < spellCost( hero, base )) {
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w(
					com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get( HeroSubClass.class, "druid_no_energy" ) );
			return;
		}
		pendingTargeted = which;
		com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.selectCell( targetedListener );
	}

	private static int pendingTargeted = -1;

	private static com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector.Listener targetedListener =
			new com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector.Listener() {
		@Override
		public void onSelect( Integer target ) {
			Hero hero = Dungeon.hero;
			int which = pendingTargeted;
			pendingTargeted = -1;
			if (target == null || hero == null) {
				return;
			}
			// 三个选格法术只能对英雄当前看得见的格子施放。在扣能量之前就拒绝，所以不花能量也不花回合
			if (!Dungeon.level.heroFOV[target]) {
				com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w(
						com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get( HeroSubClass.class, "druid_not_visible" ) );
				return;
			}
			boolean ok = which == 0 ? castFirestorm( hero, target )
					: which == 1 ? castThundercloud( hero, target )
					: castCataclysm( hero, target );
			if (ok) {
				hero.sprite.operate( hero.pos );
				hero.spendAndNext( 1f );
			}
		}

		@Override
		public String prompt() {
			return com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get( HeroSubClass.class, "druid_spell_prompt" );
		}
	};

	public static class ThunderField extends Buff {

		{
			type = buffType.NEUTRAL;
			announced = false;
		}

		public int cell = -1;
		public int turns = 0;
		private int remainingBolts = 5;
		private Image cloud;

		private boolean placed() {
			return Dungeon.level != null && cell >= 0 && cell < Dungeon.level.length()
					&& (depth == -1 || onCastFloor( depth, branch ));
		}

		private boolean visibleCloud() {
			return placed() && Dungeon.level.heroFOV != null && Dungeon.level.heroFOV[cell];
		}

		@Override
		public void fx( boolean on ) {
			if (cloud != null) {
				cloud.killAndErase();
				cloud = null;
			}
			// 首次附加时落点尚未设置。重施和读档时都按当前落点重建。
			if (!on || turns <= 0 || remainingBolts <= 0 || !placed()) return;
			cloud = new Image( Assets.Interfaces.SURFACE, 88, 20, 49, 22 ) {
				private float elapsed;

				@Override
				public void update() {
					super.update();
					visible = visibleCloud();
					if (!visible) return;
					elapsed += Game.elapsed;
					float glow = 0.1f * (float) Math.sin( 4f * elapsed );
					hardlight( 0.44f + glow, 0.6f + glow, 0.87f + glow );
				}
			};
			cloud.scale.set( 0.6f );
			cloud.point( DungeonTilemap.tileCenterToWorld( cell ).offset( -cloud.width()/2, -14 - cloud.height()/2 ) );
			cloud.alpha( 0.92f );
			cloud.visible = visibleCloud();
			GameScene.effect( cloud );
		}
		// 施放时所在的楼层与分支，-1 表示还没有记录（旧存档）
		public int depth = -1;
		public String branch = null;

		@Override
		public boolean act() {
			if (turns <= 0 || remainingBolts <= 0 || !placed()) {
				detach();
				return true;
			}
			// 旧存档里没有记录楼层，按读档后第一次生效时所在的楼层算
			if (depth == -1) {
				depth = Dungeon.depth;
				branch = Dungeon.branchId;
			}
			turns--;
			Hero hero = Dungeon.hero;
			for (Mob mob : Dungeon.level.mobs.toArray( new Mob[0] )) {
				if (remainingBolts <= 0) {
					break;
				}
				if (mob.alignment == Char.Alignment.ENEMY && mob.isAlive() && inRange( mob )) {
					strike( hero, mob );
				}
			}
			if (remainingBolts <= 0) return true;
			if (turns == 0) {
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		private boolean inRange( Char ch ) {
			return Dungeon.level.trueDistance( cell, ch.pos ) <= 2f;
		}

		private void strike( Hero hero, Char first ) {
			if (remainingBolts <= 0) return;
			remainingBolts--;
			ArrayList<Char> reached = new ArrayList<>();
			ArrayList<Lightning.Arc> arcs = new ArrayList<>();
			if (visibleCloud() && first.sprite != null && first.sprite.visible) {
				arcs.add( new Lightning.Arc( DungeonTilemap.tileCenterToWorld( cell ).offset( 0, -12 ), first.sprite.center() ) );
			}
			java.util.HashSet<Char> seen = new java.util.HashSet<>();
			reached.add( first );
			seen.add( first );
			boolean[] passable = BArray.not( Dungeon.level.solid, null );
			for (int i = 0; i < reached.size(); i++) {
				Char from = reached.get( i );
				PathFinder.buildDistanceMap( from.pos, passable, Dungeon.level.water[from.pos] ? 2 : 1 );
				for (Char ch : Actor.chars()) {
					if (ch.isAlive() && ch.alignment == Char.Alignment.ENEMY
							&& PathFinder.distance[ch.pos] < Integer.MAX_VALUE && seen.add( ch )) {
						reached.add( ch );
						if (from.sprite != null && from.sprite.visible && ch.sprite != null && ch.sprite.visible) {
							arcs.add( new Lightning.Arc( from.sprite.center(), ch.sprite.center() ) );
						}
					}
				}
			}
			if (!arcs.isEmpty() && hero != null && hero.sprite != null && hero.sprite.parent != null) {
				hero.sprite.parent.addToFront( new Lightning( arcs, null ) );
			}
			int damage = 16 + (hero == null ? 1 : hero.lvl);
			for (Char ch : reached) {
				ch.damage( new DamageInfo( damage, DamageType.MAGICAL, hero, null, this ) );
			}
			if (remainingBolts == 0) detach();
		}

		@Override
		public String icon() {
			return BuffIndicator.NONE;
		}

		private static final String CELL = "cell";
		private static final String TURNS = "turns";
		private static final String DEPTH = "depth";
		private static final String BRANCH = "branch";
		private static final String BOLTS = "remaining_bolts";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( CELL, cell );
			bundle.put( TURNS, turns );
			bundle.put( BOLTS, remainingBolts );
			if (depth != -1) {
				bundle.put( DEPTH, depth );
				bundle.put( BRANCH, branch );
			}
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			cell = bundle.getInt( CELL );
			turns = bundle.getInt( TURNS );
			remainingBolts = bundle.contains( BOLTS ) ? bundle.getInt( BOLTS ) : 5;
			// 旧存档没有这两个键：保持未记录的状态，等第一次生效时再绑定楼层
			if (bundle.contains( DEPTH )) {
				depth = bundle.getInt( DEPTH );
				branch = bundle.getString( BRANCH );
			}
		}
	}

	public static class FirestormFire extends Fire {
		@Override
		protected void burnCell( int cell ) {
			Char ch = Actor.findChar( cell );
			burn( cell, ch != null && ch.alignment != Char.Alignment.ALLY && ch != Dungeon.hero );
		}

		@Override
		public String tileDesc() {
			return Messages.get( Fire.class, "desc" );
		}
	}

	/** 火山口的落点提前一回合确定，并随存档保留。 */
	public static class VolcanoField extends Buff {

		{
			type = buffType.NEUTRAL;
			announced = false;
		}

		public int cell = -1;
		public int turns = 0;
		// 施放时所在的楼层与分支，-1 表示还没有记录（旧存档）
		public int depth = -1;
		public String branch = null;
		private int turnsUntilImpact = 2;
		private int[] warnedCells = new int[0];
		private final ArrayList<Image> warnings = new ArrayList<>();

		@Override
		public boolean act() {
			if (cell < 0 || turns <= 0 || Dungeon.level == null) {
				clearWarnings();
				detach();
				return true;
			}
			// 旧存档里没有记录楼层，按读档后第一次生效时所在的楼层算
			if (depth == -1) {
				depth = Dungeon.depth;
				branch = Dungeon.branchId;
			}
			if (!onCastFloor( depth, branch )) {
				clearWarnings();
				detach();
				return true;
			}
			turns--;
			if (--turnsUntilImpact == 0) {
				Hero hero = (Hero) target;
				for (int impact : warnedCells) {
					if (!hero.isAlive()) {
						break;
					}
					landRock( hero, impact );
				}
				clearWarnings();
				turnsUntilImpact = 2;
			} else if (turns > 0) {
				warnedCells = chooseImpactCells();
				showWarnings();
			}
			spend( TICK );
			return true;
		}

		private int[] chooseImpactCells() {
			ArrayList<Integer> ground = new ArrayList<>();
			ArrayList<Integer> enemies = new ArrayList<>();
			for (int candidate : RangeMap.circleArea( cell, 3f )) {
				if (!Dungeon.level.insideMap( candidate ) || Dungeon.level.solid[candidate]) {
					continue;
				}
				ground.add( candidate );
				Char ch = Actor.findChar( candidate );
				if (ch != null && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY) {
					enemies.add( candidate );
				}
			}
			if (ground.isEmpty()) {
				return new int[0];
			}
			int aimed = Random.element( enemies.isEmpty() ? ground : enemies );
			return new int[]{ aimed, Random.element( ground ) };
		}

		private void landRock( Hero hero, int impact ) {
			CellEmitter.get( impact ).burst( Speck.factory( Speck.ROCK ), 12 );
			int damage = 30 + hero.lvl;
			for (int tile : RangeMap.centeredRect( impact, 1, 1 )) {
				Char ch = Actor.findChar( tile );
				if (ch != null && ch.isAlive()) {
					int amount = tile == impact ? damage : Math.round( damage * 0.5f );
					ch.damage( new DamageInfo( amount, DamageType.MAGICAL, hero, null, this ) );
				}
				if (Dungeon.level.insideMap( tile ) && !Dungeon.level.solid[tile] && Random.Float() < 0.75f) {
					int duration = 2 - Blob.volumeAt( tile, Fire.class );
					if (duration > 0) {
						GameScene.add( Blob.seed( tile, duration, Fire.class ) );
					}
				}
			}
		}

		private void showWarnings() {
			if (Dungeon.level == null || !onCastFloor( depth, branch )) {
				return;
			}
			for (int impact : warnedCells) {
				Image warning = Icons.TARGET.get();
				warning.hardlight( 0xFF6600 );
				warning.point( DungeonTilemap.tileToWorld( impact ) );
				GameScene.effect( warning );
				warnings.add( warning );
			}
		}

		private void clearWarnings() {
			removeWarningSprites();
			warnedCells = new int[0];
		}

		private void removeWarningSprites() {
			for (Image warning : warnings) {
				warning.killAndErase();
			}
			warnings.clear();
		}

		@Override
		public void fx( boolean on ) {
			removeWarningSprites();
			if (on) {
				showWarnings();
			}
		}

		@Override
		public String icon() {
			return BuffIndicator.NONE;
		}

		private static final String CELL = "cell";
		private static final String TURNS = "turns";
		private static final String DEPTH = "depth";
		private static final String BRANCH = "branch";
		private static final String IMPACT_IN = "impact_in";
		private static final String WARNED_CELLS = "warned_cells";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( CELL, cell );
			bundle.put( TURNS, turns );
			bundle.put( IMPACT_IN, turnsUntilImpact );
			bundle.put( WARNED_CELLS, warnedCells );
			if (depth != -1) {
				bundle.put( DEPTH, depth );
				bundle.put( BRANCH, branch );
			}
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			cell = bundle.getInt( CELL );
			turns = bundle.getInt( TURNS );
			if (bundle.contains( IMPACT_IN )) {
				turnsUntilImpact = bundle.getInt( IMPACT_IN );
				warnedCells = bundle.getIntArray( WARNED_CELLS );
			}
			// 旧存档没有这两个键：保持未记录的状态，等第一次生效时再绑定楼层
			if (bundle.contains( DEPTH )) {
				depth = bundle.getInt( DEPTH );
				branch = bundle.getString( BRANCH );
			}
		}
	}

	public static class EnchantArrow extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {
		@Override
		public void modifyOutgoingAttackDamage( Char attacker, Char defender, DamageInfo info ) {
			if (attacker.attackingWeapon() instanceof SpiritBow.SpiritArrow
					|| attacker.attackingWeapon() instanceof SpiritBow.ALTSpiritArrow) {
				info.setType( DamageType.MAGICAL );
			}
		}


		{
			type = buffType.POSITIVE;
		}

		@Override
		public String icon() {
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.UPGRADE;
		}
	}

	public static class DruidEnergy extends Buff implements ActionIndicator.Action {

		{
			type = buffType.POSITIVE;
			announced = false;
			// 复活时会清掉所有不带这个标记的 buff；自然能量是转职资源，
			// 和 MonkEnergy、MagicPoint 这些职业资源一样要留下，否则复活后能量归零、法术书按钮也跟着消失
			revivePersists = true;
		}

		public float energy = 0f;

		public float max() {
			return maxEnergy(Dungeon.hero);
		}

		public void gain( float amount ) {
			float limit = max();
			if (energy < limit) energy = Math.min(limit, energy + amount);
			claimAction();
		}

		// 动作按钮只有一个槽位，而法术书只能从这个按钮打开，所以槽位一空出来就要补占。
		// 只在槽位空着或本来就是自己时动手，不去抢别的按钮（例如次元撕裂者的三回合窗口）。
		private void claimAction() {
			ActionIndicator.Action held = ActionIndicator.action;
			// 槽里如果是另一个 DruidEnergy，只可能是读档前那个英雄身上的旧对象：有的读档路径不清动作槽
			// （例如在护符画面选「留下」回到游戏）。不换成自己的话，按钮上的能量数字会一直停在读档前的值。
			if (held == null || (held != this && held instanceof DruidEnergy)) {
				ActionIndicator.setAction( this );
			} else if (held == this) {
				ActionIndicator.refresh();
			}
		}

		// 读档时 Hero.restoreFromBundle 的末尾会把动作槽整个清空，在 restoreFromBundle 里占位留不住。
		// 贴图挂接（进入场景、刚获得这个 buff）时每个 buff 都会收到一次 fx(true)，借这个时机占位。
		@Override
		public void fx( boolean on ) {
			if (on) {
				claimAction();
			}
		}

		// 每回合检查一次：别的按钮用完把槽位清空后，下一回合法术书按钮自己回来
		@Override
		public boolean act() {
			claimAction();
			spend( TICK );
			return true;
		}

		@Override
		public void detach() {
			ActionIndicator.clearAction( this );
			super.detach();
		}

		public boolean useEnergy( float amount ) {
			if (energy < amount) {
				return false;
			}
			energy -= amount;
			ActionIndicator.refresh();
			return true;
		}

		@Override
		public String icon() {
			return BuffIndicator.NONE;
		}

		@Override
		public String actionName() {
			return com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get( HeroSubClass.class, "druid" );
		}

		@Override
		public String actionIcon() {
			return com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon.DRUID_SKILL;
		}

		@Override
		public com.watabou.noosa.Visual secondaryVisual() {
			com.watabou.noosa.BitmapText txt = new com.watabou.noosa.BitmapText(
					com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene.pixelFont );
			txt.text( Integer.toString( (int) energy ) );
			txt.hardlight( com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE );
			txt.measure();
			return txt;
		}

		@Override
		public int indicatorColor() {
			return 0x3FA34D;
		}

		@Override
		public void doAction() {
			com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.show(
					new com.shatteredpixel.shatteredpixeldungeon.windows.WndDruidSkills( this, false ) );
		}

		private static final String ENERGY = "energy";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( ENERGY, energy );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			energy = bundle.getFloat( ENERGY );
			// 旧版本里这个 buff 没有自己的 act，默认实现会把它的行动时间设成「永不行动」并存进存档。
			// 这里清零让它重新进入回合循环，否则旧存档里每回合补占按钮的逻辑不会运行。
			if (time >= Float.MAX_VALUE) {
				clearTime();
			}
		}
	}
}
