package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HeroSelectScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChallenges;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Image;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.List;

public class ChallengeTrophy implements Scenario {
	public String describe() { return "选角时两套界面的挑战奖杯居中，开关后不跳动"; }

	private void toggle(H h, StyledButton button, boolean enabled) {
		h.get(() -> {
			Reflect.call(button, "onClick", new Class<?>[0]);
			List<Gizmo> children = Reflect.get(Game.scene(), "members");
			for (Gizmo child : children) {
				if (!(child instanceof WndChallenges)) continue;
				WndChallenges dialog = (WndChallenges)child;
				List<WndChallenges.CanScrollCheckBox> boxes = Reflect.get(dialog, "boxes");
				boxes.get(0).checked(enabled);
				dialog.onBackPressed();
				return null;
			}
			throw new AssertionError("未打开挑战面板");
		});
		h.frames(6);
	}

	private float check(H h, StyledButton button, boolean enabled) {
		Image icon = button.icon();
		int x = Math.round(icon.frame().left * icon.texture.width);
		int y = Math.round(icon.frame().top * icon.texture.height);
		int left = Math.round(icon.width()), right = 0;
		for (int i = 0; i < Math.round(icon.width()); i++) {
			for (int j = 0; j < Math.round(icon.height()); j++) {
				if ((icon.texture.getPixel(x + i, y + j) >>> 24) == 0) continue;
				left = Math.min(i, left);
				right = Math.max(i + 1, right);
			}
		}
		float center = icon.x + (left + right) / 2f;
		h.check(SPDSettings.challenges() == (enabled ? Challenges.MASKS[0] : 0)
				&& y == (enabled ? 32 : 16), "切换挑战时同步奖杯颜色 " + enabled);
		h.check(right - left == 14 && Math.abs(center - button.left() - button.width() / 2)
				<= 0.501f / PixelScene.defaultZoom, "按可见图案居中，保留完整杯耳 " + enabled);
		return center;
	}

	public void run(H h) {
		Arena.start(h);
		for (boolean normal : new boolean[]{false, true}) {
			h.get(() -> {
				SPDSettings.NORMAL_SKIN(normal);
				SPDSettings.challenges(0);
				Game.switchScene(HeroSelectScene.class);
				return null;
			});
			h.frames(30);
			StyledButton button = h.get(() -> Reflect.get(Game.scene(), "challengeButton"));
			float off = h.get(() -> check(h, button, false));
			Image original = h.get(button::icon);
			h.screenshot("off-" + normal);
			h.frames(4);
			h.check(h.get(button::icon) == original, "未改设置时复用图标");
			toggle(h, button, true);
			float on = h.get(() -> check(h, button, true));
			h.screenshot("on-" + normal);
			toggle(h, button, false);
			float reset = h.get(() -> check(h, button, false));
			h.check(off == on && off == reset, "未选、勾选、取消三次杯身中心一致 " + normal);
		}
	}
}
