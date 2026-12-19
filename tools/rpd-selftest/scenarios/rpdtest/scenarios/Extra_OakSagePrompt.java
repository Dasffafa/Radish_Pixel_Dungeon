package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidOakSage;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.Game;
import rpdtest.H;
import rpdtest.Scenario;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class Extra_OakSagePrompt implements Scenario {

	public String describe() {
		return "橡木智者的选格提示先于交互返回时也应保留";
	}

	public static class OrderedSage extends DruidOakSage {
		volatile boolean rendered;

		@Override
		public boolean interact(Char ch) {
			boolean advance = super.interact(ch);
			// 让已排队的选格回调先执行，再让行动线程处理 interact 的返回值。
			CountDownLatch shown = new CountDownLatch(1);
			Game.runOnRenderThread(shown::countDown);
			try {
				rendered = shown.await(3, TimeUnit.SECONDS);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				rendered = false;
			}
			return advance;
		}
	}

	public void run(H h) {
		Arena.start(h);
		int start = h.heroPos(), dest = Arena.c(11, 10);
		OrderedSage sage = h.spawn(new OrderedSage(), dest);
		float time = h.get(Actor::now);
		h.tryTap(dest);
		h.checkFatal(sage.rendered, "先执行渲染回调");
		h.check(h.get(GameScene::cancelCellSelector), "选格未被下次就绪清除");
		h.check(h.heroPos() == start && h.get(Actor::now) == time, "取消不换位也不耗时");
		h.tryTap(dest);
		h.tryTap(dest);
		h.waitReady();
		h.check(h.heroPos() == dest && sage.pos == start && h.get(Actor::now) > time, "确认换位后完成回合");
	}
}
