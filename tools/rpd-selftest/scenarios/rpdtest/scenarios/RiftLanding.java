package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RiftWindow;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DimensionalRipper;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class RiftLanding implements Scenario {

	public String describe() {
		return "空间撕裂避开暗陷阱，无落脚点时保留动作，随机传送耗尽重试也不踩陷阱";
	}

	public static class Floor extends SewerLevel {
		int unsafe = -1;
		int safe = -1;
		int attempts;
		int failures;

		@Override
		public int randomRespawnCell(Char ch) {
			if (unsafe < 0 || ch != Dungeon.hero) return super.randomRespawnCell(ch);
			return attempts++ < failures ? unsafe : safe;
		}
	}

	private void hide(int cell) {
		Level.set(cell, Terrain.SECRET_TRAP);
		Dungeon.level.setTrap(new AlarmTrap(), cell);
		GameScene.updateMap(cell);
	}

	public void run(H h) {
		Arena.start(h);
		int start = h.heroPos(), center = start + 4;
		Rat rat = Arena.dummy(h, center);
		int trap = center - Arena.W - 1, safe = center - Arena.W;
		h.world("左上为暗陷阱，另有普通地面", () -> {
			Hero hero = Dungeon.hero;
			hero.STR = 20;
			hero.belongings.weapon = new DimensionalRipper();
			Buff.prolong(hero, MagicImmune.class, 20f);
			hide(trap);
			Buff.affect(hero, RiftWindow.class).open(rat);
			h.require(Dungeon.level.passable[trap] && Dungeon.level.secret[trap], "隐蔽的可通行格");
		});
		h.input("发动空间撕裂", () -> Dungeon.hero.buff(RiftWindow.class).doAction());
		h.waitReady();
		h.check(h.heroPos() == safe && h.get(() -> rat.HP < 500), "选择原顺序下一处安全格并完成追击");
		h.check(h.get(() -> Dungeon.level.secret[trap] && Dungeon.level.traps.get(trap).active
				&& !Dungeon.level.traps.get(trap).visible), "不触发或揭示避开的陷阱");

		h.placeHero(start);
		h.world("敌人周围全是暗陷阱", () -> {
			for (int d : PathFinder.NEIGHBOURS8) hide(center + d);
			Dungeon.observe();
			Buff.affect(Dungeon.hero, RiftWindow.class).open(rat);
		});
		float time = h.now();
		h.input("无落点", () -> Dungeon.hero.buff(RiftWindow.class).doAction());
		h.waitReady();
		h.check(h.heroPos() == start && time == h.now()
				&& h.get(() -> Dungeon.hero.buff(RiftWindow.class) != null), "原地保留动作和时间");
		h.world("清理", () -> {
			Buff.detach(Dungeon.hero, RiftWindow.class);
			Buff.detach(Dungeon.hero, MagicImmune.class);
		});

		Rat defeated = Arena.dummy(h, start - 1);
		h.world("传送开窗后，主攻击击杀目标", () -> {
			RiftWindow rift = Buff.affect(Dungeon.hero, RiftWindow.class);
			rift.open(defeated, start + 2);
			defeated.die(Dungeon.hero);
			rift.act();
			rift.act();
			rift.act();
			h.check(Dungeon.hero.buff(RiftWindow.class) == rift, "击杀后保留原来三回合的最后一次机会");
			rift.act();
			h.check(Dungeon.hero.buff(RiftWindow.class) == null, "返程不额外延长裂隙");
		});
		Rat gone = Arena.dummy(h, start + 1);
		h.world("原位被占和目标离场", () -> {
			RiftWindow rift = Buff.affect(Dungeon.hero, RiftWindow.class);
			rift.open(gone, center);
			gone.banish();
		});
		float blocked = h.now();
		h.input("原位有敌人", () -> Dungeon.hero.buff(RiftWindow.class).doAction());
		h.check(h.now() == blocked && h.heroPos() == start && h.get(() -> Dungeon.hero.buff(RiftWindow.class) != null),
				"原位被占不传送也不消耗窗口");
		h.world("原位藏有陷阱", () -> {
			RiftWindow rift = Dungeon.hero.buff(RiftWindow.class);
			rift.open(gone, trap);
			rift.doAction();
			h.check(Dungeon.hero.pos == start && Dungeon.level.traps.get(trap).active
					&& Dungeon.hero.buff(RiftWindow.class) == rift, "暗陷阱阻止返程");
			rift.open(gone);
			rift.doAction();
			h.check(Dungeon.hero.buff(RiftWindow.class) == null, "仅敌人传走的窗口不沿用上次原位");
			Buff.affect(Dungeon.hero, RiftWindow.class).open(gone, start + 2);
		});
		h.gotoLevel(3, Floor.class);
		h.world("跨层关闭裂隙", () -> {
			RiftWindow rift = Dungeon.hero.buff(RiftWindow.class);
			if (rift != null) rift.doAction();
			h.check(Dungeon.hero.buff(RiftWindow.class) == null, "跨层后旧位置不能返程");
		});
		h.world("普通层随机传送最后一次抽到隐藏格", () -> {
			Floor floor = (Floor) Dungeon.level;
			int origin = Dungeon.hero.pos;
			for (int cell = 0; cell < floor.length() && floor.safe < 0; cell++) {
				if (cell == origin || !floor.insideMap(cell) || floor.map[cell] != Terrain.EMPTY
						|| Actor.findChar(cell) != null || floor.traps.get(cell) != null) continue;
				if (floor.unsafe < 0) floor.unsafe = cell;
				else floor.safe = cell;
			}
			h.require(floor.safe >= 0, "预备两个可用落点");
			hide(floor.unsafe);
			floor.failures = 100;
			boolean warped = ScrollOfTeleportation.teleportChar(Dungeon.hero);
			h.check(!warped && Dungeon.hero.pos == origin && floor.secret[floor.unsafe] && floor.attempts == 21,
					"无安全格时传送失败，最后一次也不会触发暗陷阱");
			floor.attempts = 0;
			floor.failures = 2;
			h.check(ScrollOfTeleportation.teleportChar(Dungeon.hero) && Dungeon.hero.pos == floor.safe
					&& floor.attempts == 3 && floor.secret[floor.unsafe], "前两次避开隐藏格，第三次安全传送");
			floor.safe = origin;
			floor.attempts = 0;
			floor.failures = 20;
			h.check(ScrollOfTeleportation.teleportChar(Dungeon.hero) && Dungeon.hero.pos == origin
					&& floor.attempts == 21 && floor.secret[floor.unsafe], "最后一次抽到安全格仍可传送");
			floor.failures = 0;
			for (int cell = 0; cell < floor.length(); cell++) {
				if (cell != origin && floor.insideMap(cell) && floor.map[cell] == Terrain.EMPTY
						&& Actor.findChar(cell) == null && floor.traps.get(cell) == null) {
					floor.safe = cell;
					break;
				}
			}
		});
		int from = h.heroPos();
		int victim = h.get(() -> {
			Floor f = (Floor) Dungeon.level;
			for (int cell = 0; cell < f.length(); cell++)
				if (cell != from && cell != f.safe && f.map[cell] == Terrain.EMPTY && Actor.findChar(cell) == null) return cell;
			return -1;
		});
		Rat weak = Arena.dummy(h, victim);
		h.world("次元撕裂者将英雄传走，附加腐蚀直接击杀敌人", () -> {
			weak.HP = 1;
			weak.properties.add(Char.Property.IMMOVABLE);
			DimensionalRipper blade = new DimensionalRipper();
			Dungeon.hero.belongings.weapon = blade;
			Random.pushGenerator(247);
			try {
				for (int i = 0; i < 200 && weak.isActive() && Dungeon.hero.pos == from; i++) blade.proc(Dungeon.hero, weak, 8);
			} finally {
				Random.popGenerator();
			}
			h.require(Dungeon.hero.pos != from && !weak.isAlive(), "确实传送自己并击杀");
			h.check(Dungeon.hero.buff(RiftWindow.class) != null, "腐蚀击杀也保留返回动作");
		});
		h.saveAndReload();
		h.require(h.get(() -> Dungeon.hero.buff(RiftWindow.class) != null), "读档后保留原位");
		float before = h.now();
		h.input("使用返程", () -> Dungeon.hero.buff(RiftWindow.class).doAction());
		h.waitReady();
		h.check(h.heroPos() == from && h.get(() -> Dungeon.hero.buff(RiftWindow.class) == null)
				&& h.now() == before + 1, "耗时一回合返回原位并关窗");
	}
}
