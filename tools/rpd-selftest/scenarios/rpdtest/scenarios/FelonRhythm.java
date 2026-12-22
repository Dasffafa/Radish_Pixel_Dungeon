package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LegendaryFelon;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;

import java.util.List;

import rpdtest.H;
import rpdtest.Scenario;

public class FelonRhythm implements Scenario {
	@Override
	public String describe() {
		return "传奇重犯只瞄准一回合，落地后从实际位置逐圈预警，震波不被麻痹和冻伤拖慢";
	}

	public static class Boss extends LegendaryFelon {
		@Override public int damageRoll() {
			return 5;
		}
	}

	private static Boss boss() {
		return (Boss) Dungeon.level.mobs.stream().filter(m -> m instanceof Boss).findFirst().orElse(null);
	}

	private static int ring() {
		return rpdtest.Reflect.get(boss(), "quakeRing");
	}

	private static int warnings() {
		List<?> visuals = rpdtest.Reflect.get(boss().sprite.parent, "members");
		int count = 0;
		for (Object visual : visuals) {
			if (visual instanceof TargetedCell && ((TargetedCell) visual).alive) count++;
		}
		return count;
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.WARRIOR, "RPDTEST");
		int pos = h.heroPos();
		Boss first = h.spawn(new Boss(), pos + 4);
		h.world("固定起跳位置和目标", () -> {
			first.state = first.HUNTING;
			rpdtest.Reflect.set(first, "roarCd", 20);
			Dungeon.hero.HT = Dungeon.hero.HP = 300;
		});
		h.rest(1);
		h.frames(45);
		h.check(h.get(() -> first.pos == pos + 4 && warnings() == 1 && (int) rpdtest.Reflect.get(first, "markedCell") == pos),
				"等待操作时落点预警不自行消失");
		h.screenshot("aim");
		h.saveAndReload();
		h.frames(5);
		h.check(h.get(() -> warnings() == 1), "读档还原大跳预警");
		int full = h.get(() -> Dungeon.hero.HP);
		h.rest(1);
		h.frames(40);
		h.note(h.get(() -> "落地后坐标 " + boss().pos + " 第 " + ring() + " 圈，预警 " + warnings()));
		h.check(h.get(() -> Dungeon.hero.HP < full && ring() == 1), "一次预警后的下一回合完成落地伤害");
		Boss landed = h.get(FelonRhythm::boss);
		int origin = h.get(() -> landed.pos);
		h.check(h.get(() -> (int) rpdtest.Reflect.get(landed, "markedCell") == origin
				&& Dungeon.level.distance(pos, origin) == 1), "被占用时不重叠且用实际落点作震源");
		h.check(h.get(() -> warnings() == 8 && Dungeon.hero.buff(Cripple.class) != null), "直接命中已残废，第一圈八格仍在预警");
		h.screenshot("first-ring");
		int before = h.get(() -> Dungeon.hero.HP);
		h.affect(landed, Paralysis.class, 20f);
		h.affect(landed, Chill.class, 8f);
		h.rest(1);
		h.frames(5);
		h.check(h.get(() -> Dungeon.hero.HP < before && Dungeon.hero.buff(Cripple.class) != null &&
				landed.paralysed > 0 && ring() == 2 && warnings() == 16), "麻痹期间第一圈仍命中并预告第二圈");
		h.saveAndReload();
		h.frames(5);
		h.check(h.get(() -> ring() == 2 && warnings() == 16), "读档恢复待结算的第二圈");
		h.rest(1);
		h.frames(5);
		h.check(h.get(() -> ring() == 3 && warnings() == 24), "冻伤期间下一回合仍预告第三圈");
		h.rest(1);
		h.frames(5);
		int cooldown = h.get(() -> rpdtest.Reflect.get(boss(), "skillCd"));
		h.check(h.get(() -> ring() == 0 && warnings() == 0) && cooldown >= 9 && cooldown <= 11,
				"第三圈后清空预警并进入 9 至 11 回合冷却");
	}
}
