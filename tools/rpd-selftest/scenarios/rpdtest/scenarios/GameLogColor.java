package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.GameLog;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.RenderedText;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.List;

public class GameLogColor implements Scenario {
	public String describe() { return "换层后日志保留原来的字形和颜色"; }

	private void checkLine(H h, String phase, String literal, int color) {
		GameLog log = Reflect.get(Game.scene(), "log");
		List<RenderedTextBlock> lines = Reflect.get(log, "members");
		for (RenderedTextBlock line : lines) {
			if (line == null || !line.text().contains(literal)) continue;
			StringBuilder visible = new StringBuilder();
			List<RenderedText> words = Reflect.get(line, "members");
			boolean sameColor = true;
			for (RenderedText word : words) {
				if (word == null) continue;
				visible.append(word.text());
				int tint = Math.round(word.rm * 255) << 16 | Math.round(word.gm * 255) << 8 | Math.round(word.bm * 255);
				sameColor &= tint == color;
			}
			h.check(visible.toString().contains(literal), phase + "保留下划线 " + literal);
			h.check(sameColor, phase + "整行字色一致 " + literal);
			return;
		}
		h.require(false, phase + "没有找到日志 " + literal);
	}

	private void verify(H h, String phase) {
		h.world(phase, () -> {
			checkLine(h, phase, "警告_12_点", CharSprite.WARNING);
			checkLine(h, phase, "增加_3_点", CharSprite.POSITIVE);
		});
	}

	public void run(H h) {
		Arena.start(h);
		h.world("记录不同颜色的消息", () -> {
			GLog.newLine();
			GLog.w("警告_12_点");
			GLog.p("增加_3_点");
		});
		h.frames(3);
		verify(h, "换层前");
		h.gotoLevel(2, SewerLevel.class);
		verify(h, "换层后");
	}
}
