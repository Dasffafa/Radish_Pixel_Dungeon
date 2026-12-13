package rpdtest.scenarios;

import rpdtest.H;
import rpdtest.Scenario;

@Scenario.Viewport(width = 800, height = 480)
public class Feedback_LandscapeTouch implements Scenario {

	@Override
	public String describe() {
		return "横屏验证挑战列表与背包的点击、拖动、长按";
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		h.timeScale(1);
		new Feedback_ChallengeTouch().verify(h);
		new Feedback_BagTouch().verify(h);
	}
}
