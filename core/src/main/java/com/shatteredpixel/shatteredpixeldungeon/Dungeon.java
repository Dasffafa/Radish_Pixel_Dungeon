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

package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.MossRoute;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ReturnFlame;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Awareness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSight;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RevealedArea;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpiritHawk;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.LoyalServants;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidPlant;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deviloon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Wandmaker;
import com.shatteredpixel.shatteredpixeldungeon.challenge.SnakeBiteChallengeManager;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.items.Amulet;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.GrenadierBombs;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.MimicTooth;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfRegrowth;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Morello;
import com.shatteredpixel.shatteredpixeldungeon.journal.BossHint;
import com.shatteredpixel.shatteredpixeldungeon.journal.BossRoute;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.*;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.EnemyAttributeModifier;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.TestArenaLevel;import com.shatteredpixel.shatteredpixeldungeon.levels.alterLevel.BloodPrisonLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.alterLevel.FireHallsLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.alterLevel.OldSewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.alterLevel.WarCityLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.alterLevel.WorkCaveLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branch;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SpecialRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GnollKingBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.VineTrap;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndResurrect;
import com.watabou.noosa.Game;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;
import com.watabou.utils.SparseArray;

import java.io.IOException;
import java.text.DateFormat;
import java.text.SimpleDateFormat;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.TimeZone;

public class Dungeon {

	//enum of items which have limited spawns, records how many have spawned
	//could all be their own separate numbers, but this allows iterating, much nicer for bundling/initializing.
	public static enum LimitedDrops {
		//limited world drops
		STRENGTH_POTIONS,
		UPGRADE_SCROLLS,
		ARCANE_STYLI,
		ENCH_STONE,
		SECONDARY_ARMOR,
		INT_STONE,
		TRINKET_CATA,
		LAB_ROOM, //actually a room, but logic is the same

		//Health potion sources
		//enemies
		SWARM_HP,
		NECRO_HP,
		BAT_HP,
		WARLOCK_HP,
		//Demon spawners are already limited in their spawnrate, no need to limit their health drops
		//alchemy
		COOKING_HP,
		BLANDFRUIT_SEED,

		//Other limited enemy drops
		SLIME_WEP,
		SKELE_WEP,
		THEIF_MISC,

		// Date : 2024/07/17
		// DoggingDog
		// for Grudge in RadishNewEnemy
		GRUDGE_WEP,

		CLUSTERED_SKELETON_WEP,
		BONE_CLAW,
		BONE_SPEAR,


		// Date : 2024/07/26
		// DoggingDog
		// for RoyalGuard in RadishNewEnemy
		ROYALGUARD_WEP,


		GUARD_ARM,
		SHAMAN_WAND,
		DM200_EQUIP,
		GOLEM_EQUIP,

		// 闪晶：每种怪物最多掉落6个
		FLASH_CRYSTAL_GNOLL,
		FLASH_CRYSTAL_KING,
		FLASH_CRYSTAL_DWARF,

		//containers
		VELVET_POUCH,
		SCROLL_HOLDER,
		POTION_BANDOLIER,
		MAGICAL_HOLSTER,

		//lore documents
		LORE_SEWERS,
		LORE_PRISON,
		LORE_CAVES,
		LORE_CITY,
		LORE_HALLS,
		LORE_STORS,

		// 入口补给另算。封门复活会重建巨龙，龙核奖励仍按同一局计数。
		DRAGON_ORB;

		public int count = 0;

		//for items which can only be dropped once, should directly access count otherwise.
		public boolean dropped(){
			return count != 0;
		}
		public void drop(){
			count = 1;
		}

		public static void reset(){
			for (LimitedDrops lim : values()){
				lim.count = 0;
			}
		}

		public static void store( Bundle bundle ){
			for (LimitedDrops lim : values()){
				bundle.put(lim.name(), lim.count);
			}
		}

		public static void restore( Bundle bundle ){
			for (LimitedDrops lim : values()){
				if (bundle.contains(lim.name())){
					lim.count = bundle.getInt(lim.name());
				} else {
					lim.count = 0;
				}
				
			}

			//pre-v2.2.0 saves
			if (Dungeon.version < 750
					&& Dungeon.isChallenged(Challenges.NO_SCROLLS)
					&& UPGRADE_SCROLLS.count > 0){
				//we now count SOU fully, and just don't drop every 2nd one
				UPGRADE_SCROLLS.count += UPGRADE_SCROLLS.count-1;
			}
		}

	}

	public static int challenges;
	private static boolean fullJournal;
	public static int mobsToChampion;

	public static Hero hero;
	public static Level level;

	public static QuickSlot quickslot = new QuickSlot();
	
	public static int depth;
	public static FloorLayout layout = FloorLayout.EXPANDED;
	public static MossRoute mossRoute = MossRoute.SECOND;

	// 分支的局部层号不按主线折算。不要将此返回值写入楼梯、钥匙或存档位置。
	public static int ruleDepth() {
		return Branches.MAIN.equals(branchId) ? layout.rules(depth) : depth;
	}

	// 当前分支的字符串标识（如 "main", "moss", "mining"）
	public static String branchId = Branches.MAIN;

	/** 循环楼梯每一条链当前轮到第几个（0=A,1=B,2=C） */
	public static final java.util.HashMap<String, Integer> gateChains = new java.util.HashMap<>();

	//keeps track of what levels the game should try to load instead of creating fresh
	public static HashSet<String> generatedLevels = new HashSet<>();
	public static boolean levelJustGenerated;

	// 测试工具（升降器）用：让下一次 newLevel() 直接使用指定的关卡类，
	// 用于在同一层里指定要打哪个 Boss 变体（如监狱的典狱长 / 天狗）。用后自动清空。
	public static Class<? extends Level> forcedLevelClass = null;

	public static int gold;
	public static int energy;
	
	public static HashSet<Integer> chapters;

	public static SparseArray<ArrayList<Item>> droppedItems;
	public static SparseArray<ArrayList<Item>> portedItems;


	//first variable is only assigned when game is started, second is updated every time game is saved
	public static int initialVersion;
	public static int version;

	public static boolean daily;
	public static boolean dailyReplay;
	public static String customSeedText = "";
	public static long seed;
	
