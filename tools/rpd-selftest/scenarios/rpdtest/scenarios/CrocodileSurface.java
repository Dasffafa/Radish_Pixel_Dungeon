package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.CrocodileDive.*;
import static rpdtest.scenarios.CrocodileOpening.occurrences;
import static rpdtest.scenarios.RegionBossSupport.*;

public class CrocodileSurface implements Scenario {

	public String describe() { return "下潜水线、出水后挥击、掘坑时序与视野外警示"; }

	private boolean halfway(SewerCrocodile boss) {
		int rows = Reflect.get(boss.sprite, "coveredRows");
		return rows >= 3 && rows <= 5;
	}

	@Override
	public void run(H h) {
		int step = pool(h);
		SewerCrocodile boss = h.get(() -> find(SewerCrocodile.class));
		int start = boss.pos;
		int door = start + 3 * step;
		h.world("远攻后立即轮到鳄鱼潜水", () -> {
			Level.set(start, Terrain.WATER);
			Level.set(door, Terrain.OPEN_DOOR);
			Level.set(Dungeon.hero.pos, Terrain.EMPTY);
			GameScene.updateMap();
			boss.time = Actor.now();
		});
		h.require(h.get(() -> Dungeon.level.heroFOV[start]), "开门后可以看到潜水点");
		h.timeScale(.2f);
		h.input("远攻后潜水", () -> {
			hit(boss, 1);
			Dungeon.hero.spendAndNext(1);
		});
		h.require(h.waitUntil(() -> hidden() && halfway(boss), 150), "能看到一半身体潜入水下");
		h.check(h.get(() -> boss.sprite.visible && boss.sprite.isMoving && occurrences("dive") == 1),
				"可见潜水第一回合即有提示");
		h.screenshot("dive");
		h.waitReady();
		h.check(h.get(() -> hidden() && Dungeon.level.map[door] == Terrain.OPEN_DOOR),
				"远攻后英雄再次可以操作时，鳄鱼尚未掘坑");
		h.input("在陆地多等一回合", () -> Dungeon.hero.spendAndNext(1));
		h.require(h.waitUntil(() -> !hidden() && halfway(boss), 300), "从另一格逐行出水");
		h.check(h.get(() -> boss.pos == door - step && boss.inWater() && !boss.sprite.isMoving && Dungeon.level.map[door] == Terrain.OPEN_DOOR),
				"坑位空着时也从水里出现，动画中未挖坑");
		h.screenshot("rise");
		h.require(h.waitUntil(() -> Reflect.get(boss.sprite, "curAnim") == Reflect.get(boss.sprite, "attack"), 240),
				"出水之后才开始攻击动画");
		h.check(h.get(() -> Dungeon.level.map[door] == Terrain.OPEN_DOOR
				&& Reflect.<Integer>get(boss.sprite, "coveredRows") == 0), "攻击中普通门仍在，水线已完全展开");
		h.screenshot("swing");
		h.waitReady();
		h.check(h.get(() -> Dungeon.level.water[door] && Actor.findChar(door - step) == boss && Dungeon.hero.HP == 1000),
				"攻击结束才变水，未额外咬人");
		h.screenshot("hole");
		h.timeScale(4f);
		h.world("移除旧战斗", () -> hit(boss, 500));

		int dir = resetPool(h);
		SewerCrocodile other = h.get(() -> find(SewerCrocodile.class));
		h.world("英雄看不见入水点", () -> {
			Buff.prolong(Dungeon.hero, Blindness.class, 10);
			Dungeon.observe();
			h.require(!Dungeon.level.heroFOV[other.pos + dir], "潜水点不在视野里");
			other.move(other.pos + dir, false);
		});
		h.frames(6);
		h.check(h.get(() -> hidden() && !other.sprite.visible && occurrences("unseen") == 0), "视野外此时没有提示或水花");
		advance(h, 1);
		h.check(h.get(() -> occurrences("unseen") == 1 && hidden()), "晚一回合普通提示，不拦首次操作");
		advance(h, 1);
		h.check(h.get(() -> occurrences("last_turn") == 1 && hidden()), "出水前一回合提示");
		advance(h, 1);
		h.check(h.get(() -> !hidden() && Dungeon.hero.rooted && Dungeon.hero.HP < 1000), "视野外潜水也能结束并伏击");
	}
}
