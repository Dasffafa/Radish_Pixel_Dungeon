package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RipperDemon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Scorpio;
import com.shatteredpixel.shatteredpixeldungeon.items.DogLeg;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GatewayTrap;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class DogLegLure implements Scenario {

	public String describe() {
		return "狗腿落地后的第一动、接触消耗、诱饵选取、存读与无法到达时的回退";
	}

	private static boolean active(int cell) {
		Heap heap = Dungeon.level.heaps.get(cell);
		if (heap == null) return false;
		for (Item item : heap.items) {
			if (item instanceof DogLeg && ((DogLeg) item).lure != null) return true;
		}
		return false;
	}

	private static void clearMobs(H h) {
		h.world("清空测试场怪物", () -> {
			for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
				mob.destroy();
				if (mob.sprite != null) mob.sprite.killAndErase();
			}
		});
	}

	public static class Attacker extends Rat {
		int attacks;
		@Override
		protected boolean doAttack(Char enemy) {
			attacks++;
			return super.doAttack(enemy);
		}
	}

	public void run(H h) {
		Arena.start(h);
		int cell = Arena.c(10, 7);
		Mob[] pack = {new Rat(), new DM100(), new Rat(), new Rat()};
		int[] starts = {Arena.c(11, 10), Arena.c(7, 10), Arena.c(13, 9), Arena.c(11, 9)};
		String[] kinds = {"贴脸", "远程", "追击", "刚醒的"};
		for (int k = 0; k < pack.length; k++) {
			Mob m = pack[k];
			m.state = k == 3 ? m.SLEEPING : m.HUNTING;
			h.spawn(m, starts[k]);
		}
		DogLeg spare = new DogLeg();
		h.world("落点已有一根普通狗腿", () -> Dungeon.level.drop(spare, cell));
		int hp = h.get(() -> Dungeon.hero.HP);
		h.throwAt(h.give(new DogLeg()), cell);
		h.world("实际投掷后第一动", () -> {
			h.require(active(cell), "狗腿已落地");
			for (int k = 0; k < pack.length; k++) {
				h.check(Dungeon.level.distance(pack[k].pos, cell) < Dungeon.level.distance(starts[k], cell),
						kinds[k] + "敌人第一步就靠近诱饵");
			}
			h.check(Dungeon.hero.HP == hp, "第一动不攻击英雄");
		});
		h.rest(1);
		h.world("到达当回合", () -> {
			Char reached = Actor.findChar(cell);
			h.check(reached instanceof Mob && !active(cell), "踩到立即消耗，无须额外等一回合");
			h.check(reached instanceof Mob && ((Mob) reached).getEnemy() == null, "第一只怪失去追击目标");
			Heap heap = Dungeon.level.heaps.get(cell);
			h.check(heap != null && heap.size() == 1 && heap.items.contains(spare), "保留同格未扔的狗腿");
		});

		clearMobs(h);
		int east = Arena.c(12, 6), west = Arena.c(6, 8);
		h.throwAt(h.give(new DogLeg()), east);
		h.throwAt(h.give(new DogLeg()), west);
		h.saveAndReload();
		h.world("存读后选取落点", () -> {
			h.require(active(east) && active(west), "存读保留两根独立诱饵");
			Rat probe = new Rat();
			probe.pos = Arena.c(10, 8);
			h.check(probe.nearestLure() == east, "同时在范围内时选更近的一根");
			probe.pos = Arena.c(17, 6);
			h.check(probe.nearestLure() == east, "恰好五格仍生效");
			probe.pos++;
			h.check(probe.nearestLure() == -1, "六格外不生效");
			probe.pos = west;
			probe.alignment = Char.Alignment.ALLY;
			h.check(probe.nearestLure() == -1, "友军不受吸引");
			Dungeon.level.occupyCell(probe);
			h.check(active(west), "友军经过不消耗");
		});
		Scorpio scorpion = new Scorpio();
		scorpion.state = scorpion.HUNTING;
		h.spawn(scorpion, Arena.c(13, 10));
		Rat passive = Arena.dummy(h, Arena.c(6, 9));
		h.rest(1);
		h.check(h.get(() -> Dungeon.level.distance(scorpion.pos, east) == 3), "会拉开距离的远程怪也向诱饵走");
		h.check(h.get(() -> passive.pos == Arena.c(6, 9) && passive.state == passive.PASSIVE),
				"被动单位仍保持被动");
		clearMobs(h);
		h.world("移除旧的诱饵物堆", () -> {
			Dungeon.level.heaps.get(east).destroy();
			Dungeon.level.heaps.get(west).destroy();
		});
		int occupied = Arena.c(10, 9);
		Attacker r = new Attacker();
		r.state = r.HUNTING;
		h.spawn(r, occupied);
		h.throwAt(h.give(new DogLeg()), occupied);
		h.check(h.get(() -> !active(occupied)), "直接投到敌人脚下时即刻消耗");
		h.check(h.get(() -> r.attacks == 0 && r.getEnemy() == null), "原地吃掉的同一动不再攻击");
		h.rest(1);
		h.check(h.get(() -> r.attacks == 1), "下一动可以重新发现英雄");
		clearMobs(h);

		Rat dormant = Arena.dummy(h, occupied);
		h.throwAt(h.give(new DogLeg()), occupied);
		h.check(h.get(() -> dormant.state == dormant.PASSIVE && active(occupied)),
				"直投不唤醒被动单位，也不强制它吃掉诱饵");
		clearMobs(h);
		h.world("检查诱饵占格", () -> {
			Scorpio probe = new Scorpio();
			probe.pos = Arena.c(10, 12);
			int before = Dungeon.hero.pos;
			Dungeon.hero.pos = occupied;
			try {
				h.check(probe.nearestLure() == -1, "不追英雄脚下无法吃到的诱饵");
			} finally {
				Dungeon.hero.pos = before;
			}
			h.check(probe.nearestLure() == occupied, "英雄走开后重新生效");
			Dungeon.level.heaps.get(occupied).destroy();
		});

		RipperDemon ripper = new RipperDemon();
		ripper.state = ripper.HUNTING;
		h.spawn(ripper, Arena.c(11, 10));
		Guard guard = new Guard();
		guard.state = guard.HUNTING;
		h.spawn(guard, Arena.c(7, 10));
		h.throwAt(h.give(new DogLeg()), cell);
		h.check(h.get(() -> Dungeon.level.distance(ripper.pos, cell) < 3), "撕裂者未蓄跳时先靠近诱饵");
		h.check(h.get(() -> Dungeon.level.distance(guard.pos, cell) < 3 && !(boolean) Reflect.get(guard, "chainsUsed")),
				"守卫优先靠近诱饵，不先拉英雄");
		h.world("技能已经蓄力", () -> {
			Goo goo = new Goo();
			goo.state = goo.HUNTING;
			Reflect.set(goo, "pumpedUp", 2);
			h.check(!goo.canTakeBait(), "黏咕蓄力时不能被脚下的诱饵打断");
			Reflect.set(ripper, "leapPos", Dungeon.hero.pos);
			h.check(!ripper.canTakeBait(), "已经瞄准的跳跃不会被诱饵抢走");
			Dungeon.level.heaps.get(cell).destroy();
		});
		clearMobs(h);

		int trap = Arena.c(10, 6), exit = Arena.c(16, 15);
		GatewayTrap gateway = new GatewayTrap();
		DogLeg unthrown = new DogLeg();
		h.world("预留物堆并固定虫洞出口", () -> {
			Reflect.set(gateway, "telePos", exit);
			Dungeon.level.drop(unthrown, trap);
		});
		h.placeTrap(gateway, trap);
		Rat passenger = new Rat();
		passenger.state = passenger.HUNTING;
		h.spawn(passenger, trap + 1);
		h.throwAt(h.give(new DogLeg()), trap);
		h.check(h.get(() -> Dungeon.level.heaps.get(trap) != null
				&& Dungeon.level.heaps.get(trap).items.contains(unthrown) && !active(trap)),
				"虫洞传走诱饵后原格普通掉落仍保留");
		h.check(h.get(() -> !active(exit) && Dungeon.level.distance(passenger.pos, exit) <= 1),
				"同次压格传走诱饵和敌人，接触后不会重新挂回诱饵");
		clearMobs(h);

		h.fillTerrain(12, 1, 12, 19, Terrain.CHASM);
		int far = Arena.c(13, 10);
		Attacker blocked = new Attacker();
		blocked.state = blocked.HUNTING;
		h.spawn(blocked, Arena.c(10, 11));
		h.throwAt(h.give(new DogLeg()), far);
		h.check(h.get(() -> active(far) && blocked.nearestLure() == far && blocked.attacks == 1),
				"隔着不可绕行的深渊时仍能正常攻击，不会被永久定住");
	}
}