	public static void init() {
		layout = FloorLayout.EXPANDED;
		ActionIndicator.clearAction();

		// 初始化事件系统（自动扫描并注册订阅类）
		EventManager.init();
		
		// 初始化分支系统
		Branches.init();

		initialVersion = version = Game.versionCode;
		challenges = SPDSettings.challenges();
		fullJournal = false;
		SnakeBiteChallengeManager.initializeMessageTheme();
		mobsToChampion = -1;

		if (daily) {
			//Ensures that daily seeds are not in the range of user-enterable seeds
			seed = SPDSettings.lastDaily() + DungeonSeed.TOTAL_SEEDS;
			DateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
			format.setTimeZone(TimeZone.getTimeZone("UTC"));
			customSeedText = format.format(new Date(SPDSettings.lastDaily()));
		} else if (!SPDSettings.customSeed().isEmpty()){
			customSeedText = SPDSettings.customSeed();
			seed = DungeonSeed.convertFromText(customSeedText);
		} else {
			customSeedText = "";
			seed = DungeonSeed.randomSeed();
		}
		mossRoute = MossRoute.forSeed(seed);

		Actor.clear();
		Actor.resetNextID();

		//offset seed slightly to avoid output patterns
		Random.pushGenerator( seed+1 );

			Scroll.initLabels();
			Potion.initColors();
			Ring.initGems();

			SpecialRoom.initForRun();
			SecretRoom.initForRun();

			Generator.fullReset();

		Random.resetGenerators();
		
		Statistics.reset();
		Notes.reset();

		quickslot.reset();
		QuickSlotButton.reset();
		Toolbar.swappedQuickslots = false;
		
		depth = 1;
		branchId = Branches.MAIN;
		gateChains.clear();
		generatedLevels.clear();
		levelJustGenerated = false;

		gold = 0;
		energy = 0;

		droppedItems = new SparseArray<>();
		portedItems = new SparseArray<>();

		LimitedDrops.reset();
		
		chapters = new HashSet<>();
		
		Ghost.Quest.reset();
		Wandmaker.Quest.reset();
		Blacksmith.Quest.reset();
		Imp.Quest.reset();
		BossRoute.reset();

		hero = new Hero();
		hero.live();
		
		Badges.reset();
		
		GamesInProgress.selectedClass.initHero( hero );
	}

	public static boolean testMode() {
		return hero != null && isChallenged(Challenges.TEST_MODE);
	}

	public static boolean previewJournal() {
		return testMode() && fullJournal;
	}

	public static void toggleJournalPreview() {
		if (testMode()) fullJournal = !fullJournal;
	}

	public static boolean isChallenged( int mask ) {
		return (challenges & mask) != 0;
	}

	/**
	 * 检查楼层是否已生成
	 */
	public static boolean levelHasBeenGenerated(int depth, String branchId){
		return generatedLevels.contains(branchId + "_" + depth);
	}
	
	/**
	 * 生成楼层键
	 */
	public static String levelKey(String branchId, int depth) {
		return branchId + "_" + depth;
	}
	
	public static Level newLevel() {
		
		levelJustGenerated = true;
		Dungeon.level = null;
		Actor.clear();
		
		Level level;
		boolean randomMap;
		// rolls that shape level content but run before Level.create() must not consume
		// the shared ambient stream, otherwise exploring branches would shift later floors.
		Random.pushGenerator( Dungeon.seedCurDepth()+1 );
			randomMap = Random.Float()>=0.5f && !SPDSettings.origin_map();
		Random.popGenerator();
		
		// 使用 Branch 系统创建楼层
		Branch branch = Branches.get(branchId);
		if (branch != null) {
			level = branch.createLevel(depth);
			// 主线的特殊地图变体处理
			if (branchId.equals(Branches.MAIN) && randomMap && level != null) {
				Level variant = createMainBranchVariant(depth);
				if (variant != null) level = variant;
			}
			} else {
				throw new IllegalStateException("Unknown branch: " + branchId);
			}

		// 测试场：测试模式专用空白地图（不参与正常楼层生成记录）
		if (TestArenaLevel.requested) {
			TestArenaLevel.requested = false;
			level = new TestArenaLevel();
		}

			if (level == null) {
				throw new IllegalStateException("Invalid floor: " + branchId + ":" + depth);
		}
		
		Class<? extends Level> guided = BossRoute.forLevel(level);
		if (guided == SewerBossLevel.class && layout == FloorLayout.CLASSIC) {
			level = SewerBossLevel.classic(BossRoute.chosen(5));
		} else if (guided != null) {
			level = Reflection.newInstance(guided);
		} else if (Branches.MAIN.equals(branchId) && layout == FloorLayout.EXPANDED && forcedLevelClass == null) {
			// 只在第一次建图时抽选，由关卡类型记住结果。分支探索、房间重试都不会重抽。
			Random.pushGenerator(seedCurDepth() + 3);
			try {
				if (depth == layout.at(5) && level instanceof SewerBossLevel) {
					int choice = Statistics.bigsnake_zikk ? 1 : Random.Int(3);
					if (choice == 1) level = new SewerBossLevel.Serpent();
					if (choice == 2) level = new SewerBossLevel.Crocodile();
				} else if (depth == layout.at(15) && level instanceof CavesBossLevel
						&& !Statistics.DM300MustBoss && !Statistics.gnollMustBoss
						&& hero.belongings.getItem(Pickaxe.class) != null && Random.Int(3) == 0) {
					level = new DragonBossLevel();
				} else if (depth == layout.at(20) && level instanceof CityBossLevel && Random.Int(2) == 0) {
					level = new CityBossLevel.Mech();
				} else if (depth == layout.at(25) && level instanceof HallsBossLevel && Random.Int(2) == 0) {
					level = new TrollGodLevel();
				}
			} finally {
				Random.popGenerator();
			}
		}

		// 监狱的 Boss 选择：典狱长与天狗随机替换出现
		if (guided == null && branchId.equals(Branches.MAIN) && depth == layout.at(10) && level instanceof PrisonBossLevel) {
			Random.pushGenerator( Dungeon.seedCurDepth()+2 );
			boolean warden = Random.Float() < 0.5f;
			Random.popGenerator();
			if (warden) {
				level = new WardenBossLevel();
			}
		}

		// 洞穴的 Boss 选择
		if (guided == null && branchId.equals(Branches.MAIN) && depth == layout.at(15) && level instanceof CavesBossLevel && forcedLevelClass == null) {
			// deterministic per (branch, depth), independent of prior branch exploration
			Random.pushGenerator( Dungeon.seedCurDepth()+1 );
			level = GenerateCaveBossLevel();
			Random.popGenerator();
			// 失镐改道后，以本次实际生成的首领更新传闻，不能继续提示补镐还能去龙窟。
			BossHint.updateRoute(15);
		}

		// 测试工具（升降器）可强制指定本层的关卡类，用于在同一层里选择要打哪个 Boss 变体。
		// 只影响「这一次生成」，用完立刻清空，不影响正常流程。
		if (forcedLevelClass != null) {
			level = forcedLevelClass == SewerBossLevel.class && layout == FloorLayout.CLASSIC
					? SewerBossLevel.classic(BossRoute.GOO) : Reflection.newInstance(forcedLevelClass);
			forcedLevelClass = null;
		}

		//dead end levels get cleared, don't count as generated
		if (!(level instanceof DeadEndLevel)){
			level.newlyGenerated = generatedLevels.add(levelKey(branchId, depth));

			if (depth > Statistics.deepestFloor && branchId.equals(Branches.MAIN)) {
							Statistics.deepestFloor = depth;

							if (Statistics.qualifiedForNoKilling) {
								Statistics.completedWithNoKilling = true;
							} else {
								Statistics.completedWithNoKilling = false;
							}
						}
			
						// 苔藓分支深度追踪
						if (depth > Statistics.deepestMossFloor && branchId.equals(Branches.MOSS)) {
							Statistics.deepestMossFloor = depth;
						}
					}

		Statistics.qualifiedForBossRemainsBadge = false;
		
		level.create();
		
		if (branchId.equals(Branches.MAIN)) Statistics.qualifiedForNoKilling = !bossLevel();
		Statistics.qualifiedForBossChallengeBadge = false;
		
		return level;
	}
	
