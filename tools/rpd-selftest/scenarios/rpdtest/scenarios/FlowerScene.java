package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.Game;
import com.watabou.noosa.Scene;
import rpdtest.H;
import rpdtest.Scenario;

public class FlowerScene implements Scenario {
	public String describe() { return "火球飞行中重建同层场景，点火和交还行动各一次"; }

	public void run(H h) {
		Arena.start(h);
		FireCrystalFlower flower = h.spawn(new FireCrystalFlower(), Arena.c(17, 10));
		Level level = h.get(() -> Dungeon.level);
		Scene scene = h.get(Game::scene);
		int cell = Arena.c(12, 10);
		h.timeScale(0.1f);
		h.input("发射火球，等待飞行", () -> {
			Level.set(cell, Terrain.HIGH_GRASS);
			flower.state = flower.PASSIVE;
			flower.sprite.visible = true;
			flower.damage(DamageInfo.physical(1, Dungeon.hero, new Dart()));
			Dungeon.hero.spendAndNext(1f);
		});
		h.frames(5);
		h.get(() -> {
			h.require(!Dungeon.hero.ready && level.map[cell] == Terrain.HIGH_GRASS, "场景重建前尚未落地");
			Game.resetScene();
			return null;
		});
		h.require(h.waitUntil(() -> Game.scene() != scene && Game.scene() instanceof GameScene, 240), "场景已重建");
		h.timeScale(3f);
		h.checkFatal(h.waitUntil(() -> Dungeon.hero.ready, 240), "重建后无需旧动画回调即可行动");
		h.waitReady();
		int fire = h.get(() -> Blob.volumeAt(cell, Fire.class));
		h.check(h.get(() -> Dungeon.level == level && level.map[cell] == Terrain.GRASS && Actor.now() == 1f)
				&& fire == 3, "本层已点燃一次，过一回合火量 " + fire);
		h.rest(1);
		h.check(h.get(() -> Blob.volumeAt(cell, Fire.class) == 2), "下一回合火量正常递减");
	}
}
