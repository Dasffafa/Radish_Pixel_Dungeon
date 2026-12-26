package rpdtest.scenarios;

import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalMimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import rpdtest.Reflect;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.Random;
import com.shatteredpixel.shatteredpixeldungeon.items.Honeypot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bee;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GatewayTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GuardianTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GuardianTrap.Guardian;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TeleportationTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import rpdtest.H;
import rpdtest.Scenario;

public class CardGuardians implements Scenario {
	public String describe() { return "卡牌与普通守卫者掉落一致，传送找不到落点时不吞物品"; }

	private Guardian guard() {
		for (Mob mob : Dungeon.level.mobs) if (mob instanceof Guardian) return (Guardian)mob;
		return null;
	}

	private void summon(H h, boolean card) {
		h.world("召唤守卫者", () -> {
			int depth = Dungeon.depth;
			try {
				Dungeon.depth = Dungeon.layout.at(12);
				Trap trap = new GuardianTrap().set(Arena.c(12, 10));
				trap.fromJokerCard = card;
				trap.activate();
				h.require(guard() != null && guard().weapon() != null, "仍携带武器");
			} finally {
				Dungeon.depth = depth;
			}
		});
	}

	private void defeat(H h, boolean card) {
		h.world("检查死亡掉落", () -> {
			Guardian mob = guard();
			int pos = mob.pos;
			h.require(Dungeon.level.heaps.get(pos) == null, "落点原本为空");
			mob.die(Dungeon.hero);
			Heap heap = Dungeon.level.heaps.get(pos);
			h.check(heap != null && heap.items.stream().anyMatch(i -> i instanceof Weapon),
					card ? "陷阱卡召唤物读档后照常掉武器" : "天然守卫者照常掉武器");
		});
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		summon(h, true);
		h.saveAndReload();
		defeat(h, true);
		summon(h, false);
		defeat(h, false);
		checkHoneypots(h);
		gateChain(h);
		stolenPots(h);
		escaped(h);
		h.world("没有合法传送落点", () -> {
			Level original = Dungeon.level;
			int pos = Arena.c(4, 4);
			Food[] items = { new Food(), new Food() };
			for (int i = 0; i < items.length; i++) original.drop(items[i], pos + i * 4);
			Level blocked = new SewerLevel() {
				@Override public int randomRespawnCell(Char ch) { return -1; }
			};
			blocked.heaps = original.heaps;
			try {
				Dungeon.level = blocked;
				Trap[] traps = {new TeleportationTrap(), new GatewayTrap()};
				for (int i = 0; i < traps.length; i++) {
					int cell = pos + i * 4;
					Heap heap = blocked.heaps.get(cell);
					traps[i].set(cell).activate();
					h.check(blocked.heaps.get(cell) == heap && heap.peek() == items[i], "无落点原物不丢 " + traps[i].name());
				}
			} finally {
				Dungeon.level = original;
			}
		});
	}

	private void escaped(H h) {
		Thief thief = new Thief();
		CrystalMimic mimic = new CrystalMimic();
		mimic.items = new ArrayList<>();
		mimic.items.add(new Honeypot.ShatteredPot());
		thief.item = new Honeypot.ShatteredPot();
		h.spawn(thief, Arena.c(1, 1));
		h.spawn(mimic, Arena.c(1, 19));
		Bee first = new Bee(), second = new Bee();
		h.spawn(first, Arena.c(3, 2));
		h.spawn(second, Arena.c(3, 18));
		h.world("偷走蜜罐后离开", () -> {
			first.setPotInfo(-1, thief);
			second.setPotInfo(-1, mimic);
			Dungeon.level.heroFOV[thief.pos] = Dungeon.level.heroFOV[mimic.pos] = false;
			Reflect.call(thief.FLEEING, "escaped", new Class[0]);
			Reflect.call(mimic.FLEEING, "escaped", new Class[0]);
			h.require(thief.item == null && !Dungeon.level.mobs.contains(mimic), "窃贼和宝箱怪成功逃走");
			h.check(first.potHolderID() == -1 && second.potHolderID() == -1
					&& first.potPos() == -1 && second.potPos() == -1, "蜜罐消失后守卫蜂恢复自由行动");
		});
	}

