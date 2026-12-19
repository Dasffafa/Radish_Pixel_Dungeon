package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.ChangesScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.NewChangesScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.ChangeButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.ChangeInfo;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.List;

@Scenario.Viewport(width = 1280, height = 800)
public class HistoryPanel implements Scenario {
	public String describe() { return "依次打开萝卜和破碎的更新记录，检查分栏详情的标题、正文与滚动位置"; }

	private int checkPage(H h, int selected) {
		IconTitle header = Reflect.get(Game.scene(), "changeTitle");
		ScrollPane right = Reflect.get(Game.scene(), "rightScroll");
		RenderedTextBlock body = Reflect.get(Game.scene(), "changeBody");
		List<Gizmo> children = Reflect.get(Game.scene(), "members");
		ScrollPane list = null;
		for (Gizmo child : children) {
			if (child instanceof ScrollPane && child != right) list = (ScrollPane) child;
		}
		h.require(list != null, "有公告列表");
		if (Game.width == 1280 && Game.height == 800) h.require(right != null, "宽屏显示详情栏");
		List<Gizmo> content = Reflect.get(list.content(), "members");
		int entries = 0;
		for (Gizmo child : content) {
			if (!(child instanceof ChangeInfo)) continue;
			ChangeInfo group = (ChangeInfo) child;
			List<ChangeButton> buttons = Reflect.get(group, "buttons");
			for (ChangeButton button : buttons) {
				entries++;
				String title = Reflect.get(button, "title");
				h.check(button.top() >= 0 && button.bottom() <= list.content().height() + 0.01f, "列表范围 " + title);
				if (right == null) continue;
				boolean clicked = group.onClick(button.left() + button.width()/2, button.top() + button.height()/2);
				RenderedTextBlock label = Reflect.get(header, "tfLabel");
				h.check(clicked && title.equals(label.text()) && header.bottom() < body.top() &&
						label.bottom() < body.top() && label.right() <= right.width() + 0.01f &&
						body.right() <= right.width() + 0.01f && right.content().height() >= body.bottom() &&
						right.content().camera.scroll.y == 0, "分栏 " + selected + "/" + entries + " " + title);
				right.setScrollY(right.content().height());
			}
		}
		h.note(Messages.lang().name() + " 第 " + selected + " 页，" + entries + " 条，分栏 " + (right != null));
		return entries;
	}

	public void run(H h) {
		Arena.start(h);
		for (Languages language : new Languages[]{Languages.ENGLISH, Languages.CHINESE}) {
			int count = 0;
			for (int page = -1; page < 7; page++) {
				final int selected = page;
				h.get(() -> {
					Messages.setup(language);
					if (selected < 0) {
						Game.switchScene(NewChangesScene.class);
					} else {
						ChangesScene.changesSelected = selected;
						Game.switchScene(ChangesScene.class);
					}
					return null;
				});
				h.frames(14);
				int entries = h.get(() -> checkPage(h, selected));
				if (selected < 0) h.check(entries >= 261, "萝卜公告可用");
				else count += entries;
				if (page == 0 || page == 6) {
					h.frames(12);
					h.screenshot(language.name() + "-" + selected);
				}
			}
			h.check(count == 500, "七个版本页合计 500 条");
		}
	}
}
