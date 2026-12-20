package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.JumbleChangeBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.JumbleSprite;
import com.watabou.noosa.Game;

import java.io.IOException;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class JumbleInterrupt implements Scenario {
	public String describe() { return "杂散变身回调超时、动画中途重建场景与存档重载"; }

	private int expectedGroup;
	private float countdown;

	private JumbleChangeBuff buff() {
		return Dungeon.hero.buff(JumbleChangeBuff.class);
	}

	private boolean recovered() {
		return !Dungeon.hero.animationBusy && !(boolean) Reflect.get(buff(), "changing")
				&& ((JumbleSprite) Dungeon.hero.sprite).group() == buff().currentGroup()
				&& Reflect.get(Dungeon.hero.sprite, "animCallback") == null;
	}

	private void interrupt(H h, boolean reload) {
		h.world(reload ? "变身时存档重载" : "变身时重建场景", () -> {
			// 同一帧触发变身与切换，确保销毁场景发生在渲染线程注册超时计时器之前。
			Reflect.set(buff(), "turnsRemaining", 1f);
			buff().act();
			expectedGroup = buff().currentGroup();
			countdown = Reflect.get(buff(), "turnsRemaining");
			h.check(Dungeon.hero.animationBusy && (boolean) Reflect.get(buff(), "changing")
					&& countdown >= 50, "动画未结束时已经提交变身结果");
			if (reload) {
				try {
					Dungeon.saveAll();
				} catch (IOException ex) {
					throw new AssertionError(ex);
				}
				InterlevelScene.mode = InterlevelScene.Mode.CONTINUE;
				Game.switchScene(InterlevelScene.class);
			} else {
				Game.resetScene();
			}
		});
		h.waitReady();
		h.check(h.get(() -> recovered() && buff().currentGroup() == expectedGroup
				&& Math.abs((float) Reflect.get(buff(), "turnsRemaining") - countdown) <= 1),
				"重建后形态和倒计时一致，已恢复操作");
		h.frames(155);
		h.check(h.get(() -> recovered() && buff().currentGroup() == expectedGroup), "旧回调不会重新变身");
		float before = h.now();
		h.rest(1);
		h.check(h.now() == before + 1 && h.get(this::recovered), "切换后回合正常推进");
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.JUMBLE);
		float start = h.now();
		h.world("暂停精灵使动画无法自行结束", () -> {
			Reflect.set(buff(), "turnsRemaining", 1f);
			Dungeon.hero.sprite.paused = true;
		});
		h.rest(1);
		h.check(h.now() == start + 2 && h.get(() -> recovered() && Dungeon.hero.sprite.paused
				&& (float) Reflect.get(buff(), "turnsRemaining") > 47), "超时解锁只消耗等待和变身的两个回合");
		h.world("恢复精灵", () -> Dungeon.hero.sprite.paused = false);
		h.rest(1);
		h.check(h.now() == start + 3 && h.get(this::recovered), "超时后可以正常行动");
		interrupt(h, false);
		interrupt(h, true);
	}
}
