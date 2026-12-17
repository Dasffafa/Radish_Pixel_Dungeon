package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfShockBomb;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;

import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_BlastPath implements Scenario {

	@Override
	public String describe() {
		return "震爆和冲击波实际推动英雄后停止自动寻路，未能位移时保持原动作";
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		WandOfShockBomb delayed = h.give(new WandOfShockBomb());
		h.zap(delayed, Arena.c(9, 9));
		int goal = Arena.c(4, 10);
		h.tap(goal);
		h.waitReady();
		h.frames(20);
		h.check(h.heroPos() == Arena.c(9, 12), "预警后点远处移动，震爆法杖在第一步后将英雄推离两格并停下");
		h.check(h.get(() -> Dungeon.hero.curAction == null && Dungeon.hero.lastAction instanceof HeroAction.Move
				&& Dungeon.hero.lastAction.dst == goal), "只有手动继续才能走到原来的目标");
		h.placeHero(Arena.c(10, 10));
		WandOfBlastWave wand = h.give(new WandOfBlastWave());
		int pushed = Arena.c(11, 10);
		HeroAction.Move walk = new HeroAction.Move(Arena.c(17, 10));
		h.input("寻路中受震爆推动", () -> {
			Hero hero = Dungeon.hero;
			hero.curAction = walk;
			Ballistica path = new Ballistica(hero.pos, pushed, Ballistica.MAGIC_BOLT);
			hero.rooted = true;
			WandOfBlastWave.throwChar(hero, path, 1, false, true, wand);
			hero.rooted = false;
			h.check(hero.curAction == walk && hero.pos != pushed, "扎根未位移时不打断路径");
			hero.busy();
			WandOfBlastWave.throwChar(hero, path, 1, false, true, wand);
			hero.spendAndNext(1);
		});
		h.waitReady();
		h.frames(20);
		h.check(h.heroPos() == pushed, "在击退落点等待输入，不走完旧路径");
		h.check(h.get(() -> Dungeon.hero.curAction == null && Dungeon.hero.lastAction == walk),
				"原路径仅可由玩家手动继续");

		HeroAction.Move next = new HeroAction.Move(Arena.c(11, 16));
		h.input("通过冲击波法杖的范围效果推动寻路中的英雄", () -> {
			Hero hero = Dungeon.hero;
			hero.lastAction = null;
			hero.curAction = next;
			hero.busy();
			wand.onZap(new Ballistica(hero.pos, hero.pos - 1, Ballistica.PROJECTILE));
			hero.spendAndNext(1);
		});
		h.waitReady();
		h.frames(20);
		h.check(h.heroPos() == Arena.c(12, 10), "震爆后停在实际落点");
		h.check(h.get(() -> Dungeon.hero.curAction == null && Dungeon.hero.lastAction == next),
				"范围击退只保留这一次的待继续路径");
	}
}
