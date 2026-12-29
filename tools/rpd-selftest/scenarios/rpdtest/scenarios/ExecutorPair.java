package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.Belief;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.WndBless;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.JumbleTalents;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.TalentRequirement;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.DeadKnight;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.List;

import static rpdtest.scenarios.Arena.c;

public class ExecutorPair implements Scenario {
	public String describe() { return "杂散红衣与执行者同持、眩晕时的步速和重抽余刑"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.JUMBLE);
		Rat rat = Arena.dummy(h, c(14, 10));
		h.world("红衣与执行者", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.JUMBLE;
			hero.jumbleFirst = HeroSubClasses.REDCARDINAL;
			hero.jumbleSecond = HeroSubClasses.DEAD_KNIGHT;
			hero.lvl = 30;
			hero.powerOfImp = true;
			Talent.initSubclassTalents(hero);
			Talent.initT4Talents(hero);
			hero.talents.get(3).clear();
			hero.talents.get(3).put(Talent.SUPERSTITION, 0);
			hero.talents.get(3).put(Talent.VITAE_BOOST, 0);
			hero.talents.get(3).put(Talent.BLOOD_PURSUIT, 4);
			hero.talents.get(3).put(Talent.LINGERING_SENTENCE, 2);
			TalentRequirement.sync(hero);
			h.check(hero.buff(Belief.class) != null, "余刑提供切换执行模式所需的信仰");
			Buff.affect(rat, Bleeding.class).set(15);
			Buff.prolong(hero, Vertigo.class, 2f);
			Random.pushGenerator(22L); // 眩晕第一步向西
			try {
				float t = hero.time;
				Reflect.call(hero, "getCloser", new Class<?>[]{int.class}, c(11, 10));
				h.check(hero.pos == c(9, 10) && Math.abs(hero.time - t - 1f) < 0.001f,
						"眩晕向东点实际向西走，耗时1回合，落点 " + hero.pos + " 耗时 " + (hero.time - t));
			} finally {
				Random.popGenerator();
			}
			Buff.detach(hero, Vertigo.class);
		});
		h.input("打开信仰技能", () -> Dungeon.hero.buff(Belief.class).doAction());
		WndBless win = h.findWindow(WndBless.class);
		h.require(win != null, "信仰面板可以打开");
		h.frames(4);
		h.screenshot("cardinal-executor");
		StyledButton mode = h.get(() -> {
			int prayers = 0;
			StyledButton found = null;
			for (Object child : Reflect.<List<?>>get(win, "members")) {
				if (child instanceof WndBless.PrayerButton) prayers++;
				else if (child instanceof StyledButton) found = (StyledButton) child;
			}
			h.check(prayers == 6, "红衣两项和执行者祈祷均可见");
			return found;
		});
		h.check(mode != null, "兼任红衣时仍可切换模式");
		if (mode != null) {
			h.input("切到执行模式", () -> Reflect.call(mode, "onClick", new Class<?>[0]));
			h.chooseOption(0);
			h.check(h.get(() -> Dungeon.hero.rectorDeadKngithDeadMode), "确认后进入执行模式");
		}
		h.closeWindows();
		h.world("重抽掉余刑", () -> {
			Hero hero = Dungeon.hero;
			hero.rectorDeadKngithDeadMode = true;
			rat.EXP = 10;
			DeadKnight.onExecution(hero, rat);
			h.require(hero.buff(DeadKnight.Sentence.class) != null, "先储存5点余刑");
			for (int n = 0; n < 32 && hero.hasTalent(Talent.LINGERING_SENTENCE); n++) {
				JumbleTalents.metamorph(hero);
			}
			h.check(!hero.hasTalent(Talent.LINGERING_SENTENCE) && hero.buff(DeadKnight.Sentence.class) == null,
					"杂散重抽掉余刑后图标与储存伤害一并移除");
		});
	}
}
