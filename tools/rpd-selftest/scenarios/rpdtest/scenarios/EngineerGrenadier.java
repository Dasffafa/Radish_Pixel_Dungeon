package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.TestArenaLevel;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.MetalPart;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.GrenadierBombs;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.RegrowthBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.noosa.Game;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerGrenadier implements Scenario {
	@Override
	public String describe() {
		return "爆破手制作、拆分升级、随身炼制、投掷归属与临时奖励读档过期";
	}

	private static Bomb bomb(int level, boolean temporary) {
		for (Bomb bomb : Dungeon.hero.belongings.getAllItems(Bomb.class)) {
			if (bomb.getClass() == Bomb.class && bomb.level() == level && bomb.temporary() == temporary) return bomb;
		}
		return null;
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		Hero hero = h.get(() -> Dungeon.hero);
		MetalPart parts = h.give(new MetalPart());
		h.world("设置资源", () -> {
			parts.quantity(15);
			Dungeon.energy = 5;
		});
		h.check(h.get(() -> !GrenadierBombs.craftBomb(hero, parts) && parts.quantity() == 15),
				"非爆破手不能通过旧引用制作");
		h.world("转职", () -> {
			hero.subClass = HeroSubClasses.GRENADIER;
			hero.HP = hero.HT = 300;
			Talent.initSubclassTalents(hero);
			hero.powerOfImp = true;
			Talent.initT4Talents(hero);
			hero.talents.get(2).put(Talent.ADDED_POWDER, 1);
			Dungeon.energy = 1;
		});
		h.check(h.get(() -> !GrenadierBombs.craftBomb(hero, parts) && parts.quantity() == 15
				&& Dungeon.energy == 1), "能量不足不消耗零件");
		h.world("补充能量", () -> Dungeon.energy = 20);
		float time = h.now();
		h.input("打开合成框", () -> GrenadierBombs.offerCraft(hero, parts));
		h.chooseOption(1);
		h.check(h.now() == time && h.get(() -> parts.quantity() == 15 && Dungeon.energy == 20),
				"取消制作无消耗");
		h.input("制作一枚", () -> GrenadierBombs.offerCraft(hero, parts));
		h.chooseOption(0);
		h.waitReady();
		h.check(h.now() == time + 1 && h.get(() -> parts.quantity() == 12 && Dungeon.energy == 18
				&& bomb(0, false) != null), "成功扣除三零件、二能量和一回合");
		h.world("同一堆叠", () -> GrenadierBombs.craftBomb(hero, parts));
		h.checkFatal(h.get(() -> bomb(0, false).quantity() == 2), "同等级可叠放");
		h.world("升级其中一枚", () -> GrenadierBombs.upgradeBomb(hero, bomb(0, false), parts));
		h.checkFatal(h.get(() -> bomb(0, false).quantity() == 1 && bomb(1, false).quantity() == 1
				&& parts.quantity() == 8 && !GrenadierBombs.upgradeBomb(hero, bomb(1, false), parts)),
				"升级只影响一枚且一级天赋最多升到一级");
		h.world("加量赠礼满级", () -> {
			hero.talents.get(2).put(Talent.ADDED_POWDER, 3);
			hero.talents.get(2).put(Talent.EXPLOSION_PROOF, 2);
			hero.talents.get(3).put(Talent.URGENT_DEMOLITION, 4);
			GrenadierBombs.upgradeBomb(hero, bomb(1, false), parts);
			GrenadierBombs.upgradeBomb(hero, bomb(2, false), parts);
		});
		h.check(h.get(() -> bomb(3, false) != null && !GrenadierBombs.canUpgrade(hero, bomb(3, false))
				&& parts.quantity() == 6), "满级上限为三级");
		PotionOfHealing reagent = h.give(new PotionOfHealing());
		h.world("装入炼金材料", () -> Dungeon.energy = 0);
		h.check(h.get(() -> !GrenadierBombs.enhance(hero, bomb(3, false), reagent)
				&& hero.belongings.contains(reagent) && bomb(3, false) != null), "炼制失败时不损材料");
		h.world("补充能量", () -> Dungeon.energy = 10);
		h.check(h.get(() -> GrenadierBombs.enhance(hero, bomb(3, false), reagent)
				&& hero.belongings.getItem(RegrowthBomb.class).level() == 3 && Dungeon.energy == 7
				&& !hero.belongings.contains(reagent)), "随身炼制复用配方费用并继承升级等级");
		time = h.now();
		h.input("紧急拆迁", () -> GrenadierBombs.offerCraft(hero, parts));
		h.chooseOption(0);
		h.waitReady();
		h.check(h.now() == time && h.get(() -> bomb(1, false) != null), "满级制作不耗时且自带一级");
		int cell = h.heroPos() + 4;
		Rat rat = h.spawn(new Rat(), cell);
		h.affect(rat, Paralysis.class, 50f);
		int width = h.get(() -> Dungeon.level.width());
		h.world("低血量目标和受保护的门与物品", () -> {
			rat.HP = 1;
			Level.set(cell + width, Terrain.DOOR);
			Dungeon.level.drop(new PotionOfHealing(), cell - width).sprite.drop();
		});
		Bomb thrown = h.get(() -> bomb(1, false));
		time = h.now();
		h.use(thrown, Bomb.AC_LIGHTTHROW);
		h.input("选择目标", () -> GameScene.handleCell(cell));
		h.waitReady();
		h.check(h.now() == time && h.get(() -> !rat.isAlive() && thrown.fuse == null
				&& hero.buff(Haste.class) != null), "落地即结算，不花回合，击杀获得极速");
		h.check(h.get(() -> Dungeon.level.map[cell + width] == Terrain.DOOR
				&& Dungeon.level.heaps.get(cell - width) != null), "防爆二级保护门和物品");
		h.checkFatal(h.get(() -> bomb(1, true) != null && !GrenadierBombs.canUpgrade(hero, bomb(1, true))
				&& !GrenadierBombs.canEnhance(hero, bomb(1, true))), "临时奖励独立且不能升级或炼制");
		h.rest(2);
		h.saveAndReload();
		h.check(h.get(() -> bomb(1, true) != null && bomb(0, false) != null), "读档保留未过期临时奖励与原有道具");
		h.rest(3);
		h.check(h.get(() -> bomb(1, true) == null && bomb(0, false) != null), "五回合后只移除临时道具");
		h.world("再次获得临时奖励", () -> GrenadierBombs.onKill(Dungeon.hero));
		h.checkFatal(h.get(() -> bomb(1, true) != null), "复活前有未过期奖励");
		h.world("复活并遗失背包", () -> Dungeon.hero.resurrect());
		h.checkFatal(h.get(() -> Dungeon.hero.belongings.lostInventory() && bomb(1, true) == null),
				"遗失的物品无法使用");
		h.rest(6);
		h.world("找回背包", () -> Buff.detach(Dungeon.hero, LostInventory.class));
		h.check(h.get(() -> bomb(1, true) == null && bomb(0, false) != null
				&& Dungeon.hero.buff(GrenadierBombs.TemporaryTimer.class) == null),
				"找回背包时已清理过期奖励，保留常规物品");
		int drop = h.get(() -> Dungeon.hero.pos);
		h.world("同一堆内放入普通物品和临时奖励", () -> {
			// 测试场地继承 DeadEndLevel，不会自动登记为可返回的已生成楼层。
			Dungeon.generatedLevels.add(Dungeon.levelKey(Branches.MAIN, Dungeon.depth));
			GrenadierBombs.onKill(Dungeon.hero);
			Dungeon.level.drop(new MetalPart(), drop).sprite.drop();
			Bomb temp = bomb(1, true);
			Dungeon.level.drop(temp.detachAll(Dungeon.hero.belongings.backpack), drop).sprite.drop();
		});
		h.checkFatal(h.get(() -> Dungeon.level.heaps.get(drop).items.size() == 2), "离层前两件物品在同一格");
		h.gotoLevel(2, TestArenaLevel.class);
		h.rest(6);
		h.world("用返回通道载入旧层，不重新生成", () -> {
			InterlevelScene.mode = InterlevelScene.Mode.RETURN;
			InterlevelScene.returnBranchId = Branches.MAIN;
			InterlevelScene.returnDepth = 1;
			InterlevelScene.returnPos = -1;
			Game.switchScene(InterlevelScene.class);
		});
		h.waitReady();
		h.checkFatal(h.get(() -> {
			Heap heap = Dungeon.level.heaps.get(drop);
			return Dungeon.depth == 1 && !Dungeon.levelJustGenerated && heap != null
					&& heap.items.stream().anyMatch(item -> item instanceof MetalPart);
		}), "返回的是原楼层，金属零件仍在原位");
		h.check(h.get(() -> Dungeon.level.heaps.get(drop).items.size() == 1), "返回旧层时清理同堆已过期的奖励");
	}
}
