package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.*;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DragonOrb;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.BookshelfBlock;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.AquaBlast;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfClairvoyance;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GnollKingBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.noosa.Game;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;
import static rpdtest.scenarios.RegionBossSupport.*;

public class BossRoutes implements Scenario {
	public String describe() { return "有无镐子、三首领种子选取、原路线与封门复活"; }

	private static void checkArena(H h, boolean mech) {
		h.world("王座和唤灵基座调查", () -> {
			Level level = Dungeon.level;
			CityBossLevel.CustomGroundVisuals ground = level.customTiles.stream()
					.filter(CityBossLevel.CustomGroundVisuals.class::isInstance)
					.map(CityBossLevel.CustomGroundVisuals.class::cast).findFirst().orElseThrow();
			int w = level.width(), throne = CityBossLevel.throne;
			int[] cells = {throne, throne + 3*w + 3};
			String[] keys = {"throne_desc", "summoning_desc"};
			for (int i = 0; i < cells.length; i++) {
				int cell = cells[i];
				int terrain = level.map[cell];
				if (mech && i == 0) {
					boolean carpet = true;
					for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) {
						int c = throne + y*w + x;
						carpet &= level.map[c] == Terrain.EMPTY_SP && !level.solid[c] && level.passable[c];
					}
					h.check(carpet && !Messages.get(level, "throne_desc").equals(ground.desc(cell % w, cell / w)),
							"机甲新场地红毯九格完整可通行，移除王座说明");
					level.map[cell] = Terrain.CUSTOM_DECO;
				}
				if (mech && i == 1) {
					h.check(terrain == Terrain.EMPTY && level.passable[cell] && !level.solid[cell], "机甲的旧召唤台位置为可通行的普通地面");
					h.check(!Messages.get(level, "summoning_desc").equals(ground.desc(cell % w, cell / w)),
							"新场地不显示旧基座说明");
					// 旧档保留原有基座，只在读取说明期间模拟该地块。
					level.map[cell] = Terrain.PEDESTAL;
				}
				String desc;
				try {
					desc = ground.desc(cell % w, cell / w);
				} finally {
					level.map[cell] = terrain;
				}
				String original = Messages.get(CityBossLevel.class, keys[i]);
				String variant = Messages.get(CityBossLevel.Mech.class, keys[i]);
				h.check(!original.equals(variant) && (mech ? variant : original).equals(desc),
						(mech ? "机甲" : "矮人王") + "场地介绍 " + keys[i]);
			}
		});
	}

	private static void seed(H h, int floor, int choice) {
		h.world("查找候选种子 " + floor + "/" + choice, () -> {
			Statistics.bigsnake_zikk = false;
			Statistics.DM300MustBoss = false;
			Statistics.gnollMustBoss = false;
			for (long i=1;i<=256;i++) {
				Dungeon.seed=i;
				Random.pushGenerator(Dungeon.seedForDepth(floor, Branches.MAIN) + 3);
				int value = Random.Int(floor == 24 || floor == 30 ? 2 : 3);
				Random.popGenerator();
				if (value == choice) return;
			}
			throw new AssertionError("未找到候选种子");
		});
	}

	private static boolean hasLairSupplies() {
		return items(DragonOrb.class) == 1 && items(AquaBrew.class) == 8 && items(AquaBlast.class) == 0
				&& items(StoneOfClairvoyance.class) == 2 && items(PotionOfPurity.class) == 1;
	}

	private static boolean sewerRoute(Class<?> type) {
		if (type == SewerCrocodile.class) {
			return Dungeon.level instanceof SewerBossLevel.Crocodile && !Dungeon.level.locked
					&& Dungeon.level.mobs.stream().noneMatch(type::isInstance)
					&& rpdtest.Reflect.get(Dungeon.level, "lair") != null;
		}
		return Dungeon.level.mobs.stream().filter(type::isInstance).count() == 1;
	}

	private static void revive(H h) {
		h.world("无祝福复活，重建已封门楼层", () -> {
			h.require(Dungeon.level.locked, "首领战已开始");
			InterlevelScene.mode = InterlevelScene.Mode.RESURRECT;
			Game.switchScene(InterlevelScene.class);
		});
		h.waitReady();
		h.frames(8);
	}

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR,"BOSSPICKS");
		h.setHeroHP(2000,2000);
		for (int i=0; i<3; i++) {
			seed(h,6,i);
			h.gotoLevel(6,null);
			Class<?> type=new Class[]{Goo.class,BigSnake_Zikk.class,SewerCrocodile.class}[i];
			h.check(h.get(() -> sewerRoute(type)),"六层首领路线 " + type.getSimpleName());
			h.saveAndReload();
			h.check(h.get(() -> sewerRoute(type)),"读档不重抽 " + type.getSimpleName());
		}
		seed(h,18,0);
		h.gotoLevel(18,null);
		h.check(h.get(() -> Dungeon.level instanceof CavesBossLevel || Dungeon.level instanceof GnollKingBossLevel),"相同种子不带镐时走原路线");
		h.give(new Pickaxe());
		seed(h,18,1);
		h.gotoLevel(18,null);
		h.check(h.get(() -> !(Dungeon.level instanceof DragonBossLevel)), "即使有镐也可能遇到原首领");
		seed(h,18,0);
		h.world("已选定原双王", () -> Statistics.gnollMustBoss=true);
		h.gotoLevel(18,null);
		h.check(h.get(() -> Dungeon.level instanceof GnollKingBossLevel), "已有双王选择不覆盖");
		seed(h,18,0);
		h.world("已选定原矿机", () -> Statistics.DM300MustBoss=true);
		h.gotoLevel(18,null);
		h.check(h.get(() -> Dungeon.level instanceof CavesBossLevel), "已有矿机选择不覆盖");
		seed(h,18,0);
		h.gotoLevel(18,null);
		h.require(h.get(() -> Dungeon.level instanceof DragonBossLevel), "带镐可选中龙窟");
		h.world("移除已交还的镐，保留已生成的矿区", () -> {
			Dungeon.hero.belongings.getItem(Pickaxe.class).detach(Dungeon.hero.belongings.backpack);
			h.check(Dungeon.hero.belongings.getItem(Pickaxe.class)==null && Pickaxe.miningTool(Dungeon.hero)!=null
					&& Dungeon.hero.belongings.getItem(Pickaxe.class)==null, "回到龙窟时不生成背包物品");
			hit(find(CaveDragon.class),1);
		});
		h.check(h.get(BossRoutes::hasLairSupplies), "初次生成八瓶水爆魔药，不混入旧晶核");
		revive(h);
		h.check(h.get(() -> Dungeon.level instanceof DragonBossLevel && hasLairSupplies()
				&& find(CaveDragon.class).isDormant()), "无镐复活保留龙窟，入口物资只发一份");
		seed(h,24,1);
		h.gotoLevel(24,null);
		h.check(h.get(() -> Dungeon.level.getClass()==CityBossLevel.class),"原矮人王路线");
		checkArena(h,false);
		seed(h,24,0);
		h.gotoLevel(24,null);
		h.check(h.get(() -> Dungeon.level.getClass()==CityBossLevel.Mech.class),"机甲路线");
		checkArena(h,true);
		h.gotoLevel(24,CityBossLevel.class);
		h.world("模拟旧档王座已开战", () -> Dungeon.level.seal());
		revive(h);
		h.check(h.get(() -> Dungeon.level.getClass()==CityBossLevel.class),"将会抽到机甲的种子复活仍保留矮人王");
		seed(h,6,2);
		h.gotoLevel(6,SewerBossLevel.class);
		h.world("模拟旧档粘咕已开战", () -> Dungeon.level.seal());
		revive(h);
		h.check(h.get(() -> Dungeon.level.mobs.stream().anyMatch(Goo.class::isInstance)), "将会抽到鳄鱼的种子复活仍保留粘咕");
		seed(h,30,1);
		h.gotoLevel(30,null);
		h.check(h.get(() -> Dungeon.level.getClass() == HallsBossLevel.class), "原古神路线");
		seed(h,30,0);
		h.gotoLevel(30,null);
		h.check(h.get(() -> Dungeon.level instanceof TrollGodLevel && items(BookshelfBlock.class) == TrollArena.STARTING_SHELVES),
				"巨魔神路线与入口书架");
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.level instanceof TrollGodLevel && items(BookshelfBlock.class) == TrollArena.STARTING_SHELVES),
				"读档不重抽或重复发放");
		seed(h,30,1);
		h.world("模拟测试模式指定巨魔神", () -> Dungeon.level.seal());
		revive(h);
		h.check(h.get(() -> Dungeon.level instanceof TrollGodLevel && items(BookshelfBlock.class) == TrollArena.STARTING_SHELVES),
				"古神种子复活仍在巨魔神房间，地上没有重复的书架");
		seed(h,30,0);
		h.gotoLevel(30,HallsBossLevel.class);
		h.world("模拟旧版古神终层已开战", () -> Dungeon.level.seal());
		revive(h);
		h.check(h.get(() -> Dungeon.level.getClass() == HallsBossLevel.class),
				"旧档复活不换成巨魔神");
		h.world("五层一区老档",()-> Dungeon.layout=FloorLayout.CLASSIC);
		for (int f : new int[]{5,15,20,25}) {
			h.gotoLevel(f,null);
			h.check(h.get(() -> Dungeon.depth==f && Dungeon.bossLevel() && !(Dungeon.level instanceof CityBossLevel.Mech)
					&& !(Dungeon.level instanceof TrollGodLevel) && !(Dungeon.level instanceof DragonBossLevel)
					&& !(Dungeon.level instanceof SewerBossLevel.Crocodile)), "老档原层 " + f);
		}
	}
}