	/**
	 * 创建主线分支的地图变体
	 */
	private static Level createMainBranchVariant(int depth) {
		switch (layout.rules(depth)) {
			case 2:
			case 3:
			case 4:
				return new OldSewerLevel();
			case 7:
			case 8:
			case 9:
				return new BloodPrisonLevel();
			case 12:
			case 13:
			case 14:
				return new WorkCaveLevel();
			case 17:
			case 18:
			case 19:
				return new WarCityLevel();
			case 22:
			case 23:
			case 24:
				return new FireHallsLevel();
			default:
				return null;
		}
	}

    public static Level GenerateCaveBossLevel()
	{
		level = new CavesBossLevel();

        float GNOLL_KING_BOSS_SPAWN_CHANCE = 0.42f;
        boolean shouldSpawnGnollKingBoss =
				( (Random.Float() <= GNOLL_KING_BOSS_SPAWN_CHANCE) && !Statistics.DM300MustBoss )
				|| ( Statistics.gnollMustBoss && !Statistics.DM300MustBoss);

		if (shouldSpawnGnollKingBoss) {
			level = new GnollKingBossLevel();
			Statistics.gnollMustBoss = true;
		} else {
			level = new CavesBossLevel();
			if (!Statistics.DM300MustBoss)
			{
				Statistics.DM300MustBoss = true;
			}
		}
		return level;
	}
	
	public static void resetLevel() {
		
		Actor.clear();
		
		level.reset();
		switchLevel( level, level.entrance() );
	}

	public static long seedCurDepth(){
		return seedForDepth(depth, branchId);
	}

	public static long seedForDepth(int depth, String branchId){
		int lookAhead = depth;
		// 使用 branchId 的 hashCode 来生成不同的种子
		lookAhead += (layout == FloorLayout.CLASSIC ? 30 : 32) * Math.abs(branchId.hashCode() % 100);

		Random.pushGenerator( seed );

			for (int i = 0; i < lookAhead; i ++) {
				Random.Long(); //we don't care about these values, just need to go through them
			}
			long result = Random.Long();

		Random.popGenerator();
		return result;
	}
	
	public static boolean shopOnLevel() {
		return Branches.MAIN.equals(branchId) && layout.first(depth)
				&& layout.region(depth) >= 1 && layout.region(depth) <= 3;
	}

	public static boolean smwcLevel() {
		return Branches.MAIN.equals(branchId) && layout.first(depth);
	}

	//「当前所在的这一层是不是首领层」。支线的 depth 从 1 重新计数，不能套用主线的首领间隔：
	//传奇重犯副本整层就是首领战，其余支线层都不是。
	//要问「主线第 N 层是不是首领层」的调用方用下面带参数的重载。
	public static boolean bossLevel() {
		if (!Branches.MAIN.equals( branchId )) {
			return Branches.CONVICT.equals( branchId );
		}
		return bossLevel( depth );
	}
	
	public static boolean bossLevel( int depth ) {
		return layout.boss(depth);
	}

	// 支线楼梯、钥匙和存档仍用局部层号，战斗强度按入口的主线进度计算。
	public static int floorScalingDepth() {
		// 重犯牢房入口固定在原第 8 层（扩层后第 9 层），不依赖刚创建或正在读档的地图。
		if (Branches.CONVICT.equals(branchId)) return 8;
		if (Branches.MINING.equals(branchId) && Blacksmith.Quest.entranceDepth() > 0) {
			return layout.rules(Blacksmith.Quest.entranceDepth());
		}
		if (Branches.VAULT.equals(branchId) && Imp.Quest.entranceDepth > 0) {
			return layout.rules(Imp.Quest.entranceDepth);
		}
		return ruleDepth();
	}

	public static int scalingDepth() {
		if (hero != null && hero.buff(AscensionChallenge.class) != null) return 26;
		return floorScalingDepth();
	}

	// 支线深度从 1 重新计数。按实际环境选陷阱和配乐，不受返程挑战的强度修正影响。
	// 区域从 1 开始，下水道到大厅依次为 1 至 5。
	public static int currentRegion() {
		return regionAt(ruleDepth());
	}

	public static int challengeRegion() {
		return regionAt(scalingDepth());
	}

	private static int regionAt(int d) {
		if (d > 20) return 5;
		if (Branches.CONVICT.equals(branchId)) return 2;
		if (Branches.MINING.equals(branchId)) return 3;
		if (Branches.VAULT.equals(branchId)) return 4;
		return Math.max(1, (d - 1) / 5 + 1);
	}

