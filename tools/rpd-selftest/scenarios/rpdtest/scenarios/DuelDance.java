package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Senbon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingClub;
import rpdtest.H;
import rpdtest.Scenario;

public class DuelDance implements Scenario {
	public String describe() { return "决斗之舞双向交替，等待、连续投掷和千本"; }

	private void time(H h, float expected, Runnable action, String label) {
		float start = h.get(() -> Dungeon.hero.time);
		action.run();
		float used = h.get(() -> Dungeon.hero.time) - start;
		h.check(Math.abs(used - expected) < 0.001f, label + " 耗时 " + used + "，预期 " + expected);
	}

	public void run(H h) {
		Arena.start(h);
		int cell = Arena.c(13, 10);
		Arena.dummy(h, cell);
		Hero hero = h.get(() -> Dungeon.hero);
		WandOfMagicMissile wand = h.give(new WandOfMagicMissile());
		ThrowingClub club = h.give(new ThrowingClub());
		Senbon needles = h.give(new Senbon());
		h.world("一级决斗之舞", () -> {
			hero.STR = 20;
			club.quantity(8);
			wand.level(4);
			wand.curCharges = wand.maxCharges;
			hero.talents.get(1).put(Talent.DUEL_DANCE, 1);
		});
		time(h, 1f, () -> h.throwAt(club, cell), "首投");
		h.check(h.get(() -> hero.buff(Talent.DuelDanceWandTracker.class) != null), "投掷后获得施法加速");
		time(h, 0.67f, () -> h.zap(wand, cell), "接法杖");
		h.world("只查询耗时", () -> {
			h.check(Math.abs(club.castDelay(hero, cell) - 0.67f) < 0.001f, "预估投掷耗时");
			h.check(hero.buff(Talent.DuelDanceMissileTracker.class) != null, "预估不消耗投掷加速");
		});
		time(h, 0.67f, () -> h.throwAt(club, cell), "接投武");
		time(h, 1f, () -> h.throwAt(club, cell), "连续投掷");
		h.rest(1);
		h.check(h.get(() -> hero.buff(Talent.DuelDanceWandTracker.class) == null), "等待后加速失效");
		h.world("二级决斗之舞", () -> hero.talents.get(1).put(Talent.DUEL_DANCE, 2));
		time(h, 1f, () -> h.zap(wand, cell), "等待后施法");
		time(h, 0.5f, () -> h.throwAt(needles, cell), "整束千本");
		time(h, 0.5f, () -> h.zap(wand, cell), "千本接法杖");
		time(h, 1f, () -> h.zap(wand, cell), "连续施法");
		h.rest(1);
		time(h, 1f, () -> h.throwAt(club, cell), "等待后投掷");
	}
}
