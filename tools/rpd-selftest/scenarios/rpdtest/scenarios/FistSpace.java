package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogFist;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class FistSpace implements Scenario {
	@Override public String describe() { return "古神召唤优先级与完全堵塞后的延期出场"; }

	private static int center() { return Dungeon.level.exit() + Dungeon.level.width(); }
	private static YogDzewa eye() { return find(YogDzewa.class); }
	private static int waiting() {
		List<YogFist> waiting = Reflect.get(eye(), "waitingFists");
		return waiting.size();
	}

	private void open(H h, boolean challenge) {
		h.world("设置挑战", () -> {
			if (challenge) Dungeon.challenges |= Challenges.STRONGER_BOSSES;
			else Dungeon.challenges &= ~Challenges.STRONGER_BOSSES;
		});
		h.gotoLevel(30, HallsBossLevel.class);
		h.world("唤醒古神", () -> {
			if (!Dungeon.level.locked) Dungeon.level.seal();
			eye().notice();
			h.require((int)Reflect.get(eye(), "phase") == 1, "战斗开始");
		});
	}

	@Override public void run(H h) {
		Arena.start(h);
		open(h, false);
		Sheep sheep = h.spawn(new Sheep(), h.get(FistSpace::center));
		h.world("普通", () -> {
			eye().damage(DamageInfo.trueDamage(301, Dungeon.hero));
			h.check(Actor.findChar(center()) instanceof YogFist && !sheep.isAlive(), "普通优先中格并清除绵羊");
		});
		open(h, true);
		h.world("绝命", () -> {
			eye().damage(DamageInfo.trueDamage(301, Dungeon.hero));
			h.check(Actor.findChar(center()-1) instanceof YogFist && Actor.findChar(center()+1) instanceof YogFist
					&& Actor.findChar(center()) == null, "绝命优先左右两格");
		});
		open(h, true);
		h.world("封闭整个出口", () -> {
			for (int d = -1; d <= 1; d++) {
				Level.set(center()+d, Terrain.WALL);
				Level.set(center()+Dungeon.level.width()+d, Terrain.WALL);
			}
			eye().damage(DamageInfo.trueDamage(301, Dungeon.hero));
			h.check(waiting() == 2 && Dungeon.level.mobs.stream().noneMatch(YogFist.class::isInstance), "没有可达空位时保留两只拳头");
			eye().damage(DamageInfo.trueDamage(301, Dungeon.hero));
			h.check(eye().HP == 1700 && eye().isInvulnerable(getClass()), "不能跳过该阶段");
		});
		h.saveAndReload();
		h.world("读档仍堵塞", () -> {
			h.check(waiting() == 2 && eye().isInvulnerable(getClass()), "读档保留待召唤队列");
			eye().timeToNow();
		});
		advance(h, 1);
		h.check(h.get(() -> waiting() == 2), "该回合能正常结束，没有重复累计");
		h.world("腾出空间", () -> {
			for (int d = -1; d <= 1; d++) {
				Level.set(center()+d, Terrain.EMPTY);
				Level.set(center()+Dungeon.level.width()+d, Terrain.EMPTY);
			}
		});
		advance(h, 1);
		h.check(h.get(() -> waiting() == 0 && Actor.findChar(center()-1) instanceof YogFist
				&& Actor.findChar(center()+1) instanceof YogFist), "落点恢复后各出现一次");
	}
}