	public static boolean interfloorTeleportAllowed(){
		if (depth==0 || !branchId.equals(Branches.MAIN)) return false;
		if (Dungeon.level.locked
				|| Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel
				|| Dungeon.level instanceof MiningLevel
				|| (Dungeon.hero != null && Dungeon.hero.belongings.getItem(Amulet.class) != null)){
			return false;
		}
		return true;
	}
	
	public static void switchLevel( final Level level, int pos ) {

		//Position of -2 specifically means trying to place the hero the exit
		if (pos == -2){
			LevelTransition t = level.getTransition(LevelTransition.Type.REGULAR_EXIT);
			if (t != null) pos = t.cell();
		}

		//Place hero at the entrance if they are out of the map (often used for pox = -1)
		// or if they are in solid terrain (except in the mining level, where that happens normally)
		if (pos < 0 || pos >= level.length()
				|| (!(level instanceof MiningLevel) && !level.passable[pos] && !level.avoid[pos])){
			pos = level.getTransition(null).cell();
		}
		
		PathFinder.setMapSize(level.width(), level.height());
		
		Dungeon.level = level;
		// 战斗中保存的旧档不会再次封门。
		if (level.locked) BossHint.onBattleStarted();
		// 旧档可能刚打完典狱长，控制器还在地上。
		if (level instanceof WardenBossLevel && ((WardenBossLevel) level).bossDead()) {
			Statistics.controllerReadyAt = Math.max(0, Statistics.controllerReadyAt);
		}
		com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoors.applyLevelFlags(level);

		hero.pos = pos;

		ReturnFlame flame = hero.buff(ReturnFlame.class);
		if (flame != null) flame.onLevelSwitch();

		if (hero.buff(AscensionChallenge.class) != null){
			hero.buff(AscensionChallenge.class).onLevelSwitch();
		}

		// 旧档、楼梯或信标的到达点可能被扎根的植物占用。先腾出落点，再放置跟随的队友。
		Mob rooted = level.findMob(pos);
		if (rooted instanceof DruidPlant) {
			rooted.pos = LoyalServants.findSpace(level, pos, rooted);
			if (rooted.pos == pos) level.mobs.remove(rooted);
		}

		Mob.restoreAllies( level, pos );

		Actor.init();
		EnemyAttributeModifier.syncLevel();

		level.addRespawner();
		
		for(Mob m : level.mobs){
			if (m.pos == hero.pos && !Char.hasProp(m, Char.Property.IMMOVABLE)){
				//displace mob
				for(int i : PathFinder.NEIGHBOURS8){
					if (Actor.findChar(m.pos+i) == null && level.passable[m.pos + i]){
						m.pos += i;
						break;
					}
				}
			}
		}
		
		lastObserveRadius = 0;
		hero.updateViewDistance();
		
		hero.curAction = hero.lastAction = null;

		// 术士4-4 腐化怨灵：进入新层时生成怨灵
		// switchLevel 在读档、回到去过的楼层、复活时也会走到；只有这一层是刚生成的才算「新的一层」，
		// 否则每读一次档、每回一次旧楼层都会再生成一批怨灵
		if (levelJustGenerated) {
			Talent.onNewFloor(hero);
		} else {
			GrenadierBombs.resumeTemporaryItems(hero);
		}

		observe();
		try {
			saveAll();
		} catch (IOException e) {
			ShatteredPixelDungeon.reportException(e);
			/*This only catches IO errors. Yes, this means things can go wrong, and they can go wrong catastrophically.
			But when they do the user will get a nice 'report this issue' dialogue, and I can fix the bug.*/
		}
	}

	public static void dropToChasm( Item item ) {
		if (item instanceof Deviloon.BlastRune) return;
		int depth = Dungeon.depth + 1;
		ArrayList<Item> dropped = Dungeon.droppedItems.get( depth );
		if (dropped == null) {
			Dungeon.droppedItems.put( depth, dropped = new ArrayList<>() );
		}
		dropped.add( item );
	}

	private static boolean regularMainFloor() {
		return Branches.MAIN.equals(branchId) && depth > 0 && depth < layout.last && !layout.boss(depth);
	}

	public static boolean posNeeded() {
		if (!regularMainFloor()) return false;
		int left = 2 * (layout.region(depth) + 1) - LimitedDrops.STRENGTH_POTIONS.count;
		if (left <= 0) return false;

		// 前两层出一瓶，余下普通层再出一瓶。旧档沿用原来的随机调用顺序。
		int floor = layout.floor(depth);
		if (layout == FloorLayout.CLASSIC) {
			int target = 2 - floor/2;
			if (floor % 2 == 1 && Random.Int(2) == 0) target--;
			return target < left;
		}
		if (floor <= 2) return left == 2 && (floor == 2 || Random.Int(2) == 0);
		return Random.Int(layout.stride - floor) == 0;
	}

	private static boolean limitedDropNeeded(LimitedDrops drop, int quota) {
		if (!regularMainFloor()) return false;
		int left = quota * (layout.region(depth) + 1) - drop.count;
		return left > 0 && Random.Int(layout.stride - layout.floor(depth)) < left;
	}

	public static boolean souNeeded() {
		return limitedDropNeeded(LimitedDrops.UPGRADE_SCROLLS, 3);
	}

	public static boolean asNeeded() {
		return limitedDropNeeded(LimitedDrops.ARCANE_STYLI, 1);
	}

	public static boolean enchStoneNeeded() {
		if (!regularMainFloor() || LimitedDrops.ENCH_STONE.dropped()) return false;
		int region = layout.region(depth);
		if (region < 1 || region > 2) return false;
		int left = (3 - region) * (layout.stride - 1) - layout.floor(depth) + 1;
		return Random.Int(left) == 0;
	}

	public static boolean intStoneNeeded() {
		return regularMainFloor() && depth <= 3 && !LimitedDrops.INT_STONE.dropped() && Random.Int(4-depth) == 0;
	}

	public static boolean trinketCataNeeded() {
		return regularMainFloor() && depth <= 3 && !LimitedDrops.TRINKET_CATA.dropped() && Random.Int(4-depth) == 0;
	}

