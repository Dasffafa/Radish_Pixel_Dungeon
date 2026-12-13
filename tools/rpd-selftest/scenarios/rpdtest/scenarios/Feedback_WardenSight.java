package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warden;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WardenPrototype;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.Reflect;

import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_WardenSight implements Scenario {

	@Override
	public String describe() {
		return "典狱长在当前视野内选择最近的停机原型机，致盲或遮挡时不隔障锁定";
	}

	private WardenPrototype choose(Warden warden) {
		Dungeon.level.updateFieldOfView(warden, warden.fieldOfView);
		return Reflect.call(warden, "nearestInactivePrototype", new Class<?>[0]);
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		Warden warden = h.spawn(new Warden(), Arena.c(10, 5));
		WardenPrototype near = h.spawn(new WardenPrototype(100), Arena.c(13, 5));
		WardenPrototype far = h.spawn(new WardenPrototype(175), Arena.c(5, 5));
		int obstacle = Arena.c(11, 5);
		h.world("遮挡较近的原型机", () -> {
			warden.fieldOfView = new boolean[Dungeon.level.length()];
			h.check(choose(warden) == near, "无遮挡优先近处机体");
			Level.set(obstacle, Terrain.HIGH_GRASS);
			h.check(choose(warden) == far, "高草挡住近处目标时选远处可见目标");
			Level.set(obstacle, Terrain.WALL);
			h.check(choose(warden) == far, "不能隔墙选机");
			Level.set(obstacle, Terrain.EMPTY);
			SmokeScreen smoke = Blob.seed(obstacle, 20, SmokeScreen.class);
			h.check(choose(warden) == far, "暗夜迷雾同样遮挡视野");
			smoke.clear(obstacle);
			Buff.affect(warden, Blindness.class, 5f);
			h.require(warden.buff(Blindness.class) != null, "致盲生效");
			h.check(choose(warden) == null, "致盲后不锁定远处机体");
			Buff.detach(warden, Blindness.class);
			h.check(choose(warden) == near, "视野恢复后重新选择");
			Level.set(obstacle, Terrain.HIGH_GRASS);
		});
		h.rest(1);
		h.check(h.get(() -> warden.pos % Dungeon.level.width() < 10), "实际行动朝可见的西侧机体移动");
	}
}
