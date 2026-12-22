package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.BigSnake_Zikk;
import rpdtest.H;
import rpdtest.Scenario;

public class ZikkExperience implements Scenario {
	public String describe() { return "大蛇兹克与黏咕的经验一致，兼容已生成旧档和特殊上限"; }

	private static void defeat(H h, BigSnake_Zikk snake, int level, int reward) {
		h.world(level + "级英雄击败大蛇", () -> {
			Hero hero = Dungeon.hero;
			hero.lvl = level;
			hero.exp = 0;
			snake.die(hero);
			h.check(hero.lvl == level && hero.exp == reward, level + "级实际获得 " + hero.exp + " 经验");
		});
		h.frames(4);
	}

	public void run(H h) {
		Arena.start(h);
		BigSnake_Zikk old = h.spawn(new BigSnake_Zikk(), Arena.c(13, 10));
		BigSnake_Zikk special = h.spawn(new BigSnake_Zikk(), Arena.c(15, 10));
		int oldId = h.get(old::id);
		int specialId = h.get(special::id);
		h.world("模拟旧档", () -> {
			Goo goo = new Goo();
			h.check(old.EXP == goo.EXP && old.maxLvl == goo.maxLvl && old.EXP == 10 && old.maxLvl == 29,
					"新生成大蛇经验、等级上限与黏咕相同");
			old.maxLvl = 5;
			special.maxLvl = 0;
			old.state = old.SLEEPING;
			special.state = special.SLEEPING;
		});
		h.saveAndReload();
		BigSnake_Zikk restored = h.get(() -> (BigSnake_Zikk) Actor.findById(oldId));
		h.check(h.get(() -> restored.maxLvl == 29 && restored.EXP == 10), "已生成旧档的默认上限迁移");
		h.check(h.get(() -> ((BigSnake_Zikk) Actor.findById(specialId)).maxLvl == 0), "特殊零上限仍保留");
		defeat(h, restored, 6, 10);
		defeat(h, h.spawn(new BigSnake_Zikk(), Arena.c(11, 12)), 29, 10);
		defeat(h, h.spawn(new BigSnake_Zikk(), Arena.c(11, 13)), 30, 0);
	}
}
