package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis.WndMetamorphChoose;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis.WndMetamorphReplace;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentsPane;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoTalent;

import java.util.List;

import rpdtest.H;
import rpdtest.Scenario;

public class MetamorphGrowth implements Scenario {
	@Override
	public String describe() {
		return "从蜕变秘卷的两个天赋窗口换掉强壮肉体，点数保留且生命成长恢复";
	}

	private static TalentButton find(List<?> panes, Talent expected) {
		for (Object obj : panes) {
			if (!(obj instanceof TalentsPane.TalentTierPane)) continue;
			for (TalentButton button : rpdtest.Reflect.<List<TalentButton>>get(obj, "buttons")) {
				Talent talent = rpdtest.Reflect.get(button, "talent");
				if (expected == null ? talent != Talent.GHOST_ROOT : talent == expected) return button;
			}
		}
		return null;
	}

	private static void confirm(H h, TalentButton button) {
		h.input("打开天赋详情", () -> rpdtest.Reflect.call(button, "onClick", new Class<?>[0]));
		WndInfoTalent info = h.findWindow(WndInfoTalent.class);
		h.checkFatal(info != null, "天赋详情可见");
		h.input("确认蜕变选择", () -> {
			for (Object member : rpdtest.Reflect.<List<?>>get(info, "members")) {
				if (member instanceof RedButton) {
					rpdtest.Reflect.call(member, "onClick", new Class<?>[0]);
					return;
				}
			}
			throw new AssertionError("天赋详情缺少确认按钮");
		});
	}

	static Talent replaceStrongBody(H h) {
		ScrollOfMetamorphosis scroll = h.give(new ScrollOfMetamorphosis());
		h.use(scroll, Scroll.AC_READ);
		WndMetamorphChoose choose = h.findWindow(WndMetamorphChoose.class);
		h.checkFatal(choose != null, "读蜕变秘卷打开第一步");
		TalentButton current = h.get(() -> find(rpdtest.Reflect.get(rpdtest.Reflect.get(choose, "pane"), "panes"),
				Talent.STRONG_BODY));
		h.checkFatal(current != null, "选择已加点的强壮肉体");
		confirm(h, current);
		WndMetamorphReplace replace = h.findWindow(WndMetamorphReplace.class);
		h.checkFatal(replace != null, "进入可替换列表");
		TalentButton candidate = h.get(() -> find(rpdtest.Reflect.get(replace, "members"), null));
		h.checkFatal(candidate != null, "存在可选的新天赋");
		Talent next = h.get(() -> rpdtest.Reflect.get(candidate, "talent"));
		h.screenshot("replacement");
		confirm(h, candidate);
		h.waitReady();
		return next;
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.MOONLIGHT, "RPDTEST");
		Hero hero = h.get(() -> Dungeon.hero);
		h.world("月华十级时点满强壮肉体", () -> {
			hero.lvl = 10;
			hero.updateHT(true);
			hero.HP = hero.HT;
			hero.upgradeTalent(Talent.STRONG_BODY);
			hero.upgradeTalent(Talent.STRONG_BODY);
		});
		h.checkFatal(h.get(() -> hero.HT == 74 && hero.HP == 74), "点满后十级月华有 74 点生命");
		Talent next = replaceStrongBody(h);
		h.check(h.get(() -> !hero.hasTalent(Talent.STRONG_BODY) && hero.pointsInTalent(next) == 2),
				"旧天赋的两点转到新天赋");
		h.check(h.get(() -> hero.HT == 54 && hero.HP == 54), "十级月华回到基础的 54 点生命");
		h.check(h.get(() -> Talent.STRONG_BODY.desc(true).equals(Talent.STRONG_BODY.desc())),
				"没有专用蜕变描述时沿用基础说明");
		h.check(h.get(() -> Talent.IRON_WILL.desc(true).equals(Messages.get(Talent.class, "iron_will.meta_desc"))
				&& !Talent.IRON_WILL.desc(true).equals(Talent.IRON_WILL.desc())),
				"有专用蜕变描述时保留该说明");
		h.check(rpdtest.HarnessLogger.missingTextKeys().isEmpty(), "可选蜕变说明不在消息栏打印内部键名");
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.HT == 54 && Dungeon.hero.HP == 54 && Dungeon.hero.pointsInTalent(next) == 2),
				"读档后生命、替代天赋与点数一致");
	}
}
