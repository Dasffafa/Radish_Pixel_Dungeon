package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultRat;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.noosa.tweeners.AlphaTweener;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class VaultFootsteps implements Scenario {
	public String describe() { return "宝库脚步残影、可达格和范围"; }

	public void run(H h) {
		Arena.start(h);
		h.fillTerrain(12, 9, 12, 11, Terrain.WALL);
		VaultRat guard = h.spawn(new VaultRat(), Arena.c(15, 10));
		Rat normal = h.spawn(new Rat(), Arena.c(15, 11));
		int edge = Arena.c(16, 10);
		h.world("六格内隔墙巡逻", () -> {
			h.require(!Dungeon.level.heroFOV[edge], "目标在视野外");
			Dungeon.level.visited[edge] = false;
			guard.move(edge);
			normal.move(Arena.c(16, 11));
			h.check(Dungeon.level.visited[edge] && !Dungeon.level.heroFOV[edge], "只探索可达落点，不开视野");
		});
		h.frames(2);
		AlphaTweener fade = h.get(() -> Reflect.get(guard.sprite, "patrolFade"));
		h.require(fade != null && fade.image != guard.sprite, "有独立残影");
		h.check(h.get(() -> !guard.sprite.visible && !guard.sprite.isMoving
				&& Reflect.get(normal.sprite, "patrolFade") == null), "不显示本体、不阻塞、普通怪无残影");
		h.screenshot("vault-step");
		h.frames(150);
		h.check(h.get(() -> fade.image.parent == null && Reflect.get(guard.sprite, "patrolFade") == null), "淡出清理");
		h.world("超过六格", () -> {
			Dungeon.level.visited[edge+1] = false;
			guard.move(edge+1);
			h.check(!Dungeon.level.visited[edge+1], "七格未探索");
		});
		h.frames(2);
		h.check(h.get(() -> Reflect.get(guard.sprite, "patrolFade") == null), "七格无残影");
		h.world("传送", () -> guard.move(edge, false));
		h.frames(2);
		h.check(h.get(() -> Reflect.get(guard.sprite, "patrolFade") == null), "传送无残影");
		h.fillTerrain(12, 1, 12, 19, Terrain.WALL);
		h.world("不可达格", () -> {
			Dungeon.level.visited[edge-1] = false;
			guard.move(edge-1);
			h.check(!Dungeon.level.visited[edge-1], "不揭开隔绝地形");
		});
		h.frames(2);
		h.check(h.get(() -> Reflect.get(guard.sprite, "patrolFade") != null), "仍能听到近处脚步");
		h.world("回到视野", () -> guard.move(Arena.c(11, 10), false));
		h.frames(3);
		h.check(h.get(() -> guard.sprite.visible && Reflect.get(guard.sprite, "patrolFade") == null), "重回视野立即取消残影");
	}
}