	public static boolean labRoomNeeded() {
		if (!regularMainFloor() || layout.region(depth) < LimitedDrops.LAB_ROOM.count) return false;
		int floor = layout.floor(depth);
		return floor >= 4 || (floor == 3 && Random.Int(2) == 0);
	}

	private static final String INIT_VER	= "init_ver";
	private static final String VERSION		= "version";
	private static final String SEED		= "seed";
	private static final String CUSTOM_SEED	= "custom_seed";
	private static final String DAILY	    = "daily";
	private static final String DAILY_REPLAY= "daily_replay";
	private static final String CHALLENGES	= "challenges";
	private static final String FULL_JOURNAL = "test_full_journal";
	private static final String MOBS_TO_CHAMPION	= "mobs_to_champion";
	private static final String HERO		= "hero";
	private static final String DEPTH		= "depth";
	private static final String GATE_CHAINS	= "gate_chains";
	private static final String LEGACY_CYCLE_CHAINS	= "cycle_chains";
		private static final String BRANCH_ID		= "branch_id";
		private static final String GENERATED_LEVELS    = "generated_levels";
		private static final String GOLD		= "gold";
		private static final String ENERGY		= "energy";
		private static final String DROPPED     = "dropped%d";
		private static final String PORTED      = "ported%d";
		private static final String LEVEL		= "level";
		private static final String LIMDROPS    = "limited_drops";
		private static final String CHAPTERS	= "chapters";
		private static final String QUESTS		= "quests";
	private static final String BADGES		= "badges";

	public static class IncompatibleSaveException extends IOException {
		public IncompatibleSaveException(String message) {
			super(message);
		}
	}
	
		public static void saveGame( int save ) {
			try {
				Bundle bundle = new Bundle();

				bundle.put( INIT_VER, initialVersion );
				bundle.put( VERSION, version = Game.versionCode );
				bundle.put( SEED, seed );
				bundle.put( CUSTOM_SEED, customSeedText );
				bundle.put( DAILY, daily );
				bundle.put( DAILY_REPLAY, dailyReplay );
				bundle.put( CHALLENGES, challenges );
				if (previewJournal()) bundle.put(FULL_JOURNAL, true);
				bundle.put( MOBS_TO_CHAMPION, mobsToChampion );
				bundle.put( HERO, hero );
				layout.store(bundle);
				mossRoute.store(bundle);
				bundle.put( DEPTH, depth );
				bundle.put( BRANCH_ID, branchId );
				String[] chains = new String[gateChains.size()];
				int ci = 0;
				for (java.util.Map.Entry<String,Integer> e : gateChains.entrySet()) {
					chains[ci++] = e.getKey() + "|" + e.getValue();
				}
				bundle.put( GATE_CHAINS, chains );

				bundle.put( GOLD, gold );
				bundle.put( ENERGY, energy );

				for (int d : droppedItems.keyArray()) {
					bundle.put(Messages.format(DROPPED, d), droppedItems.get(d));
				}

				for (int p : portedItems.keyArray()){
					bundle.put(Messages.format(PORTED, p), portedItems.get(p));
				}


				quickslot.storePlaceholders( bundle );

				Bundle limDrops = new Bundle();
				LimitedDrops.store( limDrops );
				bundle.put ( LIMDROPS, limDrops );
			
				int count = 0;
				int ids[] = new int[chapters.size()];
				for (Integer id : chapters) {
					ids[count++] = id;
				}
				bundle.put( CHAPTERS, ids );
			
				Bundle quests = new Bundle();
				Ghost		.Quest.storeInBundle( quests );
				Wandmaker	.Quest.storeInBundle( quests );
				Blacksmith	.Quest.storeInBundle( quests );
				Imp			.Quest.storeInBundle( quests );
				BossRoute.store(quests);
				bundle.put( QUESTS, quests );
			
				SpecialRoom.storeRoomsInBundle( bundle );
				SecretRoom.storeRoomsInBundle( bundle );
			
				Statistics.storeInBundle( bundle );
				Notes.storeInBundle( bundle );
				Generator.storeInBundle( bundle );

				// Save Snake Bite Manager state
				SnakeBiteChallengeManager.save(bundle);
				Messages.storeInBundle(bundle);

				// 保存已生成的楼层（String 格式）
				String[] levelKeys = generatedLevels.toArray(new String[0]);
				bundle.put( GENERATED_LEVELS, levelKeys);

				Scroll.save( bundle );
				Potion.save( bundle );
				Ring.save( bundle );

				Actor.storeNextID( bundle );
			
			Bundle badges = new Bundle();
			Badges.saveLocal( badges );
			bundle.put( BADGES, badges );
			
			FileUtils.bundleToFile( GamesInProgress.gameFile(save), bundle);
			
		} catch (IOException e) {
			GamesInProgress.setUnknown( save );
			ShatteredPixelDungeon.reportException(e);
		}
	}
	
	public static void saveLevel( int save ) throws IOException {
		Bundle bundle = new Bundle();
		bundle.put( LEVEL, level );
		
		FileUtils.bundleToFile(GamesInProgress.depthFile( save, depth, branchId ), bundle);
	}
	
	public static void saveAll() throws IOException {
		if (hero != null && (hero.isAlive() || WndResurrect.instance != null)) {
			
			Actor.fixTime();
			updateLevelExplored();
			saveGame( GamesInProgress.curSlot );
			saveLevel( GamesInProgress.curSlot );

			GamesInProgress.set( GamesInProgress.curSlot );

		}
	}
	
	public static void loadGame( int save ) throws IOException {
		EventManager.init();
		loadGame( save, true );
	}
	
