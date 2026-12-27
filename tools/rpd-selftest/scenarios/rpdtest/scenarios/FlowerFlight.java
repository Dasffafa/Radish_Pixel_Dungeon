package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.events.HitCheckEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Gizmo;
import com.watabou.utils.SparseArray;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.ArrayList;
import java.util.List;

public class FlowerFlight implements Scenario {
	@Override public String describe() { return "火球接触目标后才显示跳字，接触草时才改变地形"; }

	private static boolean dodge;

	private static void aim(HitCheckEvent e) {
		if (!(e.getAttacker() instanceof FireCrystalFlower)) return;
		if (dodge) e.forceMiss(); else e.forceHit();
	}

	private static boolean flying(FireCrystalFlower flower) {
		List<Gizmo> sprites = Reflect.get(flower.sprite.parent, "members");
		for (Gizmo s : sprites) if (s instanceof MagicMissile && ((MagicMissile)s).on) return true;
		return false;
	}

	private static int count(String text) {
		SparseArray<ArrayList<FloatingText>> stacks = Reflect.getStatic(FloatingText.class, "stacks");
		ArrayList<FloatingText> texts = stacks.get(Dungeon.hero.pos);
		int n = 0;
		if (texts != null) for (FloatingText t : texts) if (t.alive && text.equals(t.text())) n++;
		return n;
	}

	@Override public void run(H h) {
		Arena.start(h);
		FireCrystalFlower flower = h.spawn(new FireCrystalFlower(), Arena.c(17, 10));
		h.world("目标站在水里，不受燃烧跳字干扰", () -> {
			flower.state = flower.PASSIVE;
			Camera.main.snapTo(DungeonTilemap.tileCenterToWorld(Arena.c(13, 10)));
			Level.set(Dungeon.hero.pos, Terrain.WATER);
			EventManager.registerSubscriber(HitCheckEvent.class, FlowerFlight.class, "aim", 0);
		});
		try {
			for (boolean miss : new boolean[]{false, true}) {
				h.timeScale(0.25f);
				int hp = h.get(() -> Dungeon.hero.HP);
				h.world("射弹起飞", () -> {
					dodge = miss;
					flower.damage(DamageInfo.physical(1, Dungeon.hero, new Dart()));
					h.require(flying(flower), "反击射弹可见");
				});
				h.frames(24);
				String label = h.get(() -> miss ? Dungeon.hero.defenseVerb() : Integer.toString(hp - Dungeon.hero.HP));
				h.check(h.get(() -> flying(flower) && count(label) == 0), "飞行中无提前跳字 " + label);
				h.screenshot(miss ? "miss-in-flight" : "hit-in-flight");
				h.require(h.waitUntil(() -> !flying(flower), 600), "射弹抵达");
				h.frames(3);
				h.check(h.get(() -> count(label) == 1 && Dungeon.hero.buff(Burning.class) == null
						&& (miss ? hp == Dungeon.hero.HP : hp - Dungeon.hero.HP >= 2 && hp - Dungeon.hero.HP <= 4)),
						"落点只显示一次 " + label);
				h.screenshot(miss ? "miss-on-impact" : "hit-on-impact");
				h.timeScale(5);
				h.frames(24);
			}

			int grass = Arena.c(12, 10);
			h.timeScale(0.5f);
			h.world("早于后续角色行动处理落点", () -> {
				Level.set(grass, Terrain.HIGH_GRASS);
				flower.damage(DamageInfo.physical(1, Dungeon.hero, new Dart()));
				h.require(flying(flower) && Dungeon.level.map[grass] == Terrain.HIGH_GRASS
						&& Blob.volumeAt(grass, Fire.class) == 0, "飞行时不能提前点火");
			});
			float time = h.get(Actor::now);
			h.rest(1);
			h.check(h.get(() -> !flying(flower) && Dungeon.level.map[grass] == Terrain.GRASS
					&& Blob.volumeAt(grass, Fire.class) > 0 && Actor.now() == time + 1),
					"下一次英雄行动前已落地且没有额外耗时");
			h.world("不可见的落点不等待动画", () -> {
				Level.set(grass, Terrain.FURROWED_GRASS);
				flower.sprite.visible = Dungeon.level.heroFOV[grass] = false;
				flower.damage(DamageInfo.physical(1, Dungeon.hero, new Dart()));
				h.check(!flying(flower) && Dungeon.level.map[grass] == Terrain.GRASS, "视野外同步完成");
			});
		} finally {
			EventManager.unregister(FlowerFlight.class);
		}
	}
}
