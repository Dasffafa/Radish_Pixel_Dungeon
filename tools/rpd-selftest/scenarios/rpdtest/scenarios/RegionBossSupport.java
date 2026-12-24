package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.*;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Gizmo;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;

final class RegionBossSupport {
	private RegionBossSupport() {}

	static <T extends Mob> T find(Class<T> type) {
		return Dungeon.level.mobs.stream().filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
	}

	static int items(Class<? extends Item> type) {
		int n = 0;
		for (Heap heap : Dungeon.level.heaps.valueList()) {
			for (Item item : heap.items) if (type.isInstance(item)) n += item.quantity();
		}
		return n;
	}

	static void move(H h, int cell) {
		h.placeHero(cell);
		h.world("观察首领", () -> {
			Dungeon.observe();
			Camera.main.snapTo(Dungeon.hero.sprite.center());
			for (Mob mob : Dungeon.level.mobs) mob.sprite.visible = Dungeon.level.heroFOV[mob.pos];
		});
		h.frames(3);
	}

	static void advance(H h, float turns) {
		h.input("经过 " + turns + " 回合", () -> Dungeon.hero.spendAndNext(turns));
		h.waitReady();
		h.frames(5);
	}

	static int marks() {
		List<Gizmo> members = Reflect.get(Dungeon.hero.sprite.parent, "members");
		int n = 0;
		for (Gizmo mark : members) if (mark instanceof TargetedCell && mark.alive && mark.visible) n++;
		return n;
	}

	static void hit(Char enemy, int amount) {
		enemy.damage(DamageInfo.of(amount, DamageType.PHYSICAL_NO_ARMOR, Dungeon.hero, Dungeon.hero));
	}

	static String pending(ChargingBoss boss) {
		return String.valueOf((Object) Reflect.get(boss, "pending"));
	}
}
