package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class PainterInk implements Scenario {
	public String describe() { return "墨滴首次下水、旧负面计时、友军与飞行、读档和火焰自然到期"; }

	private static void rank(int level) {
		Dungeon.hero.talents.get(2).put(Talent.INK_EROSION, level);
	}

	private static int marks(Char ch) {
		int count = 0;
		for (Buff buff : ch.buffs()) {
			if (buff instanceof Blindness || buff instanceof Cripple || buff instanceof Paralysis) count++;
		}
		return count;
	}

	private static void clearMarks(Char ch) {
		Buff.detach(ch, Blindness.class);
		Buff.detach(ch, Cripple.class);
		Buff.detach(ch, Paralysis.class);
	}

	public void run(H h) {
		PainterDrawing.start(h);
		h.fillTerrain(11, 6, 12, 13, Terrain.WATER);
		Rat first = Arena.dummy(h, Arena.c(13, 9));
		Rat ally = Arena.dummy(h, Arena.c(13, 8));
		Rat flying = Arena.dummy(h, Arena.c(13, 7));
		Rat plain = Arena.dummy(h, Arena.c(13, 6));
		h.world("判定首次触水", () -> {
			plain.move(Arena.c(12, 6), true);
			h.check(!plain.inkTriggered && marks(plain) == 0, "未点天赋不触发");
			rank(1);
			ally.alignment = Char.Alignment.ALLY;
			ally.move(Arena.c(12, 8), true);
			flying.flying = true;
			flying.move(Arena.c(12, 7), true);
			h.check(!ally.inkTriggered && !flying.inkTriggered && marks(ally) + marks(flying) == 0, "友军与飞行敌人不触发");
			Weakness old = Buff.affect(first, Weakness.class, 5f);
			float before = old.cooldown();
			first.move(Arena.c(12, 9), true);
			h.check(first.inkTriggered && marks(first) == 1 && old.cooldown() == before, "一级随机施加一种负面，不延长原状态");
			clearMarks(first);
			first.move(Arena.c(11, 9), true);
			h.check(marks(first) == 0, "连续水格不重复施加");
		});
		h.saveAndReload();
		Rat second = Arena.dummy(h, Arena.c(13, 10));
		Rat third = Arena.dummy(h, Arena.c(13, 11));
		h.world("读档后再入水", () -> {
			rank(2);
			Rat restored = (Rat)Actor.findChar(Arena.c(11, 9));
			h.require(restored != null && restored.inkTriggered, "保留敌人的首次触水记录");
			restored.move(Arena.c(10, 9), true);
			restored.move(Arena.c(11, 9), true);
			h.check(marks(restored) == 0, "读档后再次进水也不重复触发");
			Weakness old = Buff.affect(second, Weakness.class, 6f);
			Haste good = Buff.affect(second, Haste.class, 4f);
			Poison poison = Buff.affect(second, Poison.class);
			poison.set(5f);
			Burning burning = Buff.affect(second, Burning.class);
			burning.reignite(second, 4f);
			float time = old.cooldown(), positive = good.cooldown(), tick = poison.cooldown();
			float fire = Reflect.get(burning, "left");
			second.move(Arena.c(12, 10), true);
			h.check(old.cooldown() == time + 2f && good.cooldown() == positive, "定时负面加两回合，正面不变");
			h.check((float) Reflect.get(poison, "left") == 7f && poison.cooldown() == tick
					&& (float) Reflect.get(burning, "left") == fire + 2f, "延长中毒和燃烧且不推迟下一跳");
			h.check(marks(second) == 1, "二级仍只新增一种负面");
			for (Buff buff : second.buffs()) {
				if (buff instanceof Blindness || buff instanceof Cripple || buff instanceof Paralysis) {
					h.check(buff instanceof FlavourBuff && buff.cooldown() == 2f, "新施加的状态仍是两回合");
				}
			}
			burning.act();
			h.check(second.buff(Burning.class) == null, "二级仍会在水里灭火");
			rank(3);
			Burning fire3 = Buff.affect(third, Burning.class);
			fire3.reignite(third, 5f);
			third.move(Arena.c(12, 11), true);
			fire3.act();
			h.check(third.buff(Burning.class) == fire3, "三级敌人下水继续燃烧");
			clearMarks(third);
			third.move(Arena.c(13, 11), true);
			third.move(Arena.c(12, 11), true);
			fire3.act();
			h.check(third.buff(Burning.class) == fire3 && marks(third) == 0, "再次入水不灭火但不重复附加状态");
			for (int i = 0; i < 12 && third.buff(Burning.class) != null; i++) fire3.act();
			h.check(third.buff(Burning.class) == null, "燃烧仍能自然到期");
			Rat friend = (Rat)Actor.findChar(Arena.c(12, 8));
			Burning friendly = Buff.affect(friend, Burning.class);
			friendly.reignite(friend, 5f);
			friendly.act();
			h.check(friend.buff(Burning.class) == null, "队友仍可在水中灭火");
		});
	}
}