	private void stolenPots(H h) {
		Bee first = new Bee();
		Bee second = new Bee();
		h.spawn(first, Arena.c(16, 17));
		h.spawn(second, Arena.c(17, 17));
		h.world("一叠蜜罐分两次被盗", () -> {
			Hero hero = Dungeon.hero;
			first.setPotInfo(-1, hero);
			second.setPotInfo(-1, hero);
			ArrayList<Item> original = new ArrayList<>(hero.belongings.backpack.items);
			hero.belongings.backpack.items.clear();
			try {
				hero.belongings.backpack.items.add(new Honeypot.ShatteredPot().quantity(2));
				CrystalMimic mimic = new CrystalMimic();
				mimic.pos = Arena.c(16, 12);
				mimic.items = new ArrayList<>();
				Reflect.call(mimic, "steal", new Class[]{Hero.class}, hero);
				h.check((first.potHolderID() == mimic.id() && second.potHolderID() == hero.id())
						|| (second.potHolderID() == mimic.id() && first.potHolderID() == hero.id()), "宝箱怪只带走一个蜜罐的守卫");
				Thief thief = new Thief();
				thief.pos = Arena.c(15, 12);
				Reflect.call(thief, "steal", new Class[]{Hero.class}, hero);
				h.check(first.potHolderID() == thief.id() || second.potHolderID() == thief.id(), "另一只蜂跟随窃贼");
				mimic.rollToDropLoot();
				thief.rollToDropLoot();
				h.check((first.potPos() == thief.pos && second.potPos() == mimic.pos)
						|| (second.potPos() == thief.pos && first.potPos() == mimic.pos), "两只蜂分别回到各自蜜罐的实际落点");
			} finally {
				hero.belongings.backpack.items.clear();
				hero.belongings.backpack.items.addAll(original);
			}
		});
	}

	private void gateChain(H h) {
		Bee bee = new Bee();
		h.spawn(bee, Arena.c(3, 15));
		h.world("传送到隐藏虫洞", () -> {
			int from = Arena.c(3, 12);
			int middle = Arena.c(6, 16);
			int end = Arena.c(16, 5);
			GatewayTrap first = new GatewayTrap();
			first.set(from);
			Reflect.set(first, "telePos", middle);
			GatewayTrap second = new GatewayTrap();
			Dungeon.level.setTrap(second, middle);
			Level.set(middle, Terrain.SECRET_TRAP);
			Reflect.set(second, "telePos", end);
			bee.setPotInfo(from, null);
			Honeypot.ShatteredPot pot = new Honeypot.ShatteredPot();
			Dungeon.level.drop(pot, from);
			first.activate();
			h.require(Dungeon.level.heaps.get(middle) == null && Dungeon.level.heaps.get(end) != null
					&& Dungeon.level.heaps.get(end).items.contains(pot), "连续两次传送到终点");
			h.check(bee.potPos() == end, "守卫蜂跟随蜜罐到终点，未留在中转处");

			// 模拟相互连接的一对虫洞，增加计数保险，出现退化时用例失败而不递归溢出。
			int[] visits = {0};
			GatewayTrap returning = new GatewayTrap() {
				@Override public void activate() {
					if (++visits[0] <= 2) super.activate();
				}
			};
			Dungeon.level.setTrap(returning, end);
			Level.set(end, Terrain.TRAP);
			Reflect.set(returning, "telePos", middle);
			returning.activate();
			h.check(visits[0] == 2 && bee.potPos() == end && Dungeon.level.heaps.get(end).items.contains(pot),
					"循环传送只走一圈，蜜罐和蜂都保留");
			visits[0] = 0;
			Reflect.set(returning, "telePos", from);
			returning.activate();
			h.check(bee.potPos() == from && Dungeon.level.heaps.get(from).items.contains(pot), "下一次触发仍然有效");
		});
	}

	private void checkHoneypots(H h) {
		Bee[] bees = {new Bee(), new Bee(), new Bee(), new Bee()};
		for (int i = 0; i < bees.length; i++) h.spawn(bees[i], Arena.c(12 + i, 14));
		h.world("传送相邻格的破碎蜜罐", () -> {
			int center = Arena.c(7, 9);
			int start = center + 1;
			GatewayTrap gate = new GatewayTrap();
			Trap[] traps = { new TeleportationTrap(), gate, gate };
			Random.pushGenerator(11259);
			try {
				for (int i = 0; i < traps.length; i++) {
					bees[i].setPotInfo(start, null);
					if (i == 2) bees[3].setPotInfo(start, null);
					Honeypot.ShatteredPot pot = new Honeypot.ShatteredPot();
					Dungeon.level.drop(pot.quantity(i == 2 ? 2 : 1), start);
					traps[i].set(center).activate();
					h.require(Dungeon.level.heaps.get(start) == null, "蜜罐已离开旧位置");
					int dest = bees[i].potPos();
					Heap landing = Dungeon.level.heaps.get(dest);
					h.check(dest != start && landing != null && landing.items.stream().anyMatch(it -> it instanceof Honeypot.ShatteredPot),
							"守卫蜂跟随实际落点 " + i);
					if (i == 2) h.check(dest != start && dest == bees[1].potPos() && dest == bees[3].potPos(),
							"同一虫洞再次传送，合堆的三只守卫蜂都跟上");
				}
			} finally {
				Random.popGenerator();
			}
		});
	}
}
