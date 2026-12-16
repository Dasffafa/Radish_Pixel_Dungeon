package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.Belief;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.RectorSkills;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.WndBless;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.SmallWoodenCross;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.List;

public class PriestPreview implements Scenario {
	public String describe() { return "牧师各分支的施法、查阅、取消和代行神权"; }

	private WndBless open(H h) {
		h.input("打开信仰技能", () -> Dungeon.hero.buff(Belief.class).doAction());
		WndBless win = h.findWindow(WndBless.class);
		h.require(win != null, "信仰技能已打开");
		return win;
	}

	private Object button(WndBless win, int i) {
		int index = 0;
		for (Object child : Reflect.<List<?>>get(win, "members")) {
			if (child instanceof WndBless.PrayerButton) {
				if (index++ == i) return child;
			} else if (i == -1 && child instanceof IconButton || i == -2 && child instanceof StyledButton) {
				return child;
			}
		}
		throw new IllegalStateException("未找到技能 " + i);
	}

	private void click(H h, WndBless win, int i, String action) {
		h.input(action + " " + i, () -> Reflect.call(button(win, i), action, new Class<?>[0]));
		h.frames(3);
	}

	private void costs(H h, WndBless win, int... costs) {
		for (int i = 0; i < costs.length; i++) {
			int k = i;
			h.check(h.get(() -> {
				Object btn = button(win, k);
				Belief.SkillList skill = Reflect.get(btn, "skill");
				RectorSkills entry = Reflect.get(btn, "entry");
				String hover = Reflect.call(btn, "hoverText", new Class<?>[0]);
				return skill.cost == costs[k] && hover.contains(String.valueOf(costs[k]))
						&& entry.desc().contains(String.valueOf(costs[k]));
			}), "技能 " + i + " 的悬停、说明与消耗一致 " + costs[i]);
		}
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.RECTOR);
		Hero hero = h.get(() -> Dungeon.hero);
		Belief faith = h.get(() -> hero.buff(Belief.class));
		h.world("信仰不足", () -> {
			hero.lvl = 20;
			faith.credibility = 3.5f;
		});
		float start = h.get(() -> hero.time);
		WndBless win = open(h);
		costs(h, win, 5, 12, 15, 20);
		click(h, win, 1, "onClick");
		h.check(h.findWindow(WndBless.class) == win, "信仰不足时保留面板");
		click(h, win, 3, "onRightClick");
		h.check(h.findWindow(WndTitledMessage.class) != null, "右键可以查看未解锁技能");
		h.closeWindows();
		h.world("战斗牧师", () -> {
			hero.subClass = HeroSubClasses.BATTLEPREIST;
			Talent.initSubclassTalents(hero);
			hero.talents.get(2).put(Talent.ACT_GODPROGRESS, 1);
		});
		win = open(h);
		costs(h, win, 5, 12, 15, 15);
		click(h, win, 0, "onLongClick");
		h.check(h.findWindow(WndTitledMessage.class) != null, "长按显示转职技能");
		h.screenshot("battle");
		h.closeWindows();
		click(h, open(h), 0, "onClick");
		h.input("取消惩戒", GameScene::cancelCellSelector);
		h.check(h.get(() -> hero.buff(Talent.NoBeliefUsedCooldown.class) == null), "没有额外目标，取消惩戒不进冷却");
		h.world("红衣主教", () -> {
			hero.subClass = HeroSubClasses.REDCARDINAL;
			Talent.initSubclassTalents(hero);
			hero.talents.get(2).put(Talent.ACT_GODPROGRESS, 2);
		});
		win = open(h);
		costs(h, win, 5, 12, 15, 20, 10, 8);
		h.frames(4);
		h.screenshot("cast");
		click(h, win, -1, "onClick");
		win = h.findWindow(WndBless.class);
		WndBless preview = win;
		h.require(preview != null && h.get(() -> Reflect.<Boolean>get(preview, "preview")), "切换到查看模式");
		h.screenshot("preview");
		click(h, win, 5, "onClick");
		h.check(h.findWindow(WndTitledMessage.class) != null, "查看模式点击圣地只打开详情");
		h.closeWindows();
		click(h, open(h), 4, "onClick");
		h.input("取消圣火", GameScene::cancelCellSelector);
		h.check(h.get(() -> faith.credibility == 3.5f && hero.time == start
				&& hero.buff(Talent.NoBeliefUsedCooldown.class) == null), "预览和取消均不消耗信仰、回合或免费次数");
		click(h, open(h), 5, "onClick");
		h.selectCell(hero.pos + 3);
		h.waitReady();
		h.check(h.get(() -> faith.credibility == 3.5f && hero.buff(Talent.NoBeliefUsedCooldown.class) != null),
				"代行神权支付整次圣地，不清空剩余信仰");
		h.world("执行者", () -> {
			hero.subClass = HeroSubClasses.DEAD_KNIGHT;
			Talent.initSubclassTalents(hero);
			faith.credibility = 20;
		});
		win = open(h);
		costs(h, win, 5, 4, 12, 20);
		h.frames(4);
		h.screenshot("executor");
		click(h, win, -1, "onClick");
		click(h, h.findWindow(WndBless.class), -2, "onClick");
		h.check(h.findWindow(WndTitledMessage.class) != null && h.get(() -> !hero.rectorDeadKngithDeadMode),
				"查阅执行模式不会切换");
		h.closeWindows();
		click(h, open(h), -2, "onClick");
		h.chooseOption(0);
		h.check(h.get(() -> hero.rectorDeadKngithDeadMode), "施法页允许切换模式");
		float before = h.get(() -> hero.time);
		for (int i : new int[]{1, 2}) {
			click(h, open(h), i, "onClick");
			h.input("取消指定目标", GameScene::cancelCellSelector);
			h.check(h.get(() -> hero.time == before && faith.credibility == 20), "取消执行者技能不扣费 " + i);
		}
		Rat rat = h.spawn(new Rat(), hero.pos + 1);
		h.world("残血目标", () -> rat.HP = 1);
		click(h, open(h), 1, "onClick");
		h.input("裁决", () -> GameScene.handleCell(rat.pos));
		h.check(h.get(() -> !rat.isAlive() && faith.credibility == 16 && hero.time == before + 1),
				"代行神权冷却中裁决仍扣四点并耗时一回合");
		h.world("移除代行神权冷却", () -> Buff.detach(hero, Talent.NoBeliefUsedCooldown.class));
		click(h, open(h), 2, "onClick");
		h.selectCell(hero.pos + 3);
		h.waitReady();
		h.check(h.get(() -> faith.credibility == 4), "背信弃义实际施放只扣一次");

