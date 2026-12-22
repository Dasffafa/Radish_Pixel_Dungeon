package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Drake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.noosa.Game;
import java.io.IOException;
import rpdtest.H;
import rpdtest.Scenario;

public class DrakePending implements Scenario {
	public String describe() { return "亚龙出土已触发但动画未回调时读档，只结算一次"; }

	public void run(H h) {
		Arena.start(h);
		int origin = Arena.c(13, 10);
		Drake drake = h.spawn(new Drake(), origin);
		Rat rat = Arena.dummy(h, origin + 1);
		h.world("发起出土后立即保存并重载", () -> {
			drake.stopHiding();
			h.require(rat.pos == origin + 1 && rat.HP == rat.HT, "保存时未结算土石");
			try {
				Dungeon.saveAll();
			} catch (IOException e) {
				throw new RuntimeException(e);
			}
			InterlevelScene.mode = InterlevelScene.Mode.CONTINUE;
			Game.switchScene(InterlevelScene.class);
		});
		h.waitReady();
		h.closeWindows();
		h.frames(25);
		h.waitReady();
		Rat restored = h.get(() -> (Rat)Dungeon.level.mobs.stream().filter(m -> m instanceof Rat).findFirst().orElseThrow());
		h.check(h.get(() -> restored.pos == origin + 3 && restored.HP < restored.HT), "读档后补齐伤害和两格击退");
		h.check(h.get(() -> Actor.findChar(origin) instanceof Drake && Actor.findChar(origin).cooldown() == 2f),
				"亚龙只消耗一次两回合，英雄仍可行动");
		// 第一只老鼠已被推到爆发范围外，用贴身的新目标检验是否重复结算。
		int adjacent = origin + Arena.W;
		Rat fresh = Arena.dummy(h, adjacent);
		int hp = h.get(() -> fresh.HP);
		h.saveAndReload();
		h.check(h.get(() -> Actor.findChar(adjacent) instanceof Rat && Actor.findChar(adjacent).HP == hp),
				"后续重载不重复结算");
	}
}
