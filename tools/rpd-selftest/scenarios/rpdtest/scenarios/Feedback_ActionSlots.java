package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SnipersMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.ResumeIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.Tag;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.List;

public class Feedback_ActionSlots implements Scenario {

	private static class Skill implements ActionIndicator.Action {
		int clicks;
		Image icon;
		public String actionName() { return "skill"; }
		public int indicatorColor() { return 0xDDDDDD; }
		public Image primaryVisual() { return icon = new Image(); }
		public void doAction() { clicks++; }
	}

	public String describe() { return "额外行动各自响应，狙击标记结束后回收位置"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		Skill skill = new Skill();
		h.world("准备常驻按钮与继续寻路", () -> {
			ActionIndicator.setAction(skill);
			Dungeon.hero.lastAction = new HeroAction.Move(Arena.c(11,10));
		});
		h.frames(6);
		ActionIndicator main = h.get(() -> Reflect.get(Game.scene(), "action"));
		ResumeIndicator resume = h.get(() -> Reflect.get(Game.scene(), "resume"));
		float top = h.get(resume::top);
		h.world("追加狙击标记", () -> Buff.affect(Dungeon.hero, SnipersMark.class, 4));
		h.frames(6);
		h.screenshot("mark");
		List<ActionIndicator> extra = h.get(() -> Reflect.get(Game.scene(), "extraActions"));
		h.check(h.get(() -> !extra.isEmpty() && extra.get(0).visible && extra.get(0).camera == main.camera && resume.top() == top - Tag.SIZE), "追加动作占一格");
		if (!extra.isEmpty()) {
			h.check(h.get(() -> Reflect.get(extra.get(0),"primaryVis") == skill.icon && extra.get(0).keyAction() == null), "额外动作显示自己的图标且不争抢快捷键");
			h.input("点额外动作", () -> Reflect.call(extra.get(0), "onClick", new Class<?>[0]));
			h.check(skill.clicks == 1, "按钮执行自己的操作");
		}
		h.world("解除狙击标记", () -> Buff.detach(Dungeon.hero, SnipersMark.class));
		h.frames(6);
		h.screenshot("restored");
		h.check(h.get(() -> ActionIndicator.action == skill && Reflect.get(main, "primaryVis") == skill.icon), "恢复原动作和图标");
		h.check(h.get(() -> resume.top() == top && extra.stream().noneMatch(b -> b.visible || b.active)), "继续寻路复位且旧按钮不可点击");
		h.world("移除全部动作", () -> {
			ActionIndicator.clearAction(skill);
		});
		h.frames(6);
		h.check(h.get(() -> !main.visible && resume.top() == top + Tag.SIZE), "最后一个动作移除后不留空位");
	}
}
