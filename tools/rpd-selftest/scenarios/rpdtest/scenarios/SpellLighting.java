package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.effects.AtmosphericLight;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfPrismaticLight;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.Arena.c;

public class SpellLighting implements Scenario {

	private static final int FROM = c(7, 9), TO = c(13, 9);

	public String describe() { return "弹道、射线与电弧的地面光影、可见范围、复用和施法回调"; }

	private AtmosphericLight light() { return Reflect.get(Game.scene(), "lighting"); }
	private int count() { return Reflect.get(light(), "glowCount"); }
	private float firstX() { return Reflect.<float[]>get(light(), "glowX")[0]; }
	private float power() { return Reflect.<float[]>get(light(), "glowPower")[0]; }

	private long lightning(H h, Group group, int strength) {
		SPDSettings.ambientLight(strength);
		int[] calls = {0};
		Random.pushGenerator(145);
		try {
			Lightning fx = new Lightning(FROM, TO, () -> calls[0]++);
			group.add(fx);
			light().update();
			fx.update();
			h.check(strength == 0 ? count() == 0 : count() >= 6, "电弧分段，档位 " + strength);
			for (int i = 0; i < 30 && fx.exists; i++) fx.update();
			h.check(!fx.exists && calls[0] == 1, "电弧只回调一次");
			return Random.Long();
		} finally {
			Random.popGenerator();
		}
	}

	private void projectiles(H h) {
		Group group = new Group();
		Dungeon.hero.sprite.parent.add(group);
		float dt = Game.elapsed;
		try {
			Game.elapsed = 1f / 60;
			h.check(lightning(h, group, 0) == lightning(h, group, 2), "光影开关不改变电弧的随机序列");
			int[] calls = {0};
			MagicMissile fx = new MagicMissile();
			fx.reset(MagicMissile.FIRE, FROM, TO, () -> calls[0]++);
			light().update();
			fx.update();
			h.check(count() == 0, "游离特效不渗入场景");
			group.add(fx);
			group.visible = false;
			fx.update();
			h.check(count() == 0, "父容器隐藏时不发光");
			group.visible = true;
			fx.update();
			h.check(count() == 1, "弹道中心有一个光斑");
			float x = firstX();
			light().update();
			fx.update();
			h.check(count() == 1 && firstX() > x, "光斑跟随投射物移动");
			for (int i = 0; i < 120 && calls[0] == 0; i++) {
				light().update();
				fx.update();
			}
			h.check(count() == 0 && calls[0] == 1, "命中后不残留亮斑，弹道只回调一次");
			fx.reset(MagicMissile.SPECK + Speck.STAR, FROM, TO, null);
			fx.update();
			h.check(count() == 0, "复用为普通粒子时不会残留火光");
			fx.reset(MagicMissile.FROST, FROM, TO, null);
			boolean visible = Dungeon.level.heroFOV[FROM];
			try {
				Dungeon.level.heroFOV[FROM] = false;
				fx.update();
				h.check(count() == 0, "暗处投射物不向相邻可见格漏光");
			} finally {
				Dungeon.level.heroFOV[FROM] = visible;
			}
			for (int i = 0; i < 16; i++) {
				fx.reset(MagicMissile.FIRE_CONE, FROM, TO, null);
				fx.update();
			}
			h.check(count() == 1, "重叠扇形只留一个光斑");

			fx.killAndErase();
			light().update();
			PointF hit = DungeonTilemap.tileCenterToWorld(TO);
			Lightning.strike(group, hit);
			group.update();
			h.check(count() == 1 && Math.abs(firstX() - hit.x) < 0.5f, "三道天雷只照到落点，天空没有地面光路");
			light().update();

			Beam beam = new Beam.LightRay(DungeonTilemap.raisedTileCenterToWorld(FROM),
					DungeonTilemap.raisedTileCenterToWorld(TO));
			group.add(beam);
			light().update();
			beam.update();
			h.check(count() >= 7, "光束从起点延伸至落点");
			float start = power();
			light().update();
			beam.update();
			h.check(power() < start, "地面光随射线变淡");
			beam.hardlight(0x66B3FF);
			light().update();
			beam.update();
			h.check(Reflect.<int[]>get(light(), "glowColor")[0] == 0x66B3FF, "水晶射线的地面光沿用染色");
			for (int i = 0; i < 80 && beam.exists; i++) {
				light().update();
				beam.update();
			}
			h.check(!beam.exists && count() == 0, "射线消失即停止照明");
		} finally {
			Game.elapsed = dt;
			group.killAndErase();
			group.destroy();
		}
	}

	public void run(H h) {
		Arena.start(h);
		int old = h.get(SPDSettings::ambientLight);
		try {
			h.world("逐帧核对并保留外部计时", () -> projectiles(h));
			h.frames(3);
			for (Wand wand : new Wand[]{new WandOfMagicMissile(), new WandOfPrismaticLight(), new WandOfFireblast()}) {
				h.give(wand);
				int charges = wand.curCharges;
				float now = h.now();
				H.Status status = h.zap(wand, c(15, 10));
				h.check(status == H.Status.READY && wand.curCharges < charges && h.now() > now,
						wand.getClass().getSimpleName() + " 扣充能并归还行动权");
			}
			h.frames(70);
			h.check(h.get(() -> count() == 0), "施法后地面恢复");
		} finally {
			h.get(() -> { SPDSettings.ambientLight(old); return null; });
		}
	}
}
