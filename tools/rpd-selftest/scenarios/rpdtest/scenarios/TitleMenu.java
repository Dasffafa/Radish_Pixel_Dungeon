package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSaveBackup;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Image;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.List;

public class TitleMenu implements Scenario {
	public String describe() { return "核对中英文主菜单，避免种子工具、导入存档和群入口文字挤出按钮"; }

	private void checkMenu(H h) {
		List<Gizmo> members = Reflect.get(Game.scene(), "members");
		int count = 0;
		for (Gizmo child : members) {
			if (!(child instanceof StyledButton)) continue;
			StyledButton button = (StyledButton)child;
			RenderedTextBlock text = Reflect.get(button, "text");
			Image icon = button.icon();
			float gap = button.width() - button.reqWidth();
			h.note(button.text() + " " + button.reqWidth() + "/" + button.width());
			h.check(!button.text().isEmpty() && !button.text().contains(Messages.NO_TEXT_FOUND) &&
					button.left() >= 0 && button.right() <= Camera.main.width &&
					button.top() >= 0 && button.bottom() <= Camera.main.height &&
					text.left() >= button.left() + 1 && text.right() <= button.right() - 1 &&
					text.top() >= button.top() && text.bottom() <= button.bottom() &&
					(icon == null || (icon.x >= button.left() + 1 && icon.x + icon.width() <= text.left() &&
							icon.y >= button.top() && icon.y + icon.height() <= button.bottom())),
					"按钮内容边界 " + button.text() + " 余量 " + gap);
			count++;
		}
		h.check(count == (WndSaveBackup.available() ? 10 : 9), "主菜单按钮 " + count);
	}

	public void run(H h) {
		Arena.start(h);
		for (Languages language : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
			h.get(() -> {
				Messages.setup(language);
				ShatteredPixelDungeon.switchNoFade(TitleScene.class);
				return null;
			});
			h.frames(34);
			h.get(() -> { checkMenu(h); return null; });
			h.screenshot(language.name());
		}
	}
}
