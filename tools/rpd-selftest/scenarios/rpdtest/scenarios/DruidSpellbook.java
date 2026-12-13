package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.Druid;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndDruidSkills;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.List;

public class DruidSpellbook implements Scenario {

	@Override
	public String describe() {
		return "自然法术的施法和说明页使用实际消耗，右键、长按或查阅不会施法";
	}

	@Override
	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		h.world("德鲁伊获得自然能量", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.DRUID;
			Talent.initSubclassTalents(hero);
			hero.lvl = 20;
			Druid.gainEnergy(hero, 12);
		});
		Druid.DruidEnergy energy = h.get(() -> Dungeon.hero.buff(Druid.DruidEnergy.class));
		h.require(energy != null && h.get(() -> energy.energy == 12), "持有 12 点能量");
		float before = h.now();
		h.input("打开自然法术", energy::doAction);
		WndDruidSkills cast = h.findWindow(WndDruidSkills.class);
		h.require(cast != null, "打开施法页");
		h.frames(4);
		h.screenshot("cast");
		checkCosts(h, cast, new int[]{12, 16, 20, 15, 10, 30, 5, 10, 16, 30});
		checkDetail(h, cast, 2, "onRightClick", 20, "right-click");
		h.world("改变施法消耗的天赋", () -> {
			Dungeon.hero.talents.get(2).put(Talent.ANIMAL_COMPANION, 3);
			Dungeon.hero.talents.get(2).put(Talent.ELEMENTAL_MASTERY, 3);
		});
		h.input("再次打开法术书", energy::doAction);
		WndDruidSkills changed = h.findWindow(WndDruidSkills.class);
		checkCosts(h, changed, new int[]{18, 22, 26, 15, 10, 30, 3, 8, 14, 28});
		checkDetail(h, changed, 6, "onLongClick", 3, "long-press");
		h.input("打开说明页", () -> GameScene.show(new WndDruidSkills(energy, true)));
		WndDruidSkills info = h.findWindow(WndDruidSkills.class);
		h.frames(4);
		h.screenshot("info");
		checkDetail(h, info, 9, "onClick", 28, "preview");
		h.check(h.get(() -> energy.energy == 12) && h.now() == before, "三种查看方式都不施法、不消耗能量和回合");
		h.input("打开施法页并选择附魔箭", energy::doAction);
		WndDruidSkills arrow = h.findWindow(WndDruidSkills.class);
		h.input("施放附魔箭", () -> Reflect.call(button(arrow, 6), "onClick", new Class<?>[0]));
		h.waitReady();
		h.check(h.get(() -> energy.energy == 9 && Dungeon.hero.buff(Druid.EnchantArrow.class) != null),
				"真正施法才扣除说明中的 3 点能量");
	}

	private void checkCosts(H h, WndDruidSkills book, int[] costs) {
		h.require(book != null, "法术书可见");
		for (int i = 0; i < costs.length; i++) {
			int index = i;
			h.check(h.get(() -> {
				WndDruidSkills.SpellButton icon = button(book, index);
				String cost = Messages.get(book, "cost", costs[index]);
				String hover = Reflect.call(icon, "hoverText", new Class<?>[0]);
				String desc = Reflect.call(book, "descOf", new Class<?>[]{int.class}, index);
				boolean canCast = Reflect.call(icon, "canCast", new Class<?>[0]);
				return desc.contains(cost) && hover.contains(cost) && canCast == (costs[index] <= 12);
			}), "技能 " + i + " 的详情、提示和施法门槛与消耗 " + costs[i] + " 一致");
		}
	}

	private void checkDetail(H h, WndDruidSkills book, int index, String action, int cost, String label) {
		h.input(label, () -> Reflect.call(button(book, index), action, new Class<?>[0]));
		WndTitledMessage detail = h.findWindow(WndTitledMessage.class);
		h.check(detail != null && h.get(() -> {
			for (Object child : Reflect.<List<?>>get(detail, "members")) {
				if (child instanceof RenderedTextBlock && ((RenderedTextBlock) child).text()
						.contains(Messages.get(book, "cost", cost))) return true;
			}
			return false;
		}), label + " 打开详情并显示当前消耗");
		h.frames(4);
		h.screenshot(label);
		h.closeWindows();
	}

	private WndDruidSkills.SpellButton button(WndDruidSkills book, int index) {
		for (Object child : Reflect.<List<?>>get(book, "members")) {
			if (child instanceof WndDruidSkills.SpellButton && (int) Reflect.get(child, "index") == index) {
				return (WndDruidSkills.SpellButton) child;
			}
		}
		throw new IllegalStateException("未找到法术 " + index);
	}
}
