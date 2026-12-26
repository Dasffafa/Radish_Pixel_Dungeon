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
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import static rpdtest.scenarios.RegionBossSupport.*;

public class CrocodileRoll implements Scenario {
	public String describe() { return "下水道鳄鱼水陆属性、翻滚和战利品"; }

	private static SewerCrocodile croc() { return find(SewerCrocodile.class); }

	private static boolean pose(String name) {
		return Reflect.get(croc().sprite, "curAnim") == Reflect.get(croc().sprite, name);
	}

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "SEWERROLL");
		h.setHeroHP(1000, 1000);
		h.gotoLevel(6, SewerBossLevel.Crocodile.class);
		int p = h.get(() -> croc().pos);
		int step = h.get(() -> p % Dungeon.level.width() > 6 ? -1 : 1);
		for (int i=0; i<=4; i++) h.setTerrain(p+step*i, Terrain.EMPTY);
		move(h, p+4*step);
		h.world("核对基础能力", () -> {
			SewerCrocodile c = croc();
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
		h.world("入水与蓄力", () -> {
			SewerCrocodile c = croc();
			h.check(c.baseStats()[0].equals("3-9") && c.baseStats()[1].equals("2-5") && c.speed() == 1.25f, "水地攻击、护甲和速度");
			for (int i=0;i<30;i++) {
				int damage=c.damageRoll(), armor=c.drRoll();
				h.check(damage >= 3 && damage <= 9 && armor >= 2 && armor <= 5, "水中掷点 " + damage + "/" + armor);
			}
			c.state = c.HUNTING;
			hit(c, 29);
			h.check(!c.readyToRoll() && c.speed() == 1.25f, "不足三十点");
			hit(c, 1);
			h.check(c.readyToRoll() && c.speed() == 1.5f, "正好三十点");
			hit(c, 31);
			h.check(Dungeon.level.locked && BossHealthBar.isAssigned(c) && c.speed() == 1.75f, "第二层与水中加速叠加");
			h.check(!(boolean)Reflect.call(c,"canAttack",new Class[]{Char.class},Dungeon.hero), "空地不能隔四格翻滚");
			Reflect.set(Dungeon.hero, "defenseSkill", Char.INFINITE_EVASION);
			h.check(!c.attack(Dungeon.hero) && c.speed() == 1.75f && Dungeon.hero.buff(Bleeding.class) == null, "打空保留层数");
			Reflect.set(Dungeon.hero, "defenseSkill", 0);
		});
		h.examine(p);
		h.screenshot("croc-water");
		h.closeWindows();
		h.saveAndReload();
		h.frames(18);
		h.check(h.get(() -> pose("afloat")), "读档保留水面姿态");
		h.check(h.get(() -> BossHealthBar.isAssigned(croc()) && croc().speed() == 1.75f), "重载后保留蓄力和血条");
		advance(h,1);
		h.check(h.get(() -> croc().readyToRoll() && Dungeon.hero.HP == 1000 && croc().pos != p), "先走近，不扑击");
		for (int i = 0; i < 5 && h.get(() -> croc().readyToRoll()); i++) advance(h, 1);
		h.world("验证实际近身翻滚", () -> {
			SewerCrocodile c = croc();
			h.check(Dungeon.level.adjacent(c.pos, Dungeon.hero.pos) && !c.readyToRoll(), "接近并命中后清层");
			h.check(c.sprite.angle == 0 && c.sprite.angularSpeed == 0, "动画没有竖直旋转");
			Bleeding b = Dungeon.hero.buff(Bleeding.class);
			h.check(b != null && b.level() > 0 && b.level() <= 4 && Reflect.get(b,"source") == SewerCrocodile.class, "流血强度和死因");
			hit(c, 29);
			h.check(c.readyToRoll(), "重载和命中不吞掉上次余量");
			float prior = b.level();
			h.check(c.attack(Dungeon.hero, 1, 0, Char.INFINITE_ACCURACY) && !c.readyToRoll() && b.level() == prior + 2, "已有流血叠加两点");
		});
		h.screenshot("roll");
		advance(h,1);
		h.world("重复行动和奖励", () -> {
			h.check(Dungeon.hero.HP < 1000 && !croc().readyToRoll(), "正常交还行动");
			SewerCrocodile c = croc();
			hit(c, 100);
			c.die(Dungeon.hero);
			h.check(items(SkeletonKey.class) == 1 && items(GooBlob.class) >= 2 && items(GooBlob.class) <= 4, "钥匙与材料不重复");
			h.check(Dungeon.hero.exp == 10 && !Dungeon.level.locked && Dungeon.level.map[Dungeon.level.entrance()] == Terrain.ENTRANCE, "经验及解锁");
		});
		h.saveAndReload();
		h.check(h.get(() -> !Dungeon.level.locked && items(SkeletonKey.class)==1), "通关重载");
	}
}