		if (h.get(() -> hero.belongings.getItem(SmallWoodenCross.class)) == null) h.give(new SmallWoodenCross());
		Rat victim = h.spawn(new Rat(), hero.pos + 1);
		h.world("本次击杀恰好补足信仰", () -> {
			hero.lvl = 1;
			hero.rectorDeadKngithDeadMode = false;
			hero.talents.get(2).put(Talent.ACT_GODPROGRESS, 2);
			faith.credibility = 19;
		});
		click(h, open(h), 3, "onClick");
		h.check(h.get(() -> !victim.isAlive() && hero.buff(Talent.NoBeliefUsedCooldown.class) != null
				&& faith.credibility >= 20), "先免费施放再获得击杀信仰，不会追扣本次费用");

		h.world("储能护盾与代行神权", () -> {
			Buff.detach(hero, Talent.NoBeliefUsedCooldown.class);
			hero.talents.get(2).put(Talent.ACT_GODPROGRESS, 1);
			hero.talents.get(1).put(Talent.SHIELD_BATTERY, 2);
			faith.credibility = 0;
		});
		click(h, open(h), 0, "onClick");
		h.selectCell(hero.pos);
		h.waitReady();
		h.check(h.get(() -> hero.buff(Barrier.class) != null && hero.buff(Talent.NoBeliefUsedCooldown.class) != null
				&& faith.credibility == 0), "惩戒转为护盾也消耗代行神权");
		h.world("战斗牧师额外惩戒", () -> {
			hero.subClass = HeroSubClasses.BATTLEPREIST;
			hero.lvl = 20;
			faith.credibility = 10;
		});
		Rat extra = h.spawn(new Rat(), hero.pos + 2);
		h.world("高血量额外目标", () -> {
			extra.HP = extra.HT = 500;
			extra.state = extra.PASSIVE;
		});
		click(h, open(h), 0, "onClick");
		h.check(h.get(() -> extra.HP < 500 && faith.credibility == 5), "额外惩戒先扣费");
		int after = h.get(() -> extra.HP);
		h.selectCell(extra.pos);
		h.waitReady();
		h.check(h.get(() -> extra.HP < after && faith.credibility == 5), "手动指定的惩戒生效且不二次扣费");
	}
}
