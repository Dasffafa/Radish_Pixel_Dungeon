package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.CrocodileDive.*;
import static rpdtest.scenarios.RegionBossSupport.*;

public class CrocodileDistance implements Scenario {

	public String describe() { return "同速贴身沿直线穿水，四格脱身，五格被伏击"; }

	private void cross(H h, int length, int step) {
		SewerCrocodile boss = h.get(() -> find(SewerCrocodile.class));
		int bank = boss.pos + step;
		h.world("开出贴身直道", () -> {
			int w = Dungeon.level.width();
			for (int i = -1; i <= length+1; i++) {
				int at = bank + step*i;
				h.require(Dungeon.level.insideMap(at), "直道在地图内");
				Level.set(at, i > 0 && i <= length ? Terrain.WATER : Terrain.EMPTY);
				Level.set(at-w, Terrain.WALL);
				Level.set(at+w, Terrain.WALL);
			}
			GameScene.updateMap();
			h.require(boss.speed() == 1 && Dungeon.hero.speed() == 1, "双方同速");
		});
		move(h, bank);
		for (int i = 1; i <= 5; i++) {
			int at = bank + step*i;
			h.tap(at);
			h.require(h.heroPos() == at, "第" + i + "步没有被挡住");
			h.note(length + "格，第" + i + "步，英雄" + at + " 鳄鱼" + boss.pos + " 潜伏" + h.get(CrocodileDive::hidden));
			if (i == 1) h.check(h.get(() -> !hidden() && boss.pos == bank), "踏入水域时鳄鱼紧随其后");
			if (i > 1 && i < 5) h.check(h.get(() -> hidden() && BossHealthBar.isAssigned(boss)
					&& Dungeon.hero.HP == 1000 && !Dungeon.hero.rooted), "入水追击，无提前伤害");
		}
		h.world("第五步", () -> {
			h.require(!hidden() && Actor.findChar(boss.pos) == boss, "出水且重新占格");
			h.check(Dungeon.level.adjacent(boss.pos, Dungeon.hero.pos), "出现于紧邻目标的格子");
			if (length == 4) {
				h.check(Dungeon.hero.HP == 1000 && !Dungeon.hero.rooted, "四格水走上岸能躲过伏击");
				h.check(Dungeon.level.water[Dungeon.hero.pos], "退一格后挖出新水坑");
			} else {
				h.check(Dungeon.hero.HP < 1000 && Dungeon.hero.buff(Roots.class) != null, "五格水第五步被咬住");
				h.check(!Statistics.qualifiedForBossChallengeBadge,
						"咬住英雄时取消挑战徽章");
			}
		});
		h.screenshot("cross-" + length);
		if (length == 5) {
			advance(h, 1);
			h.check(h.get(() -> Reflect.<Integer>get(boss, "diveCooldown") == 3 && !hidden()), "缠绕期间冷却暂停");
		}
	}

	public void run(H h) {
		cross(h, 4, pool(h));
		h.world("结束第一场", () -> hit(find(SewerCrocodile.class), 500));
		cross(h, 5, resetPool(h));
	}
}