	public static void loadGame( int save, boolean fullLoad ) throws IOException {
		
		Bundle bundle = FileUtils.bundleFromFile( GamesInProgress.gameFile( save ) );
		try {
			layout = FloorLayout.read(bundle);
			mossRoute = MossRoute.read(bundle);
		} catch (IllegalArgumentException e) {
			throw new IncompatibleSaveException(e.getMessage());
		}

		//pre-1.3.0 saves
		if (bundle.contains(INIT_VER)){
			initialVersion = bundle.getInt( INIT_VER );
		} else {
			initialVersion = bundle.getInt( VERSION );
		}

		version = bundle.getInt( VERSION );

		seed = bundle.contains( SEED ) ? bundle.getLong( SEED ) : DungeonSeed.randomSeed();
		customSeedText = bundle.getString( CUSTOM_SEED );
		daily = bundle.getBoolean( DAILY );
		dailyReplay = bundle.getBoolean( DAILY_REPLAY );

		Actor.clear();
		Actor.restoreNextID( bundle );

		quickslot.reset();
		QuickSlotButton.reset();
		Toolbar.swappedQuickslots = false;

		Dungeon.challenges = bundle.getInt( CHALLENGES );
		fullJournal = isChallenged(Challenges.TEST_MODE) && bundle.getBoolean(FULL_JOURNAL);
		Dungeon.mobsToChampion = bundle.getInt( MOBS_TO_CHAMPION );

		// Restore Snake Bite Manager state
		SnakeBiteChallengeManager.restore(bundle);
		if (!Messages.restoreFromBundle(bundle)) {
			SnakeBiteChallengeManager.initializeMessageTheme();
		}

		Dungeon.level = null;
		Dungeon.depth = -1;
		
		Scroll.restore( bundle );
		Potion.restore( bundle );
		Ring.restore( bundle );

		quickslot.restorePlaceholders( bundle );
		
		if (fullLoad) {
			
			LimitedDrops.restore( bundle.getBundle(LIMDROPS) );

			chapters = new HashSet<>();
			int ids[] = bundle.getIntArray( CHAPTERS );
			if (ids != null) {
				for (int id : ids) {
					chapters.add( id );
				}
			}
			
			Bundle quests = bundle.getBundle( QUESTS );
			BossRoute.restore(quests);
			if (!quests.isNull()) {
				Ghost.Quest.restoreFromBundle( quests );
				Wandmaker.Quest.restoreFromBundle( quests );
				Blacksmith.Quest.restoreFromBundle( quests );
				Imp.Quest.restoreFromBundle( quests );
			} else {
				Ghost.Quest.reset();
				Wandmaker.Quest.reset();
				Blacksmith.Quest.reset();
				Imp.Quest.reset();
			}
			
			SpecialRoom.restoreRoomsFromBundle(bundle);
			SecretRoom.restoreRoomsFromBundle(bundle);
		}
		
		Bundle badges = bundle.getBundle(BADGES);
		if (!badges.isNull()) {
			Badges.loadLocal( badges );
		} else {
			Badges.reset();
		}
		
		Notes.restoreFromBundle( bundle );
		
		//动作按钮槽是全局的。槽里如果还留着上一个英雄对象的按钮（读档前那个状态实例），
		//新读出来的状态看到「槽已被占」就不会再放自己的按钮，读档后按钮点了没反应或者不出现。
		//所以恢复英雄之前先清空，由各状态在恢复时重新占位。
		//（从存档界面「继续」时窗口那边已经清过一次；这里保证所有读档入口都一样）
		ActionIndicator.clearAction();

		hero = null;
		hero = (Hero)bundle.get( HERO );
		
		depth = bundle.getInt( DEPTH );
		branchId = bundle.getString(BRANCH_ID);

		gateChains.clear();
		String[] chains = bundle.getStringArray(GATE_CHAINS);
		if (chains == null) {
			chains = bundle.getStringArray(LEGACY_CYCLE_CHAINS);
		}
		if (chains != null) {
			for (String s : chains) {
				String[] parts = s.split("\\|");
				if (parts.length == 2) gateChains.put(parts[0], Integer.parseInt(parts[1]));
			}
		}
		if (!bundle.contains(BRANCH_ID) || !Branches.exists(branchId)
				|| depth > Branches.get(branchId).maxDepth) {
			throw new IncompatibleSaveException("Invalid saved branch: " + branchId);
		}

		gold = bundle.getInt( GOLD );
		energy = bundle.getInt( ENERGY );
		if (Branches.VAULT.equals(branchId)) {
			EscapeCrystal crystal = hero.belongings.getItem(EscapeCrystal.class);
			if (crystal != null) crystal.onVaultLoad(hero);
		}
		hero.settleAlchemyEnergy();
		// 背包先于主手和饰品恢复，秘典要等虚拟等级也可用后再计算上限。
		Morello.refreshWands(hero);

		Statistics.restoreFromBundle( bundle );
		// 旧档只有典狱长层会生成控制器。过了监狱就补记，避免漏掉暂存宝库、遗失或留在地上的控制器。
		if (!bundle.contains(Statistics.CONTROLLER_READY) && Statistics.deepestFloor > layout.at(10)) {
			Statistics.controllerReadyAt = 0;
		}
		Generator.restoreFromBundle( bundle );

		generatedLevels.clear();
			for (String key : bundle.getStringArray(GENERATED_LEVELS)){
				generatedLevels.add(key);
			}

		droppedItems = new SparseArray<>();
		portedItems = new SparseArray<>();
		for (int i=1; i <= layout.last; i++) {

			//dropped items
			ArrayList<Item> items = new ArrayList<>();
			if (bundle.contains(Messages.format( DROPPED, i )))
				for (Bundlable b : bundle.getCollection( Messages.format( DROPPED, i ) ) ) {
					items.add( (Item)b );
				}
			if (!items.isEmpty()) {
				droppedItems.put( i, items );
			}

			//ported items
			items = new ArrayList<>();
			if (bundle.contains(Messages.format( PORTED, i )))
				for (Bundlable b : bundle.getCollection( Messages.format( PORTED, i ) ) ) {
					items.add( (Item)b );
				}
			if (!items.isEmpty()) {
				portedItems.put( i, items );
			}
		}

	}
	
	public static Level loadLevel( int save ) throws IOException {
		
		levelJustGenerated = false;
		Dungeon.level = null;
		Actor.clear();

		// ensure the deck state of the branch being loaded is active (no-op on main)
		Generator.ensureBranchState(branchId);

		Bundle bundle = FileUtils.bundleFromFile( GamesInProgress.depthFile( save, depth, branchId ));

		Level level = (Level)bundle.get( LEVEL );

		if (level == null){
			throw new IOException();
		}
		if (Branches.VAULT.equals(branchId)) Imp.Quest.restoreVaultEntrance(level);
		return level;
	}

