package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.*;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.SkeletonKey;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.watabou.utils.PathFinder;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import static rpdtest.scenarios.RegionBossSupport.*;

public class CrocodileRoll implements Scenario {
	public String describe() { return "下水道鳄鱼水陆属性、移除翻滚和战利品"; }

	private static SewerCrocodile croc() { return find(SewerCrocodile.class); }

	private static boolean pose(String name) {
		return Reflect.get(croc().sprite, "curAnim") == Reflect.get(croc().sprite, name);
	}

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "SEWERROLL");
		h.setHeroHP(1000, 1000);
		h.gotoLevel(6, SewerBossLevel.Crocodile.class);
		int p = CrocodileDive.arrangeBoss(h);
		int step = h.get(() -> p % Dungeon.level.width() > 6 ? -1 : 1);
		for (int i=0; i<=4; i++) h.setTerrain(p+step*i, Terrain.EMPTY);
		move(h, p+4*step);
		h.world("核对基础能力", () -> {
			SewerCrocodile c = croc();
			// 隔离脚下的单格水，避免天然水道触发反远程潜伏，改变本例的追击路径。
			for (int offset : PathFinder.NEIGHBOURS8) {
				if (Dungeon.level.water[p + offset]) Level.set(p + offset, Terrain.EMPTY);
			}
			h.check(c.HP == 120 && c.baseEvasion() == 8 && c.attackSkill(Dungeon.hero) == 12
					&& c.speed() == 1f && c.attackDelay() == 1f, "初始属性");
			h.check(c.baseStats()[0].equals("2-8") && c.baseStats()[1].equals("1-4"), "陆地数值");
			h.check(c.EXP == 10 && c.maxLvl == 15, "经验与等级上限");
			Reflect.set(Dungeon.hero, "defenseSkill", 0);
			Dungeon.hero.lvl = 12;
			Dungeon.hero.exp = 0;
		});
		h.frames(4);
		h.check(h.get(() -> pose("idle")), "岸上伏地");
		h.screenshot("croc-bank");
		h.setTerrain(p, Terrain.WATER);
		h.frames(4);
		h.check(h.get(() -> pose("afloat")), "原地入水时收起四肢");
		h.screenshot("croc-afloat");
		h.world("受伤不再蓄力翻滚", () -> {
			SewerCrocodile c = croc();
			h.check(c.baseStats()[0].equals("4-11") && c.baseStats()[1].equals("3-7") && c.attackSkill(Dungeon.hero) == 15 && c.baseEvasion() == 10 && c.speed() == 1f, "水地攻击、护甲和速度");
			for (int i=0;i<30;i++) {
				int damage=c.damageRoll(), armor=c.drRoll();
				h.check(damage >= 4 && damage <= 11 && armor >= 3 && armor <= 7, "水中掷点 " + damage + "/" + armor);
			}
			c.state = c.HUNTING;
			hit(c, 61);
			h.check(!CrocodileDive.hidden(), "单格孤水不能拉近距离，不触发被动潜水");
			h.check(Dungeon.level.locked && BossHealthBar.isAssigned(c) && c.speed() == 1f, "受伤不再蓄力或叠加速度");
			h.check(!(boolean)Reflect.call(c,"canAttack",new Class[]{Char.class},Dungeon.hero), "空地不能隔四格攻击");
		});
		h.examine(p);
		h.screenshot("croc-water");
		h.closeWindows();
		h.saveAndReload();
		h.frames(18);
		h.check(h.get(() -> pose("afloat")), "读档保留水面姿态");
		h.check(h.get(() -> BossHealthBar.isAssigned(croc()) && croc().speed() == 1f), "重载后保留血条");
		advance(h,1);
		h.check(h.get(() -> Dungeon.hero.HP == 1000 && croc().pos != p), "受重击后先退避，不扑击");
		for (int i = 0; i < 5 && h.get(() -> Dungeon.hero.HP == 1000); i++) advance(h, 1);
		h.world("普通攻击与奖励", () -> {
			SewerCrocodile c = croc();
			h.check(Dungeon.level.adjacent(c.pos, Dungeon.hero.pos) && Dungeon.hero.HP < 1000, "上岸后正常追击");
			h.check(Dungeon.hero.buff(Bleeding.class) == null && c.speed() == 1, "连续受伤不再翻滚流血");
			hit(c, 100);
			c.die(Dungeon.hero);
			h.check(items(SkeletonKey.class) == 1 && items(GooBlob.class) >= 2 && items(GooBlob.class) <= 4, "钥匙与材料不重复");
			h.check(Dungeon.hero.exp == 10 && !Dungeon.level.locked && Dungeon.level.map[Dungeon.level.entrance()] == Terrain.ENTRANCE, "经验及解锁");
		});
		h.saveAndReload();
		h.check(h.get(() -> !Dungeon.level.locked && items(SkeletonKey.class)==1), "通关重载");
	}
}
