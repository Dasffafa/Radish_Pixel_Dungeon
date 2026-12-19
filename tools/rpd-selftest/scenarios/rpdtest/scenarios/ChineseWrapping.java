package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.WelcomeScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.ChangeButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.ChangeInfo;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.rapd.RA_v0_9_X_Changes;
import com.watabou.noosa.Game;
import com.watabou.noosa.RenderedText;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.ArrayList;
import java.util.List;

public class ChineseWrapping implements Scenario {
	public String describe() { return "中文换行，检查欢迎词、公告分页和骰子字体的标点位置"; }

	private void check(H h, String text, int width) {
		RenderedTextBlock block = PixelScene.renderTextBlock(6);
		block.text(text, width);
		List<RenderedText> words = Reflect.get(block, "words");
		RenderedText space = Reflect.getStatic(RenderedTextBlock.class, "SPACE");
		RenderedText newline = Reflect.getStatic(RenderedTextBlock.class, "NEWLINE");
		RenderedText previous = null;
		String bad = "";
		for (RenderedText word : words) {
			if (word == newline || word == space) {
				previous = null;
				continue;
			}
			if (previous != null && word.y != previous.y) {
				String before = previous.text(), after = word.text();
				if (before.matches(".*[（【《「『〈“‘]") || after.matches("[，。！？；：、）】》」』〉”’…].*")) {
					bad = before + " / " + after;
					break;
				}
			}
			previous = word;
		}
		h.check(bad.isEmpty() && block.width() <= width + 0.01f,
				"宽 " + width + " 实际 " + block.width() + " " + bad + " " + text.substring(0, Math.min(12, text.length())));
		block.destroy();
	}

	private void pages(H h) {
		String welcome = Messages.get(WelcomeScene.class, "update_intro") + "\n\n"
				+ Messages.get(WelcomeScene.class, "update_msg");
		for (int width : new int[]{115, 120, 140, 160}) check(h, welcome, width);
		for (int width = 34; width <= 72; width++) {
			check(h, "甲_乙_，丙。丁（戊己）！庚《辛壬》、癸。\n再说“你好”！", width);
		}
		ArrayList<ChangeInfo> groups = new ArrayList<>();
		RA_v0_9_X_Changes.add_v09_0_Changes(groups);
		for (ChangeInfo group : groups) {
			List<ChangeButton> buttons = Reflect.get(group, "buttons");
			for (ChangeButton button : buttons) {
				String[] messages = Reflect.get(button, "messages");
				for (String message : messages) check(h, message, 120);
			}
			group.destroy();
		}
	}

	private void boundaries(H h) {
		RenderedTextBlock block = PixelScene.renderTextBlock(6);
		block.text("另起一行\n。", 120);
		h.check(block.nLines == 2, "保留文本指定的换行");
		block.text("中。", 6);
		h.check(block.nLines == 2, "极窄文本框允许拆开标点");
		Messages.setup(Languages.ENGLISH);
		block.text("Bow _ra_nge", 25);
		List<RenderedText> words = Reflect.get(block, "words");
		h.check(block.nLines == 2 && words.get(2).y == words.get(3).y, "英文单词中的高亮不拆行");
		block.destroy();
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		h.world("中文标点换行", () -> {
			Languages original = Messages.lang();
			boolean tann = Game.platform.tannFontMode();
			try {
				Messages.setup(Languages.CHINESE);
				for (boolean mode : new boolean[]{false, true}) {
					Game.platform.setTannFontMode(mode);
					pages(h);
				}
				Game.platform.setTannFontMode(false);
				boundaries(h);
			} finally {
				Game.platform.setTannFontMode(tann);
				Messages.setup(original);
			}
		});
	}
}
