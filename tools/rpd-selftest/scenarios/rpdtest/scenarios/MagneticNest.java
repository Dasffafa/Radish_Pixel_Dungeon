package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PinCushion;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Lodestone;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagneticNestRoom;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class MagneticNest implements Scenario {

	public String describe() { return "磁矿仅吸落地投武，不改命中、附着、混堆与耐久"; }

	public static class Target extends Rat {
		boolean dodge;
		{ HP = HT = 200; }
		@Override public int defenseSkill(Char attacker) { return dodge ? INFINITE_EVASION : 0; }
		@Override protected boolean act() { spend(TICK); return true; }
	}

	private static int count(int cell, Class<? extends Item> type) {
		Heap heap = Dungeon.level.heaps.get(cell);
		if (heap == null) return 0;
		return heap.items.stream().filter(type::isInstance).mapToInt(Item::quantity).sum();
	}

	public void run(H h) {
		int stone = SideRooms.visit(h, 2, MagneticNestRoom::onThisFloor, Lodestone.class);
		int handle = h.get(() -> SideRooms.device(Lodestone.Handle.class).pos);
		int w = h.get(() -> Dungeon.level.width()), dir = Integer.signum(stone - handle);
		int from = stone - dir*2, to = stone - dir;
		h.placeHero(from-dir);
		h.rest(1);
		SideRooms.overview(h, "nest");
		h.check(h.get(() -> count(stone+3*dir+w, ThrowingKnife.class) == 1 && count(stone-3*dir-2*w, ThrowingKnife.class) == 1),
				"两把线索飞刀散落在吸附范围外");
		h.throwAt(h.give(new ThrowingStone()), from);
		h.rest(1);
		h.check(h.get(() -> count(from, ThrowingStone.class) == 0 && count(to, ThrowingStone.class) == 1),
				"空投后移至内圈");
		ThrowingKnife worn = new ThrowingKnife();
		int box = stone - 2*w;
		h.world("混堆、容器与圈外对照", () -> {
			Reflect.set(worn, "durability", 53f);
			Dungeon.level.drop(worn, from);
			Dungeon.level.drop(new Gold(6), from);
			Dungeon.level.drop(new ThrowingKnife(), box).type = Heap.Type.CHEST;
			Dungeon.level.drop(new ThrowingKnife(), from-dir);
		});
		h.rest(2);
		h.check(h.get(() -> count(from, Gold.class) == 6 && count(from, ThrowingKnife.class) == 0
				&& Dungeon.level.heaps.get(to).items.contains(worn) && Reflect.<Float>get(worn, "durability") == 53f),
				"只吸投武，耐久与混堆非投武不变");
		h.check(h.get(() -> count(box, ThrowingKnife.class) == 1 && count(from-dir, ThrowingKnife.class) == 1),
				"不吸容器和圈外投武");
		int aim = stone+2*dir;
		h.placeHero(aim+dir);
		Target target = h.spawn(new Target(), aim);
		h.world("瞄准磁矿旁目标", Dungeon::observe);
		h.throwAt(h.give(new ThrowingKnife()), aim);
		h.rest(1);
		h.require(h.get(() -> target.buff(PinCushion.class) != null && target.buff(PinCushion.class).projectileCount() == 1
				&& target.HP < target.HT && count(stone+dir, ThrowingKnife.class) == 0), "命中原目标，扎入体内不吸取");
		h.world("解除附着", () -> {
			target.buff(PinCushion.class).detach();
			target.dodge = true;
		});
		h.rest(1);
		h.check(h.get(() -> count(stone+dir, ThrowingKnife.class) == 1), "附着结束后才吸取");
		int hp = target.HP;
		h.throwAt(h.give(new ThrowingStone()), aim);
		h.rest(1);
		h.check(h.get(() -> target.HP == hp && count(stone+dir, ThrowingStone.class) == 1), "闪避后未改变命中结算");
		h.world("移走目标", target::banish);
		h.saveAndReload();
		h.placeHero(handle-dir);
		h.world("看向扳柄", Dungeon::observe);
		SideRooms.open(h, handle);
		h.screenshot("lever");
		h.chooseOption(1);
		h.frames(4);
		h.check(h.get(() -> SideRooms.device(Lodestone.class) != null), "取消后保留磁性");
		SideRooms.operate(h, handle);
		h.saveAndReload();
		h.world("断磁后放入投石", () -> Dungeon.level.drop(new ThrowingStone(), from));
		h.rest(2);
		h.check(h.get(() -> SideRooms.device(Lodestone.class) == null && SideRooms.device(Lodestone.Handle.class) == null
				&& count(from, ThrowingStone.class) == 1), "断磁永久生效");
	}
}