	public static Level loadOrCreateLevel(int save, String targetBranch, int targetDepth) throws IOException {
		if (!Branches.exists(targetBranch)) {
			throw new IllegalArgumentException("Unknown branch: " + targetBranch);
		}
		Branch branch = Branches.get(targetBranch);
		if (targetDepth < 1 || targetDepth > branch.maxDepth) {
			throw new IllegalArgumentException("Invalid floor: " + targetBranch + ":" + targetDepth);
		}

		depth = targetDepth;
		branchId = targetBranch;
		// ensure the target branch's independent item-deck state is active
		// before any of its floors are generated (route-independent decks)
		Generator.ensureBranchState(targetBranch);
		return levelHasBeenGenerated(targetDepth, targetBranch) ? loadLevel(save) : newLevel();
	}
	
	public static void deleteGame( int save, boolean deleteLevels ) {

		if (deleteLevels) {
			String folder = GamesInProgress.gameFolder(save);
			for (String file : FileUtils.filesInDir(folder)){
				if (file.contains("depth")){
					FileUtils.deleteFile(folder + "/" + file);
				}
			}
		}

		FileUtils.overwriteFile(GamesInProgress.gameFile(save), 1);
		
		GamesInProgress.delete( save );
	}
	
	public static void preview( GamesInProgress.Info info, Bundle bundle ) {
		info.layout = FloorLayout.read(bundle);
		info.depth = bundle.getInt( DEPTH );
		info.branchId = bundle.getString( BRANCH_ID );
		info.version = bundle.getInt( VERSION );
		info.challenges = bundle.getInt( CHALLENGES );
		info.seed = bundle.getLong( SEED );
		info.customSeed = bundle.getString( CUSTOM_SEED );
		info.daily = bundle.getBoolean( DAILY );
		info.dailyReplay = bundle.getBoolean( DAILY_REPLAY );

		Hero.preview( info, bundle.getBundle( HERO ) );
		Statistics.preview( info, bundle );
	}
	
	public static void fail( Object cause ) {
		if (WndResurrect.instance == null) {
			updateLevelExplored();
			Statistics.gameWon = false;
			Rankings.INSTANCE.submit( false, cause );
		}
	}
	
	public static void win( Object cause ) {

		updateLevelExplored();
		Statistics.gameWon = true;

		hero.belongings.identify();

		Rankings.INSTANCE.submit( true, cause );
	}

	public static void updateLevelExplored(){
		if (branchId.equals(Branches.MAIN) && level instanceof RegularLevel && !Dungeon.bossLevel()){
			Statistics.floorsExplored.put( depth, level.isLevelExplored(depth));
		}
	}

	// 仅用于重绘迷雾，切换楼层时重置。
	private static int lastObserveRadius;

	public static void observe(){
		int dist = Math.max(Dungeon.hero.viewDistance, 8);
		dist *= 1f + 0.25f*Dungeon.hero.pointsInTalent(Talent.FARSIGHT);

		if (Dungeon.hero.buff(MagicalSight.class) != null){
			dist = Math.max( dist, MagicalSight.DISTANCE );
		}

		// 明灯等效果消失时，旧范围的外围也要变暗。实际视野仍按当前视距计算。
		int radius = dist + 1;
		observe(Math.max(radius, lastObserveRadius));
		lastObserveRadius = radius;
	}
	
