package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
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
		h.world("攻击巨龙", () -> hit(dragon(), 1));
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
		h.world("严格低于阶段阈值才增加属性和龙核", () -> {
			CaveDragon d = dragon();
			hit(d, d.HP - 300);
			h.check(d.HP == 300 && d.cores() == 8 && d.properties.contains(Char.Property.FIERY)
					&& !d.properties.contains(Char.Property.ACIDIC), "恰好四分之三仍仅有火属性");
			hit(d, 1);
			h.check(d.HP == 299 && d.buff(CaveDragon.Stunned.class).cooldown() == 2f
					&& d.properties.contains(Char.Property.ACIDIC) && d.cores() == 9, "首次转阶段唤出一核并麻痹两回合");
		});
		h.saveAndReload();
		h.world("重载虚弱和麻痹", () -> {
			CaveDragon d = dragon();
			h.check(d.properties.contains(Char.Property.ACIDIC) && d.cores() == 9 && d.paralysed > 0
					&& d.baseEvasion() == 0, "保留属性、龙核、虚弱与麻痹，不重复召唤");
		});
		advance(h, 1);
		h.check(h.get(() -> dragon().HP == 326), "九颗龙核回复27点生命，实测 " + h.get(() -> dragon().HP));
		h.world("跨阶段不重复召唤", () -> {
			CaveDragon d = dragon();
			for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) if (m instanceof DragonCore) hit(m, 200);
			h.check(d.cores() == 0 && items(DragonOrb.class) == 4, "九核摧毁也只掉四颗宝珠");
			hit(d, d.HP - 100);
			h.check(d.cores() == 2 && d.properties.contains(Char.Property.ELECTRIC)
					&& !d.properties.contains(Char.Property.ICY), "跨回已过的阈值只增加两颗新核");
			hit(d, 1);
			h.check(d.cores() == 5 && d.properties.contains(Char.Property.ICY), "低于四分之一再增三核和冰霜属性");
		});
		h.saveAndReload();
		h.world("击破剩余龙核", () -> {
			for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) if (m instanceof DragonCore) hit(m, 200);
			h.check(dragon().cores() == 0 && items(DragonOrb.class) == 4, "读档和再次召唤均不刷新掉落上限");
		});
		advance(h, 1);
		h.check(h.get(() -> dragon().HP == 99), "没有龙核后停止回复");
		h.world("击败巨龙", () -> {
			hit(dragon(), 1000);
			h.check(!Dungeon.level.locked && Dungeon.level.map[Dungeon.level.exit()] == Terrain.EXIT
					&& Dungeon.level.map[Dungeon.level.entrance()] == Terrain.ENTRANCE, "恢复出入口");
			h.check(items(MetalShard.class) >= 2, "矿区首领掉落");
		});
		h.saveAndReload();
		h.check(h.get(() -> !Dungeon.level.locked && Dungeon.level.map[Dungeon.level.exit()] == Terrain.EXIT
				&& items(DragonOrb.class) == 4 && Dungeon.level.mobs.isEmpty()), "重载不重新生成首领和宝珠");
	}
}
