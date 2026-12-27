package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Dazzling;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RunicBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class DazzlingSight implements Scenario {
	@Override public String describe() { return "读档后立即用炫目投石命中，只致盲能看到命中格的角色"; }

	private float blind(Char ch) {
		Blindness effect = ch.buff(Blindness.class);
		return effect == null ? 0 : effect.cooldown();
	}

	@Override public void run(H h) {
		Arena.start(h);
		int hit = Arena.c(13, 10), open = Arena.c(13, 13), blocked = Arena.c(13, 7);
		Arena.dummy(h, hit);
		Arena.dummy(h, open);
		Arena.dummy(h, blocked);
		h.setTerrain(Arena.c(13, 8), Terrain.WALL);
		h.saveAndReload();
		h.world("怪物首次行动前用炫目投石命中", () -> {
			Char target = Actor.findChar(hit), witness = Actor.findChar(open), hidden = Actor.findChar(blocked);
			h.require(target != null && witness != null && hidden != null, "三只老鼠都已读回");
			ThrowingStone stone = new ThrowingStone();
			stone.enchant(new Dazzling());
			// 固定命中和诅咒触发概率，保留投武及炫目的实际结算。
			Reflect.set(Dungeon.hero, "attackSkill", Char.INFINITE_ACCURACY);
			Buff.affect(Dungeon.hero, RunicBlade.RunicSlashTracker.class).boost = 10f;
			h.require(Dungeon.hero.shoot(target, stone), "投石命中");
			h.require(blind(Dungeon.hero) == Blindness.DURATION, "炫目确实触发，攻击者失明十回合");
			h.check(blind(target) == Blindness.DURATION / 2, "命中目标失明五回合，实际 " + blind(target));
			h.check(blind(witness) == Blindness.DURATION / 2, "看见命中格的旁观者失明五回合，实际 " + blind(witness));
			h.check(blind(hidden) == 0, "同距墙后的旁观者不失明");
		});
	}
}
