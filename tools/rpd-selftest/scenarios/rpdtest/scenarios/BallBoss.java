package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BreakBallEntity;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.custom.breakball.BreakBallBallistics;
import com.shatteredpixel.shatteredpixeldungeon.custom.breakball.BreakBallFlight;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BreakBall;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.find;

public class BallBoss implements Scenario {
	public String describe() {
		return "破坏球撞击触发首领转阶段，天狗换场保留未破损的球";
	}

	private static void launch(H h, Mob boss, int hp, float gain) {
		h.world("首领停在阶段边界前", () -> {
			if (boss instanceof DwarfKing) {
				int p = boss.pos + Dungeon.level.width();
				h.require(Dungeon.level.passable[p] && Actor.findChar(p) == null, "王座前有空地");
				boss.pos = p;
				boss.sprite.place(p);
			}
			boss.HP = hp + 1;
			Actor.delayChar(boss, 10);
			Reflect.set(Dungeon.hero.buff(LockedFloor.class), "left", 8f);
		});
		int cell = h.get(() -> {
			for (int delta : new int[]{-1, 1, Dungeon.level.width(), -Dungeon.level.width()}) {
				int p = boss.pos + delta;
				if (Dungeon.level.passable[p] && Actor.findChar(p) == null) return p;
			}
			return -1;
		});
		h.require(cell >= 0, "首领旁有发射位置");
		BreakBallEntity ball = h.spawn(new BreakBallEntity(new BreakBall()), cell);
		h.input("沿直线击中首领", () -> {
			int w = Dungeon.level.width();
			BreakBallBallistics.Result path = BreakBallBallistics.computeStraight(
					cell % w, cell / w, boss.pos % w - cell % w, boss.pos / w - cell / w,
					0.5f, 15, ball.mass(), BreakBallFlight.solidTest());
			h.require(Actor.findChar(boss.pos) == boss && !Dungeon.level.solid[boss.pos], "首领站在可碰撞的地面上");
			h.require(Actor.findChar(cell) == ball && path.distance > 1, "球能越过相邻的首领");
			ball.consumeDurability();
			Actor.add(new BreakBallFlight(ball, path, ball.ballRadius()));
			Dungeon.hero.spendAndNext(1f);
		});
		h.waitReady();
		h.world("碰撞已结算", () -> {
			float left = Reflect.get(Dungeon.hero.buff(LockedFloor.class), "left");
			h.check(!BreakBallFlight.isFlying() && boss.HP == hp, boss.name() + " 碰撞后剩余 " + boss.HP);
			h.check(Math.abs(left - (7 + gain)) < 0.001f, "背水一战剩余 " + left);
		});
	}

	private static void prison(H h) {
		h.gotoLevel(12, PrisonBossLevel.class);
		h.placeHero(h.get(() -> 10 + 29 * Dungeon.level.width()));
		h.world("进牢房", () -> ((PrisonBossLevel) Dungeon.level).progress());
		launch(h, h.get(() -> find(Tengu.class)), 100, 1);
		float left = h.get(() -> {
			PrisonBossLevel level = (PrisonBossLevel) Dungeon.level;
			h.require(level.state() == PrisonBossLevel.State.FIGHT_PAUSE, "天狗进入中场");
			BreakBallEntity ball = BreakBall.findEntity();
			h.require(ball != null, "破坏球仍在牢房");
			return ball.getSourceItem().durabilityLeft();
		});
		h.saveAndReload();
		h.placeHero(h.get(() -> 10 + 4 * Dungeon.level.width()));
		h.world("进入二阶段时清点破坏球", () -> {
			PrisonBossLevel level = (PrisonBossLevel) Dungeon.level;
			BreakBall worn = new BreakBall();
			Reflect.set(worn, "durability", 1f);
			BreakBallEntity broken = new BreakBallEntity(worn);
			broken.pos = 10 + 26 * level.width();
			GameScene.add(broken);
			broken.consumeDurability();
			h.require(broken.isBrokenAfterFlight(), "另一颗球已经耗尽耐久");
			h.check(level.getItemsToPreserveFromSealedResurrect().stream()
					.filter(BreakBall.class::isInstance).count() == 1, "清场前复活也仅保留完好的球");
			level.progress();
			h.check(BreakBall.findEntity() == null && level.getItemsToPreserveFromSealedResurrect().stream()
					.filter(BreakBall.class::isInstance).count() == 1, "只暂存没碎的球，复活时也可取回");
		});
		h.saveAndReload();
		h.world("战后取回", () -> {
			((PrisonBossLevel) Dungeon.level).progress();
			h.check(RegionBossSupport.items(BreakBall.class) == 1, "转场和读档后只返还一球");
			for (Heap heap : Dungeon.level.heaps.valueList()) {
				for (Item item : heap.items) if (item instanceof BreakBall) {
					h.check(((BreakBall) item).durabilityLeft() == left, "保留发射后耐久");
				}
			}
		});
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "BALLBOSS");
		h.setHeroHP(500, 500);
		h.gotoLevel(18, CavesBossLevel.class);
		h.world("封闭洞穴", () -> Dungeon.level.seal());
		DM300 machine = h.get(() -> find(DM300.class));
		launch(h, machine, 200, 1);
		h.check(h.get(machine::isSupercharged), "矿机已充能");
		h.check(h.get(() -> Dungeon.level.getItemsToPreserveFromSealedResurrect().stream()
				.filter(BreakBall.class::isInstance).count() == 1), "封门层复活时保留仍在地上的球");
		h.gotoLevel(24, CityBossLevel.class);
		h.world("封闭王座", () -> Dungeon.level.seal());
		DwarfKing king = h.get(() -> find(DwarfKing.class));
		launch(h, king, 50, 1f / 3f);
		h.check(h.get(() -> king.shielding() == 300), "国王计数盾完整");
		prison(h);
	}
}
