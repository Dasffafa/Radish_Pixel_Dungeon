package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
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
import com.shatteredpixel.shatteredpixeldungeon.items.quest.MetalShard;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.AquaBlast;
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
			h.check(items(DragonOrb.class) == 1 && items(StoneOfClairvoyance.class) == 1
					&& items(AquaBlast.class) == 8, "入口的宝珠、明示符石与8颗水爆");
			h.require(dragon().cores() == 8 && dragon().isDormant() && l.openSpace[dragon().pos], "中心有一条休眠巨龙和八枚龙核");
			for (Mob mob : l.mobs) if (mob instanceof DragonCore) {
				h.check(l.passable[mob.pos] && mob.HP == 100 && mob.buff(Doom.class) != null, "龙核位置和定命 " + mob.pos);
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
		h.use(orb, DragonOrb.AC_USE);
		h.check(h.get(() -> Dungeon.hero.belongings.contains(orb) && !Dungeon.level.locked), "误用不消耗宝珠");
		int center = h.get(() -> dragon().pos);
		move(h, center+2);
		h.examine(center);
		h.screenshot("dragon-sleep");
		h.closeWindows();
		advance(h, 1);
		h.check(h.get(() -> Dungeon.level.locked && BossHealthBar.isAssigned(dragon())
				&& pending(dragon()).equals("AWAKEN")), "接近巨龙触发开战");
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
		h.use(h.get(() -> Dungeon.hero.belongings.getItem(DragonOrb.class)), DragonOrb.AC_USE);
		h.frames(5);
		h.check(h.get(() -> Dungeon.hero.belongings.getItem(DragonOrb.class) == null && marks() == 0 && pending(dragon()).equals("null")
				&& dragon().baseEvasion() == 0 && dragon().buff(CaveDragon.Drained.class) != null), "宝珠打断、消耗并降低攻防闪避");
		h.world("破坏一枚龙核并攻击巨龙", () -> {
			hit(find(DragonCore.class), 80);
			h.check(dragon().cores() == 7, "定命放大伤害");
			hit(dragon(), 102);
			h.check(dragon().HP == 298 && dragon().buff(CaveDragon.Stunned.class) != null, "首个阶段强制麻痹");
		});
		int lost = h.get(() -> Reflect.get(dragon(), "lost"));
		h.check(Integer.bitCount(lost) == 1, "失去一种元素属性");
		h.saveAndReload();
		h.world("重载虚弱和麻痹", () -> {
			h.check((int)Reflect.get(dragon(), "lost") == lost && dragon().cores() == 7, "保留属性与龙核数量");
			h.check(dragon().baseEvasion() == 0 && dragon().paralysed > 0, "保留虚弱与麻痹");
		});
		advance(h, 1);
		h.check(h.get(() -> dragon().HP == 319), "七核回复21血，实测 " + h.get(() -> dragon().HP));
		h.world("击破剩余龙核", () -> {
			for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) if (m instanceof DragonCore) hit(m, 200);
			hit(dragon(), 230);
			h.check(dragon().cores() == 0 && Integer.bitCount((int)Reflect.get(dragon(), "lost")) == 3, "跨阶段不重复移除属性");
		});
		advance(h, 1);
		h.check(h.get(() -> dragon().HP == 89), "没有龙核后停止回复");
		h.world("击败巨龙", () -> {
			hit(dragon(), 1000);
			h.check(!Dungeon.level.locked && Dungeon.level.map[Dungeon.level.exit()] == Terrain.EXIT
					&& Dungeon.level.map[Dungeon.level.entrance()] == Terrain.ENTRANCE, "恢复出入口");
			h.check(items(MetalShard.class) >= 2, "矿区首领掉落");
		});
		h.saveAndReload();
		h.check(h.get(() -> !Dungeon.level.locked && Dungeon.level.map[Dungeon.level.exit()] == Terrain.EXIT
				&& items(DragonOrb.class) == 0 && Dungeon.level.mobs.isEmpty()), "重载不重新生成首领和宝珠");
	}
}
