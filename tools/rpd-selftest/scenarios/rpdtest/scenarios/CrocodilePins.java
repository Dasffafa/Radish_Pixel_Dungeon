package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PinCushion;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.ChillingDart;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.CrocodileDive.*;
import static rpdtest.scenarios.RegionBossSupport.*;

public class CrocodilePins implements Scenario {

	public String describe() { return "既有中矢、引发下潜的飞刀、潜伏读档与复活保留、出水击杀回收"; }

	private int pins(SewerCrocodile boss) {
		PinCushion stuck = boss.buff(PinCushion.class);
		return stuck == null ? 0 : stuck.projectileCount();
	}

	@Override
	public void run(H h) {
		int step = pool(h);
		SewerCrocodile boss = h.get(() -> find(SewerCrocodile.class));
		int id = h.get(boss::id);
		int origin = boss.pos;
		int knifeCount = h.get(() -> items(ThrowingKnife.class));
		int darts = h.get(() -> items(Dart.class));
		ThrowingKnife knife = h.give(new ThrowingKnife());
		h.world("在同一条水道中准备既有中矢", () -> {
			Level.set(origin, Terrain.WATER);
			Level.set(origin + 3*step, Terrain.EMPTY);
			Level.set(Dungeon.hero.pos, Terrain.EMPTY);
			Dart dart = new Dart();
			dart.quantity(1);
			Buff.affect(boss, PinCushion.class).stick(dart);
			Reflect.set(Dungeon.hero, "attackSkill", 100000);
			boss.time = Actor.now() + 1.25f;
		});
		h.throwAt(knife, origin);
		h.world("命中立即潜水", () -> {
			h.require(hidden() && !boss.isActive() && Actor.findById(id) == boss, "潜水后不占目标格");
			h.check(pins(boss) == 2 && items(ThrowingKnife.class) == knifeCount, "原飞镖和本次飞刀均留在身上");
		});
		h.saveAndReload();
		h.world("水下读档和普通十字架保留清单", () -> {
			SewerCrocodile resumed = (SewerCrocodile) Actor.findById(id);
			h.check(resumed != null && pins(resumed) == 2 && hidden(), "潜伏时读档仍有两枚投武");
			int saved = 0;
			for (Item item : Dungeon.level.getItemsToPreserveFromSealedResurrect()) {
				if (item instanceof Dart || item instanceof ThrowingKnife) saved += item.quantity();
			}
			h.check(saved == knifeCount + darts + 2, "封层复活保留两枚投武且不重复");
		});
		advance(h, 2);
		h.world("出水并击败", () -> {
			SewerCrocodile resumed = find(SewerCrocodile.class);
			h.require(resumed != null && !hidden(), "已出水");
			h.check(pins(resumed) == 2, "出水不会清空中矢");
			hit(resumed, 500);
			h.check(items(ThrowingKnife.class) == knifeCount + 1 && items(Dart.class) == darts + 1,
					"击杀后各掉落一次");
		});

		int dir = resetPool(h);
		SewerCrocodile other = h.get(() -> find(SewerCrocodile.class));
		ChillingDart tipped = h.give(new ChillingDart());
		h.world("最后一次使用的涂药飞镖", () -> {
			Level.set(other.pos, Terrain.WATER);
			Level.set(other.pos + 3*dir, Terrain.EMPTY);
			Level.set(Dungeon.hero.pos, Terrain.EMPTY);
			Reflect.set(tipped, "durability", 1f);
			Reflect.set(Dungeon.hero, "attackSkill", 100000);
			other.time = Actor.now() + 1.25f;
		});
		h.throwAt(tipped, other.pos);
		h.world("药效耗尽", () -> {
			h.require(hidden() && pins(other) == 1, "药镖耗尽后只留一枚");
			h.check(other.buff(PinCushion.class).getStuckItems().get(0).getClass() == Dart.class,
					"只回收普通飞镖");
		});
	}
}
