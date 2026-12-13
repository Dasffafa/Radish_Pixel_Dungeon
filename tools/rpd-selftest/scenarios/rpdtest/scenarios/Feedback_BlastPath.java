package rpdtest.scenarios;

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
		return "震爆真正推动英雄后停止自动寻路，未能位移时保持原动作";
	}

	@Override
	public void run(H h) {
		Arena.start(h);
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
	}
}
