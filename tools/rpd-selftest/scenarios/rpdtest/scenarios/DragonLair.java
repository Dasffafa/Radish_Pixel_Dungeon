package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.*;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DragonOrb;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.MetalShard;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfClairvoyance;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import static rpdtest.scenarios.RegionBossSupport.*;

public class DragonLair implements Scenario {
	public String describe() { return "龙窟挖掘、入口补给、苏醒预警、宝珠与阶段读档"; }

	private static CaveDragon dragon() { return find(CaveDragon.class); }

	private static void finishPhase(H h) {
		advance(h, 1);
		h.check(h.get(() -> pending(dragon()).equals("PHASE") && (int)Reflect.get(dragon(), "windup") == 1),
				"仍有一回合转阶段预警");
		advance(h, 1);
		h.check(h.get(() -> pending(dragon()).equals("null") && dragon().paralysed == 0), "如期释放，转阶段不会麻痹巨龙");
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "DRAGONORB");
		h.setHeroHP(1000, 1000);
		h.give(new Pickaxe());
		h.gotoLevel(18, DragonBossLevel.class);
		h.world("检查龙窟", () -> {
			Level l = Dungeon.level;
			h.check(l.getTransition(LevelTransition.Type.REGULAR_EXIT).destDepth == 19
					&& l.getTransition(LevelTransition.Type.REGULAR_ENTRANCE).destDepth == 17, "上下楼层配对");
			h.check(!l.locked && l.map[l.exit()] == Terrain.LOCKED_EXIT
					&& !l.activateTransition(Dungeon.hero, l.getTransition(LevelTransition.Type.REGULAR_EXIT)), "挖到出口也不能绕过巨龙");
			h.check(items(DragonOrb.class) == 1 && items(StoneOfClairvoyance.class) == 2 && items(PotionOfPurity.class) == 1
					&& items(AquaBrew.class) == 8, "入口的宝珠、明示符石与8瓶水爆魔药");
			h.require(dragon().cores() == 8 && dragon().isDormant() && !l.openSpace[dragon().pos] && dragon().viewDistance == 12, "沉睡的巨龙尚在岩巢中");
			for (Mob mob : l.mobs) if (mob instanceof DragonCore) {
				h.check(l.passable[mob.pos] && mob.HP == 50 && mob.viewDistance == 8 && mob.buff(Doom.class) == null, "龙核位置、血量和视野 " + mob.pos);
				Buff.prolong(mob, Terror.class, 10f);
				Buff.prolong(mob, Amok.class, 10f);
				h.check(mob.state == mob.PASSIVE && mob.buff(Terror.class) == null && mob.buff(Amok.class) == null, "恐惧和狂乱不移动龙核");
			}
			Pickaxe pick = Dungeon.hero.belongings.getItem(Pickaxe.class);
			h.check(!pick.actions(Dungeon.hero).contains(Item.AC_DROP) && !pick.actions(Dungeon.hero).contains(Item.AC_THROW), "阻止丢失任务镐");
		});
		h.screenshot("lair-entrance");
		int[] wall = h.get(() -> {
			Level l = Dungeon.level;
			for (int c = l.width(); c < l.length()-l.width(); c++) {
				if (l.insideMap(c) && l.map[c] == Terrain.WALL && l.passable[c+1] && Actor.findChar(c+1) == null) return new int[]{c+1,c};
			}
			throw new AssertionError("未找到矿壁");
		});
		move(h, wall[0]);
		h.tryTap(wall[1]);
		h.check(h.get(() -> Dungeon.level.passable[wall[1]]), "实际点击挖通岩壁");
		int entrance = h.get(() -> Dungeon.level.entrance());
		move(h, entrance);
		h.walkTo(entrance-1);
		h.tryTap(entrance-1);
		DragonOrb orb = h.get(() -> Dungeon.hero.belongings.getItem(DragonOrb.class));
		h.require(orb != null, "捡起入口的宝珠");
		int center = h.get(() -> dragon().pos);
		h.setTerrain(center+3, Terrain.EMPTY);
		move(h, center+3);
		h.tryTap(center+2);
		h.require(h.get(() -> Dungeon.level.passable[center+2]), "能从外面挖开岩巢");
		move(h, center+2);
		h.tryTap(center+1);
		h.examine(center);
		h.screenshot("dragon-sleep");
		h.closeWindows();
		advance(h, 1);
		h.check(h.get(() -> dragon().isDormant() && !Dungeon.level.locked && marks() == 0), "接近和挖掘不惊醒巨龙");
		h.world("沉睡时先中麻痹气体，再受到攻击", () -> {
			CaveDragon d = dragon();
			Buff.prolong(d, Paralysis.class, 8f);
			h.require(d.paralysed == 1, "气体先于攻击生效");
			hit(d, 1);
			h.check(d.paralysed == 0 && d.buff(Paralysis.class) == null, "命中后立刻解除预埋的麻痹");
		});
		h.frames(5);
		h.check(h.get(() -> Dungeon.level.locked && BossHealthBar.isAssigned(dragon())
				&& pending(dragon()).equals("AWAKEN")), "首次受伤苏醒封门");
		int initial = h.get(RegionBossSupport::marks);
		h.check(initial > 0, "苏醒预警可见 " + initial);
		h.screenshot("dragon-wake");
		h.frames(165);
		h.check(h.get(RegionBossSupport::marks) == initial, "现实时间不清除预警");
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.level.locked && BossHealthBar.isAssigned(dragon())
				&& marks() == initial && dragon().cores() == 8), "预警与首领读档");
		h.screenshot("dragon-loaded");
		advance(h, 1);
		h.check(h.get(() -> pending(dragon()).equals("AWAKEN")), "苏醒确有两回合预警");
		h.throwAt(h.get(() -> Dungeon.hero.belongings.getItem(DragonOrb.class)), center);
		h.frames(5);
		h.check(h.get(() -> Dungeon.hero.belongings.getItem(DragonOrb.class) == null && marks() == 0
				&& pending(dragon()).equals("null") && dragon().baseEvasion() == 0
				&& dragon().buff(CaveDragon.Drained.class) != null && Dungeon.level.openSpace[center]
				&& dragon().baseStats()[0].equals("7-15") && dragon().baseStats()[1].equals("2-4")),
				"宝珠打断并削弱，苏醒被打断也能离巢");
		h.world("严格低于阶段阈值才蓄力", () -> {
			CaveDragon d = dragon();
			for (int i = 0; i < 3 && d.HP > 300; i++) hit(d, Math.min(35, d.HP - 300));
			h.check(d.HP == 300 && d.cores() == 8 && d.properties.contains(Char.Property.FIERY)
					&& !d.properties.contains(Char.Property.ACIDIC) && pending(d).equals("null"), "恰好四分之三仍仅有火属性");
			hit(d, 1);
			h.require(d.HP == 299 && pending(d).equals("PHASE") && (int)Reflect.get(d, "windup") == 2
					&& d.paralysed == 0 && !d.properties.contains(Char.Property.ACIDIC) && d.cores() == 8,
					"首次转阶段先蓄力两回合，不立即麻痹、增核或获得酸属性");
		});
		h.saveAndReload();
		h.world("重载转阶段蓄力", () -> {
			CaveDragon d = dragon();
			h.require(pending(d).equals("PHASE") && (int)Reflect.get(d, "windup") == 2 && d.cores() == 8
					&& !d.properties.contains(Char.Property.ACIDIC) && d.baseEvasion() == 0 && marks() > 0,
					"读档保留虚弱和转阶段预警，不提前召唤");
			Buff.detach(d, CaveDragon.Drained.class);
			h.require(d.baseEvasion() == 15, "投掷前排除第一次宝珠的残余虚弱");
		});
		h.throwAt(h.give(new DragonOrb()), center);
		h.check(h.get(() -> Dungeon.hero.belongings.getItem(DragonOrb.class) == null
				&& pending(dragon()).equals("PHASE") && (int)Reflect.get(dragon(), "windup") == 2
				&& dragon().paralysed == 0 && dragon().cores() == 8 && !dragon().properties.contains(Char.Property.ACIDIC)),
				"宝珠命中也不能打断转阶段，触发回合不消耗预警时间");
		h.check(h.get(() -> dragon().buff(CaveDragon.Drained.class) != null && dragon().baseEvasion() == 0),
				"破鳞期间的宝珠仍能独立施加虚弱");
		int loose = h.get(() -> items(DragonOrb.class));
		h.check(loose == 0, "宝珠已消耗，不留在地上");
		move(h, entrance);
		finishPhase(h);
		h.world("首次转阶段结束", () -> {
			CaveDragon d = dragon();
			h.require(d.cores() == 10 && d.properties.contains(Char.Property.ACIDIC), "实际释放后增加两核和酸属性");
			// 蓄力时八核仍在回复，隔离第五回合的护盾，重新打到 299 血以核对增核后的单次回复。
			Buff.detach(d, Barrier.class);
			for (int i = 0; i < 5 && d.HP > 299; i++) hit(d, Math.min(25, d.HP - 299));
			h.require(d.HP == 299 && pending(d).equals("null") && d.cores() == 10, "再次跨越四分之三不重复触发");
			h.check(d.disrupt() && d.buff(CaveDragon.Stunned.class) != null && d.buff(CaveDragon.Stunned.class).cooldown() == 1f,
					"转阶段结束后恢复宝珠的一回合麻痹");
		});
		h.saveAndReload();
		h.world("重载虚弱和麻痹", () -> {
			CaveDragon d = dragon();
			h.check(d.properties.contains(Char.Property.ACIDIC) && d.cores() == 10 && d.paralysed > 0
					&& d.baseEvasion() == 0 && pending(d).equals("null") && marks() == 0,
					"保留属性、龙核、虚弱与麻痹，预警已消除且不重复召唤");
		});
		advance(h, 1);
		h.check(h.get(() -> dragon().HP == 329), "十颗龙核回复30点生命，实测 " + h.get(() -> dragon().HP));
		h.world("跨阶段不重复召唤", () -> {
			CaveDragon d = dragon();
			for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) if (m instanceof DragonCore) DragonLimits.breakCore((DragonCore)m);
			h.check(d.cores() == 0 && items(DragonOrb.class) == loose + 4, "十核摧毁也只掉四颗宝珠");
			for (int i = 0; i < 3 && d.HP > 200; i++) hit(d, Math.min(50, d.HP - 200));
			h.check(d.HP == 200 && pending(d).equals("null") && d.cores() == 0 && !d.properties.contains(Char.Property.ELECTRIC),
					"跨回已过的阈值不重复召唤，恰好半血不转阶段");
			hit(d, 1);
			h.require(d.HP == 199 && pending(d).equals("PHASE") && d.cores() == 0
					&& !d.properties.contains(Char.Property.ELECTRIC), "低于半血才开始第二次蓄力");
		});
		advance(h, 1);
		finishPhase(h);
		h.world("半血阶段结算", () -> {
			CaveDragon d = dragon();
			h.require(d.cores() == 3 && d.properties.contains(Char.Property.ELECTRIC)
					&& !d.properties.contains(Char.Property.ICY), "第二次释放仅增加三核和电属性");
			for (int i = 0; i < 3 && d.HP > 100; i++) hit(d, Math.min(50, d.HP - 100));
			h.check(d.HP == 100 && pending(d).equals("null") && d.cores() == 3
					&& !d.properties.contains(Char.Property.ICY), "恰好四分之一仍不转阶段");
			hit(d, 1);
			h.require(d.HP == 99 && pending(d).equals("PHASE") && d.cores() == 3
					&& !d.properties.contains(Char.Property.ICY), "低于四分之一才开始第三次蓄力");
		});
		advance(h, 1);
		finishPhase(h);
		h.check(h.get(() -> dragon().cores() == 7 && dragon().properties.contains(Char.Property.ICY)),
				"第三次释放再增四核和冰霜属性");
		h.saveAndReload();
		h.world("击破剩余龙核", () -> {
			h.check(dragon().cores() == 7 && pending(dragon()).equals("null") && dragon().properties.contains(Char.Property.ICY),
					"末阶段读档不重复施放转阶段技能");
			for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) if (m instanceof DragonCore) DragonLimits.breakCore((DragonCore)m);
			h.check(dragon().cores() == 0 && items(DragonOrb.class) == loose + 4, "读档和再次召唤均不刷新掉落上限");
			CaveDragon d = dragon();
			for (int i = 0; i < 3 && d.HP > 99; i++) hit(d, Math.min(50, d.HP - 99));
			h.require(d.HP == 99, "消去末阶段蓄力期间的回复");
		});
		advance(h, 1);
		h.check(h.get(() -> dragon().HP == 99), "没有龙核后停止回复");
		int death = h.get(() -> dragon().pos);
		h.world("击败巨龙", () -> {
			Dungeon.level.drop(new Gold(1), death);
			hit(dragon(), 1000);
			h.check(!Dungeon.level.locked && Dungeon.level.map[Dungeon.level.exit()] == Terrain.EXIT
					&& Dungeon.level.map[Dungeon.level.entrance()] == Terrain.ENTRANCE, "恢复出入口");
			h.check(items(MetalShard.class) >= 2 && items(MetalShard.class) <= 4 && items(DragonOrb.class) >= loose + 5
					&& items(DragonOrb.class) <= loose + 7, "宝箱另给2至4碎片和1至3颗宝珠");
			h.check(Dungeon.level.heaps.get(death).type == Heap.Type.HEAP, "已有物品不封入宝箱");
		});
		int total = h.get(() -> items(DragonOrb.class));
		h.saveAndReload();
		h.world("读档后开箱", () -> {
			Heap chest = Dungeon.level.heaps.valueList().stream().filter(heap -> heap.type == Heap.Type.CHEST
					&& heap.items.stream().anyMatch(i -> i instanceof MetalShard)).findFirst().orElse(null);
			h.require(chest != null && chest.items.size() == 2 && chest.items.stream().anyMatch(i -> i instanceof DragonOrb),
					"两类奖励同箱保存");
			chest.open(Dungeon.hero);
			h.check(chest.type == Heap.Type.HEAP && chest.items.size() >= 2, "开箱后可拾取奖励");
		});
		h.check(h.get(() -> !Dungeon.level.locked && Dungeon.level.map[Dungeon.level.exit()] == Terrain.EXIT
				&& items(DragonOrb.class) == total && Dungeon.level.mobs.isEmpty()), "重载不重新生成首领和宝珠");
	}
}
