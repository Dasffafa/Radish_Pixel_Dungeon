package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warden;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WardenPrototype;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnakeSprite;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class WardenSparks implements Scenario {
	public String describe() { return "两台停机原型机间标出唤醒目标，隐藏、读档和玩家接管"; }

	private void checkSpark(H h, Warden w, WardenPrototype p, boolean visible) {
		h.world("单帧检查是否触发电火花", () -> {
			Reflect.set(w.sprite, "sparkDelay", 0f);
			boolean wasVisible = p.sprite.visible;
			p.sprite.visible = visible;
			w.sprite.update();
			float delay = Reflect.get(w.sprite, "sparkDelay");
			p.sprite.visible = wasVisible;
			h.check((delay > 0) == (visible && w.activationTarget() == p), "只在目标可见且正在唤醒时发出火花");
		});
	}

	public void run(H h) {
		Arena.start(h);
		Warden warden = h.spawn(new Warden(), Arena.c(12, 10));
		WardenPrototype target = h.spawn(new WardenPrototype(175), Arena.c(12, 9));
		WardenPrototype other = h.spawn(new WardenPrototype(100), Arena.c(12, 11));
		h.world("典狱长开始唤醒上方的 DM-175", () -> {
			Dungeon.observe();
			Reflect.call(warden, "advanceActivation", new Class<?>[]{WardenPrototype.class}, target);
			h.check(warden.activationTarget() == target && other.isInactive(), "唤醒的是指定目标");
		});
		h.frames(8);
		h.require(h.get(() -> warden.sprite.visible && target.sprite.visible), "典狱长与原型机可见");
		checkSpark(h, warden, target, false);
		checkSpark(h, warden, target, true);
		h.frames(7);
		h.screenshot("charging");
		h.world("切换蛇咬外观后读档", () -> Dungeon.challenges |= Challenges.SNAKE_BITE);
		h.saveAndReload();
		Warden restored = h.get(() -> (Warden) Actor.findChar(Arena.c(12, 10)));
		WardenPrototype machine = h.get(() -> (WardenPrototype) Actor.findChar(Arena.c(12, 9)));
		h.require(restored != null && machine != null, "恢复首领与原型机");
		h.require(h.get(() -> restored.sprite instanceof SnakeSprite), "实际使用蛇咬替换的精灵");
		h.check(h.get(() -> restored.activationTarget() == machine && machine.isInactive()
				&& Reflect.<Integer>get(restored, "activatingTurnsLeft") == 3), "读档后立即恢复提示，不推进唤醒时间");
		checkSpark(h, restored, machine, true);
		h.frames(7);
		h.screenshot("reload");
		h.world("玩家先行接管", () -> {
			machine.activateByHero();
			h.check(restored.activationTarget() == null && machine.isHeroAlly(), "无需等到下一回合就停止提示");
		});
		checkSpark(h, restored, machine, true);
		h.frames(35);
		h.screenshot("ally");
	}
}
