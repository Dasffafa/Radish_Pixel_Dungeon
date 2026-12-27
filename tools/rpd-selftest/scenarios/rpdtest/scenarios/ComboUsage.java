package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LethalDefense;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo.ComboMove;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ComboUsage implements Scenario {
	public String describe() { return "格挡的战技次数，顺劈终结的清空与返还，战技面板两种语言"; }

	private Combo prepare(H h, int count) {
		return h.get(() -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.GLADIATOR;
			Buff.detach(hero, Combo.class);
			Combo combo = Buff.affect(hero, Combo.class);
			for (int i = 0; i < count; i++) combo.hit();
			return combo;
		});
	}

	private void finish(H h, Combo combo, int cell) {
		h.input("切换终结技", () -> combo.useMove(ComboMove.FINISH));
		h.closeWindows();
		h.input("顺劈终结", () -> combo.useMove(ComboMove.CLEAVE));
		h.selectCell(cell);
	}

	public void run(H h) {
		Arena.start(h);
		Hero hero = h.get(() -> Dungeon.hero);
		Combo parry = prepare(h, 1);
		h.input("无人出手时格挡", () -> parry.useMove(ComboMove.PARRY));
		h.waitReady();
		h.check(h.get(() -> parry.couldUseTime == 0 && !parry.canUseMove(ComboMove.CRUSH)),
				"格挡用掉一次战技机会，不依赖反击");

		Rat rat = Arena.dummy(h, Arena.c(11, 10));
		finish(h, prepare(h, 7), rat.pos);
		h.check(h.get(() -> rat.isAlive() && hero.buff(Combo.class) == null), "未击杀时终结连击");
		h.world("保持警惕", () -> hero.talents.get(2).put(Talent.KEEP_VIGILANCE, 2));
		Combo seven = prepare(h, 7);
		h.world("必杀目标", () -> {
			rat.HP = 1;
			hero.belongings.weapon.level(12);
		});
		finish(h, seven, rat.pos);
		h.check(h.get(() -> !rat.isAlive() && !seven.isFinish && seven.getComboCount() == 3
				&& seven.couldUseTime == 2 && hero.buff(Combo.class) == seven), "按出招前的七连击返还三点，恢复普通战技");
		h.check(h.get(() -> Reflect.<Float>get(seven, "comboTime") >= 14f), "顺劈返还保留十五回合的连击时长");
		h.world("以战养战", () -> hero.talents.get(2).put(Talent.LETHAL_DEFENSE, 2));
		for (boolean kill : new boolean[]{false, true}) {
			Rat next = Arena.dummy(h, Arena.c(10, 11));
			Combo combo = prepare(h, 7);
			h.world("普通战技后处于以战养战", () -> {
				if (kill) next.HP = 1;
				Buff.detach(hero, Adrenaline.class);
				Buff.affect(hero, LethalDefense.class).resetTime();
			});
			finish(h, combo, next.pos);
			int points = kill ? 5 : 2;
			h.check(h.get(() -> hero.buff(LethalDefense.class) == null && hero.buff(Adrenaline.class) != null),
					"顺劈消耗一次以战养战并获得激素涌动，击杀 " + kill);
			h.check(h.get(() -> hero.buff(Combo.class) != null && hero.buff(Combo.class).getComboCount() == points
					&& !hero.buff(Combo.class).isFinish && hero.buff(Combo.class).couldUseTime == (points + 1) / 2),
					"顺劈返还和天赋奖励结算为 " + points + " 连击");
			if (!kill) h.world("移走未击杀目标", next::banish);
		}
		Rat target = Arena.dummy(h, Arena.c(9, 10));
		Combo series = prepare(h, 7);
		h.world("连斩前处于以战养战", () -> Buff.affect(hero, LethalDefense.class).resetTime());
		h.input("转为终结技", () -> series.useMove(ComboMove.FINISH));
		h.closeWindows();
		h.input("连斩", () -> series.useMove(ComboMove.FURY));
		h.selectCell(target.pos);
		h.check(h.get(() -> hero.buff(Combo.class) != null && hero.buff(Combo.class).getComboCount() == 2
				&& hero.buff(LethalDefense.class) == null), "连斩最后一击后才返还连击");
		h.world("保持警惕最高级", () -> hero.talents.get(2).put(Talent.KEEP_VIGILANCE, 3));
		Combo counter = prepare(h, 7);
		h.input("普通格挡", () -> counter.useMove(ComboMove.PARRY));
		h.waitReady();
		h.check(h.get(() -> hero.buff(LethalDefense.class) != null), "无人攻击的普通格挡也能触发以战养战");
		h.input("切换为终结技", () -> counter.useMove(ComboMove.FINISH));
		h.closeWindows();
		h.input("冷静终结", () -> counter.useMove(ComboMove.CALM));
		h.waitReady();
		h.check(h.get(() -> hero.buff(LethalDefense.class) == null && hero.buff(Combo.class) != null
				&& hero.buff(Combo.class).getComboCount() == 2), "非攻击终结技同样获得连击");
		h.rest(6);
		h.check(h.get(() -> hero.buff(Combo.class) != null && hero.buff(Combo.class).iconTextDisplay().isEmpty()
				&& hero.buff(Combo.class).desc().contains(Messages.get(Combo.class, "held"))), "最高级不倒计时");
		Combo guard = prepare(h, 7);
		h.world("格挡前处于以战养战", () -> Buff.affect(hero, LethalDefense.class).resetTime());
		h.input("切换格挡终结技", () -> guard.useMove(ComboMove.FINISH));
		h.closeWindows();
		h.input("格挡终结", () -> guard.useMove(ComboMove.PARRY));
		h.waitReady();
		h.check(h.get(() -> hero.buff(LethalDefense.class) == null && hero.buff(Combo.ParryTracker.class) == null
				&& hero.buff(Combo.class) != null && hero.buff(Combo.class).getComboCount() == 2),
				"格挡终结在防御结束后只结算一次");
		h.world("一级以战养战", () -> {
			hero.talents.get(2).put(Talent.LETHAL_DEFENSE, 1);
			Buff.detach(hero, Adrenaline.class);
		});
		Combo dash = prepare(h, 7);
		h.input("普通冲刺", () -> dash.useMove(ComboMove.SPURT));
		h.selectCell(Arena.c(10, 9));
		h.check(h.get(() -> hero.buff(LethalDefense.class) != null && hero.buff(LethalDefense.class).duration == 1),
				"普通冲刺后以战养战还剩一回合");
		h.input("切换终结技", () -> dash.useMove(ComboMove.FINISH));
		h.closeWindows();
		h.input("最后一回合格挡终结", () -> dash.useMove(ComboMove.PARRY));
		h.waitReady();
		h.check(h.get(() -> hero.buff(LethalDefense.class) == null && hero.buff(Adrenaline.class) != null
				&& hero.buff(Combo.class) == dash && dash.getComboCount() == 1 && dash.couldUseTime == 1),
				"按出招时的剩余时间判定，格挡结束后才返还一点连击和激素涌动");
		h.world("战技的本地化", () -> {
			Languages old = Messages.lang();
			try {
				for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
					Messages.setup(lang);
					h.check(!dash.desc().contains("归零") && !dash.desc().contains("reset it to 0"),
							"保持警惕最高级的说明不写连击超时 " + lang);
					for (ComboMove move : ComboMove.values()) {
						for (boolean end : new boolean[]{false, true}) {
							if (move == ComboMove.FINISH && end || move == ComboMove.CALM && !end) continue;
							String desc = move.desc(7, end);
							h.check(!desc.isEmpty() && !desc.contains("NO TEXT") && !desc.contains("%%")
									&& !desc.contains("%d") && !desc.contains("$d"), lang + " " + move + "/" + end);
						}
					}
					h.check(ComboMove.CRUSH.desc(7, true).contains("105%")
							&& ComboMove.CLEAVE.desc(7, true).contains("175%")
							&& ComboMove.CALM.desc(7, true).contains("14%"), "七连击的三种倍率");
				}
			} finally {
				Messages.setup(old);
			}
		});
	}
}
