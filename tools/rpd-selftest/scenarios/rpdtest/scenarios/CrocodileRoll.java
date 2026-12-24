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
		h.setTerrain(p, Terrain.WATER);
		h.world("入水与半血", () -> {
			SewerCrocodile c = croc();
			h.check(c.baseStats()[0].equals("3-9") && c.baseStats()[1].equals("2-5") && c.speed() == 1.25f, "水地攻击、护甲和速度");
			for (int i=0;i<30;i++) {
				int damage=c.damageRoll(), armor=c.drRoll();
				h.check(damage >= 3 && damage <= 9 && armor >= 2 && armor <= 5, "水中掷点 " + damage + "/" + armor);
			}
			c.state = c.HUNTING;
			hit(c, 59);
			h.check(!(boolean)Reflect.get(c,"frenzy") && !((boolean)Reflect.call(c,"canAttack",new Class[]{Char.class},Dungeon.hero)), "未到阈值不跨格");
			hit(c,1);
			h.check(Dungeon.level.locked && BossHealthBar.isAssigned(c) && (boolean)Reflect.get(c,"frenzy"), "正好半血触发死亡翻滚");
		});
		h.examine(p);
		h.screenshot("croc-water");
		h.closeWindows();
		h.setTerrain(p+step, Terrain.WALL);
		h.check(h.get(() -> !(boolean)Reflect.call(croc(),"canAttack",new Class[]{Char.class},Dungeon.hero)), "不能穿墙翻滚");
		h.setTerrain(p+step, Terrain.CHASM);
		h.check(h.get(() -> !(boolean)Reflect.call(croc(),"canAttack",new Class[]{Char.class},Dungeon.hero)), "不能跨越深渊");
		h.setTerrain(p+step, Terrain.EMPTY);
		h.saveAndReload();
		h.frames(18);
		h.check(h.get(() -> BossHealthBar.isAssigned(croc()) && (boolean)Reflect.get(croc(),"frenzy")), "重载后保留狂暴和血条");
		advance(h,1);
		h.world("验证一次实际翻滚", () -> {
			SewerCrocodile c = croc();
			h.check(c.pos == p + 3 * step && c.speed() == 1f, "一回合内落在目标身旁，离水恢复速度");
			h.check(c.sprite.angle == 0 && c.sprite.angularSpeed == 0, "动画角度归零");
			Bleeding b = Dungeon.hero.buff(Bleeding.class);
			h.check(b != null && b.level() > 0 && b.level() <= 2 && Reflect.get(b,"source") == SewerCrocodile.class, "流血强度和死因");
		});
		h.screenshot("roll");
		advance(h,1);
		h.world("重复行动和奖励", () -> {
			h.check(Dungeon.hero.HP < 1000 && croc().pos == p + 3*step, "贴身翻滚正常交还行动");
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
