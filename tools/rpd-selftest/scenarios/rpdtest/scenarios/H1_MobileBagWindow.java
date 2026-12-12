package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import rpdtest.H;
import rpdtest.Scenario;

public class H1_MobileBagWindow implements Scenario {
	@Override
	public String describe() {
		return "默认手机竖屏尺寸下背包窗口不被工具栏遮挡";
	}

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "1");
		H1_BagWindowAboveToolbar.verifyLayouts(h, 0);
	}
}
