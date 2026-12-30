package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual.Cast;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual.Skill;
import rpdtest.H;
import rpdtest.Scenario;

/** 第一招打穿的掩体不能再挡第二招。检查读档、预警、结算使用同一顺序。 */
public class TrollCover implements Scenario {
	public String describe() { return "同回合光束与飞拳消耗掩体的顺序和预警一致"; }

	private void verify(H h) {
		TrollGodLevel a = TrollArena.arena();
		h.require(TrollArena.pending().size() == 2, "两个预警仍在");
		Cast beam = TrollArena.pending().get(0), fist = TrollArena.pending().get(1);
		h.check(!TrollRitual.area(a, beam).contains(Dungeon.hero.pos), "第一道光束停在书架");
		h.check(TrollRitual.area(a, fist).contains(Dungeon.hero.pos), "第二道飞拳标明掩体后方有危险");
		h.check(a.map[TrollArena.c(10,8)] == Terrain.BOOKSHELF, "预演不提前拆书架");
	}

	@Override
	public void run(H h) {
		TrollArena.start(h);
		h.placeHero(TrollArena.c(10,12));
		h.world("同时朝下预警", () -> {
			TrollArena.hold();
			TrollArena.clock().time = Actor.now();
			TrollArena.beam(TrollGodLevel.WIDTH);
			Cast fist = TrollArena.prepare(1, Skill.PUNCH);
			fist.step = TrollGodLevel.WIDTH;
			for (int i = 0; i < 5; i++) fist.targets[i] = TrollArena.c(8+i,1);
			for (int y = 7; y <= 9; y++) h.require(TrollArena.arena().placeShelf(TrollArena.c(10,y)), "放置书架 " + y);
			verify(h);
		});
		h.frames(5);
		h.saveAndReload();
		h.frames(5);
		h.screenshot("combined");
		h.world("复原掩体与顺序", () -> verify(h));
		h.rest(1);
		h.world("最后一回合预警", () -> verify(h));
		h.rest(1);
		h.check(h.get(() -> Dungeon.hero.pos == TrollArena.c(10,15) && Dungeon.hero.buff(Degrade.class) == null
				&& Dungeon.hero.HP < Dungeon.hero.HT && TrollArena.arena().map[TrollArena.c(10,8)] == Terrain.EMPTY),
				"光束拆墙未命中，飞拳命中且击退");
	}
}
