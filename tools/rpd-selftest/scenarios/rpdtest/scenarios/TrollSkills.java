package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfCorruption;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual.Cast;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual.Skill;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import java.util.ArrayList;
import java.util.Map;

/** 查掩体方向、扫射边界、实际伤害与同一路线上多目标的结算顺序。 */
public class TrollSkills implements Scenario {
	public String describe() { return "飞拳、激光与可破坏掩体"; }

	static Cast lane(Skill skill, int first, int step, int count) {
		Cast cast = new Cast();
		cast.skill = skill;
		cast.slot = skill == Skill.PUNCH ? 1 : 0;
		cast.step = step;
		cast.turns = 1;
		cast.targets = new int[count];
		for (int i = 0; i < count; i++) cast.targets[i] = first + i*(step == 20 ? 1 : 20);
		return cast;
	}

	private static void shelves(H h, TrollGodLevel a) {
		int start = TrollArena.c(1,10);
		int to = TrollArena.c(18,10);
		for (int x : new int[]{2,3,5,6,7,9}) h.require(a.placeShelf(start+x), "横向掩体 " + x);
		Cast right = lane(Skill.PUNCH, start, 1, 1);
		Cast left = lane(Skill.PUNCH, to, -1, 1);
		Cast across = lane(Skill.PUNCH, TrollArena.c(7,1), 20, 1);
		h.check(TrollRitual.area(a, right).size() == 8 && TrollRitual.area(a, left).size() == 13,
				"三连格从两侧来袭都能拦截，不连续的书架不计入厚度");
		h.check(TrollRitual.area(a, across).size() == 15, "对垂直来袭只有一格厚");
		int rev = a.coverRevision();
		Level.set(start+6, Terrain.EMBERS);
		h.check(TrollRitual.area(a, right).size() == 18 && rev != a.coverRevision(), "烧掉中间一格后预警贯穿");
		h.require(a.placeShelf(start+6), "补上中间一格");
		ArrayList<Integer> hit = TrollRitual.line(a, right, start, true);
		h.check(hit.size() == 8 && a.map[start+2] == Terrain.EMPTY && a.map[start+7] == Terrain.EMPTY
				&& a.map[start+9] == Terrain.BOOKSHELF, "沿途和挡下拳头的书架尽碎，背后完好");
		a.breakShelf(start+9);
	}

	@Override
	public void run(H h) {
		TrollArena.start(h);
		h.world("检验横竖来向", () -> {
			TrollArena.hold();
			shelves(h, TrollArena.arena());
		});
		Rat first = Arena.dummy(h, TrollArena.c(6,9));
		Rat second = Arena.dummy(h, TrollArena.c(8,9));
		Rat safe = Arena.dummy(h, TrollArena.c(10,10));
		h.world("同列击退与隔墙保护", () -> {
			TrollGodLevel a = TrollArena.arena();
			for (int i = 0; i < 3; i++) h.require(a.placeShelf(TrollArena.c(6+i,10)), "第三行挡住");
			Cast fist = lane(Skill.PUNCH, TrollArena.c(1,8), 1, 5);
			h.check(TrollRitual.area(a, fist).size() == 80, "五行分别截断");
			TrollArena.release(fist);
			h.check(first.pos == TrollArena.c(17,9) && second.pos == TrollArena.c(18,9),
					"先推靠近边缘的目标，不重叠");
			for (Rat hit : new Rat[]{first, second}) {
				h.check(hit.HP >= 465 && hit.HP <= 475 && hit.buff(Paralysis.class) != null
						&& hit.buff(Paralysis.class).cooldown() == 3, "物理命中一次，麻痹三回合 " + hit.HP);
			}
			h.check(safe.HP == 500 && safe.buff(Paralysis.class) == null && safe.pos == TrollArena.c(10,10),
					"挡下飞拳的那一行不再命中后排");
		});
		h.frames(2);
		h.screenshot("fist");
		h.rest(1);
		h.check(h.get(() -> !Pushing.pushingExistsForChar(first) && !Pushing.pushingExistsForChar(second)),
				"击退动作完毕后恢复行动");
		beam(h);
	}

	private static int debuffs() {
		int count = 0;
		for (String field : new String[]{"MINOR_DEBUFFS", "MAJOR_DEBUFFS"}) {
			Map<Class<? extends Buff>, Float> weights = Reflect.getStatic(WandOfCorruption.class, field);
			for (Class<? extends Buff> type : weights.keySet()) {
				if (weights.get(type) > 0 && Dungeon.hero.buff(type) != null) count++;
			}
		}
		return count;
	}

	private void beam(H h) {
		Rat top = Arena.dummy(h, TrollArena.c(7,1));
		Rat bottom = Arena.dummy(h, TrollArena.c(8,15));
		Rat exposed = Arena.dummy(h, TrollArena.c(7,2));
		h.placeHero(TrollArena.c(12,13));
		h.world("测试光束范围", () -> {
			TrollGodLevel a = TrollArena.arena();
			Cast cast = TrollArena.prepare(0, Skill.BEAM);
			h.check(cast.turns == 1 && TrollRitual.area(a, cast).size() == 18*13,
					"预警一回合，上下边缘外全场覆盖");
			for (int i = 0; i < 3; i++) h.require(a.placeShelf(TrollArena.c(12,7+i)), "激光掩体 " + i);
			h.check(!TrollRitual.area(a, cast).contains(Dungeon.hero.pos), "预警开始后仍可改变掩体");
		});
		h.frames(7);
		h.screenshot("beam-cover");
		int full = h.get(() -> Dungeon.hero.HP);
		h.rest(1);
		h.check(h.get(() -> Dungeon.hero.HP == full && Dungeon.hero.buff(Degrade.class) == null
				&& debuffs() == 0 && top.HP == 500 && bottom.HP == 500 && exposed.HP >= 460 && exposed.HP <= 475),
				"首尾两行与躲在三层书架后的英雄安全，次行正常命中");
		h.world("激光命中英雄", () -> {
			TrollGodLevel a = TrollArena.arena();
			h.check(a.map[TrollArena.c(12,8)] == Terrain.EMPTY, "光束清除掩体");
			Cast beam = lane(Skill.BEAM, TrollArena.c(12,2), 20, 1);
			Buff.affect(Dungeon.hero, MagicImmune.class, 5);
			TrollArena.release(beam);
			h.check(Dungeon.hero.buff(Degrade.class) == null && debuffs() == 0, "魔免不附加降级与腐化");
			Buff.detach(Dungeon.hero, MagicImmune.class);
			int before = Dungeon.hero.HP;
			TrollArena.release(beam);
			int damage = before-Dungeon.hero.HP;
			h.check(damage >= 25 && damage <= 40, "激光法术伤害 " + damage);
			h.check(Dungeon.hero.buff(Degrade.class) != null && Dungeon.hero.buff(Degrade.class).cooldown() == 30,
					"30 回合降级");
			h.check(debuffs() == 5, "五种不同腐化效果 " + debuffs());
			h.check(Actor.findChar(Dungeon.hero.pos) == Dungeon.hero, "未腐化为友方单位");
		});
	}
}