	public static void observe( int dist ) {

		if (level == null) {
			return;
		}
		
		level.updateFieldOfView(hero, level.heroFOV);

		// 悬在场外的巨魔神比正常视野高，靠近、离开和遮挡时需同时刷新整个部件。
		if (level instanceof TrollGodLevel && ((TrollGodLevel) level).suspended()) dist = level.height();

		int x = hero.pos % level.width();
		int y = hero.pos / level.width();
	
		//left, right, top, bottom
		int l = Math.max( 0, x - dist );
		int r = Math.min( x + dist, level.width() - 1 );
		int t = Math.max( 0, y - dist );
		int b = Math.min( y + dist, level.height() - 1 );
	
		int width = r - l + 1;
		int height = b - t + 1;
		
		int pos = l + t * level.width();
	
		for (int i = t; i <= b; i++) {
			BArray.or( level.visited, level.heroFOV, pos, width, level.visited );
			pos+=level.width();
		}

		//always visit adjacent tiles, even if they aren't seen
		for (int i : PathFinder.NEIGHBOURS9){
			level.visited[hero.pos+i] = true;
		}
	
		GameScene.updateFog(l, t, width, height);

		boolean stealthyMimics = MimicTooth.stealthyMimics();
		if (hero.buff(MindVision.class) != null){
			for (Mob m : level.mobs.toArray(new Mob[0])){
				if (stealthyMimics && m instanceof Mimic && m.alignment == Char.Alignment.NEUTRAL){
					continue;
				}

				BArray.or( level.visited, level.heroFOV, m.pos - 1 - level.width(), 3, level.visited );
				BArray.or( level.visited, level.heroFOV, m.pos - 1, 3, level.visited );
				BArray.or( level.visited, level.heroFOV, m.pos - 1 + level.width(), 3, level.visited );
				//updates adjacent cells too
				GameScene.updateFog(m.pos, 2);
			}
		}

		switch (Dungeon.hero.pointsInTalent(Talent.SOUL_NOWIFI)){
			case 1:
				for (Mob m : level.mobs.toArray(new Mob[0])){
					if (stealthyMimics && m instanceof Mimic && m.alignment == Char.Alignment.NEUTRAL || m.HP > m.HT / 4){
						continue;
					}

					BArray.or( level.visited, level.heroFOV, m.pos - 1 - level.width(), 3, level.visited );
					BArray.or( level.visited, level.heroFOV, m.pos - 1, 3, level.visited );
					BArray.or( level.visited, level.heroFOV, m.pos - 1 + level.width(), 3, level.visited );
					//updates adjacent cells too
					GameScene.updateFog(m.pos, 2);
				}
			break;
			case 2:
				for (Mob m : level.mobs.toArray(new Mob[0])){
					if (stealthyMimics && m instanceof Mimic && m.alignment == Char.Alignment.NEUTRAL || m.HP > m.HT * 0.4){
						continue;
					}

					BArray.or( level.visited, level.heroFOV, m.pos - 1 - level.width(), 3, level.visited );
					BArray.or( level.visited, level.heroFOV, m.pos - 1, 3, level.visited );
					BArray.or( level.visited, level.heroFOV, m.pos - 1 + level.width(), 3, level.visited );
					//updates adjacent cells too
					GameScene.updateFog(m.pos, 2);
				}
			break;
		}

		if (hero.buff(Awareness.class) != null){
			for (Heap h : level.heaps.valueList()){
				BArray.or( level.visited, level.heroFOV, h.pos - 1 - level.width(), 3, level.visited );
				BArray.or( level.visited, level.heroFOV, h.pos - 1, 3, level.visited );
				BArray.or( level.visited, level.heroFOV, h.pos - 1 + level.width(), 3, level.visited );
				GameScene.updateFog(h.pos, 2);
			}
		}

		for (TalismanOfForesight.CharAwareness c : hero.buffs(TalismanOfForesight.CharAwareness.class)){
			Char ch = (Char) Actor.findById(c.charID);
			if (ch == null || !ch.isAlive()) continue;
			BArray.or( level.visited, level.heroFOV, ch.pos - 1 - level.width(), 3, level.visited );
			BArray.or( level.visited, level.heroFOV, ch.pos - 1, 3, level.visited );
			BArray.or( level.visited, level.heroFOV, ch.pos - 1 + level.width(), 3, level.visited );
			GameScene.updateFog(ch.pos, 2);
		}

		for (TalismanOfForesight.HeapAwareness h : hero.buffs(TalismanOfForesight.HeapAwareness.class)){
			if (Dungeon.depth != h.depth || !Dungeon.branchId.equals(h.branchId)) continue;
			BArray.or( level.visited, level.heroFOV, h.pos - 1 - level.width(), 3, level.visited );
			BArray.or( level.visited, level.heroFOV, h.pos - 1, 3, level.visited );
			BArray.or( level.visited, level.heroFOV, h.pos - 1 + level.width(), 3, level.visited );
			GameScene.updateFog(h.pos, 2);
		}

		for (RevealedArea a : hero.buffs(RevealedArea.class)){
			if (Dungeon.depth != a.depth || !Dungeon.branchId.equals(a.branchId)) continue;
			BArray.or( level.visited, level.heroFOV, a.pos - 1 - level.width(), 3, level.visited );
			BArray.or( level.visited, level.heroFOV, a.pos - 1, 3, level.visited );
			BArray.or( level.visited, level.heroFOV, a.pos - 1 + level.width(), 3, level.visited );
			GameScene.updateFog(a.pos, 2);
		}

		for (Char ch : Actor.chars()){
			if (ch instanceof WandOfWarding.Ward
					|| ch instanceof WandOfRegrowth.Lotus
					|| ch instanceof SpiritHawk.HawkAlly){
				x = ch.pos % level.width();
				y = ch.pos / level.width();

				//left, right, top, bottom
				dist = ch.viewDistance+1;
				l = Math.max( 0, x - dist );
				r = Math.min( x + dist, level.width() - 1 );
				t = Math.max( 0, y - dist );
				b = Math.min( y + dist, level.height() - 1 );

				width = r - l + 1;
				height = b - t + 1;

				pos = l + t * level.width();

				for (int i = t; i <= b; i++) {
					BArray.or( level.visited, level.heroFOV, pos, width, level.visited );
					pos+=level.width();
				}
				GameScene.updateFog(ch.pos, dist);
			}
		}

		Notes.observeBranchEntrances();
		GameScene.afterObserve();
	}

	//we store this to avoid having to re-allocate the array with each pathfind
	private static boolean[] passable;

	private static void setupPassable(){
		if (passable == null || passable.length != Dungeon.level.length())
			passable = new boolean[Dungeon.level.length()];
		else
			BArray.setFalse(passable);
	}

	public static boolean[] findPassable(Char ch, boolean[] pass, boolean[] vis, boolean chars){
		return findPassable(ch, pass, vis, chars, chars);
	}

	public static boolean[] findPassable(Char ch, boolean[] pass, boolean[] vis, boolean chars, boolean considerLarge){
		setupPassable();
		if (ch.flying || ch.buff( Amok.class ) != null) {
			BArray.or( pass, Dungeon.level.avoid, passable );
		} else {
			System.arraycopy( pass, 0, passable, 0, Dungeon.level.length() );
		}

		if (considerLarge && Char.hasProp(ch, Char.Property.LARGE)){
			BArray.and( passable, Dungeon.level.openSpace, passable );
		}

		ch.modifyPassable(passable);

		if (chars) {
			for (Char c : Actor.chars()) {
				if (vis[c.pos]) {
					passable[c.pos] = false;
				}
			}
		}

		return passable;
	}

	public static PathFinder.Path findPath(Char ch, int to, boolean[] pass, boolean[] vis, boolean chars) {

		return PathFinder.find( ch.pos, to, findPassable(ch, pass, vis, chars) );

	}
	
	public static int findStep(Char ch, int to, boolean[] pass, boolean[] visible, boolean chars ) {

		if (Dungeon.level.adjacent( ch.pos, to )) {
			return Actor.findChar( to ) == null && pass[to] ? to : -1;
		}

		return PathFinder.getStep( ch.pos, to, findPassable(ch, pass, visible, chars) );

	}
	
	public static int flee( Char ch, int from, boolean[] pass, boolean[] visible, boolean chars ) {
		boolean[] passable = findPassable(ch, pass, visible, false, true);
		passable[ch.pos] = true;

		boolean canApproach = ch.buff(Terror.class) == null && ch.buff(Dread.class) == null;
		int lookahead = canApproach ? 8 : 4;
		// 同伴不应截断威胁源的距离图。只有选中的第一步被占用才排除并重试。
		while (true) {
			// 恐惧时 getStepBack 会就地屏蔽靠近威胁的格子，重试仍需要原地形。
			boolean[] attempt = chars && !canApproach ? passable.clone() : passable;
			int step = PathFinder.getStepBack(ch.pos, from, lookahead, attempt, canApproach);
			if (!chars || step == -1 || Actor.findChar(step) == null) return step;
			passable[step] = false;
		}
	}

	/**
	 * [Plant TRAP]
	 * @param pos
	 */
	public static void plantVineTrap(int pos){
		VineTrap v=new VineTrap();
		v.pos=pos;
		level.plants.put(pos,v);
		GameScene.plantSeed( pos );
	}

}
