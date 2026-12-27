package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.DeathMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Ghoul;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.FlashCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.LimitedDrops.FLASH_CRYSTAL_DWARF;

public class DwarfCrystals implements Scenario {
	public String describe() { return "矮人尸鬼倒地、复起和断链，国王清场时的死亡标记与四种爪牙共用闪晶上限"; }

	private int crystals() {
		int total = 0;
		for (Heap heap : Dungeon.level.heaps.valueList()) {
			for (Item item : heap.items) if (item instanceof FlashCrystal) total += item.quantity();
		}
		return total;
	}

	private void prepare(H h, Mob subject, int pos) {
		subject.maxLvl = -2;
		subject.state = subject.PASSIVE;
		h.spawn(subject, pos);
	}

	private void withDropRoll(Runnable action) {
		// 该种子开头的七次 Float 都低于 21%，旧版在第一次倒地时就能稳定触发掉落。
		Random.pushGenerator(44870);
		try {
			action.run();
		} finally {
			Random.popGenerator();
		}
	}

	private void knockDown(H h, Ghoul ghoul, Ghoul host) {
		int kills = Statistics.enemiesSlain;
		ghoul.HP = 0;
		withDropRoll(() -> ghoul.die(Dungeon.hero));
		h.check(ghoul.isAlive() && !ghoul.isActive() && host.buff(Ghoul.GhoulLifeLink.class) != null,
				"倒地的尸鬼由同伴维持生命");
		h.check(Statistics.enemiesSlain == kills && crystals() == 0 && FLASH_CRYSTAL_DWARF.count == 0,
				"跪地不增加击杀、不掉闪晶、也不占用上限");
	}

	public void run(H h) {
		Arena.start(h);
		int a = Arena.c(9, 7), b = Arena.c(10, 7);
		DwarfKing.DKGhoul ghoul = new DwarfKing.DKGhoul();
		DwarfKing.DKGhoul host = new DwarfKing.DKGhoul();
		prepare(h, ghoul, a);
		prepare(h, host, b);
		h.world("首次跪地", () -> knockDown(h, ghoul, host));
		h.saveAndReload();
		h.check(h.get(() -> Actor.findChar(a) == null && Actor.findChar(b) instanceof DwarfKing.DKGhoul
				&& Actor.findChar(b).buff(Ghoul.GhoulLifeLink.class) != null
				&& FLASH_CRYSTAL_DWARF.count == 0 && crystals() == 0), "读档保留联结，不补发掉落");
		h.rest(5);
		h.world("复起后再次倒地，移走最后的同伴", () -> {
			Ghoul revived = (Ghoul) Actor.findChar(a);
			Ghoul loadedHost = (Ghoul) Actor.findChar(b);
			h.checkFatal(revived instanceof DwarfKing.DKGhoul && revived.HP > 0 && loadedHost != null, "尸鬼在原位复起");
			knockDown(h, revived, loadedHost);
			int kills = Statistics.enemiesSlain;
			withDropRoll(loadedHost::banish);
			h.check(!revived.isAlive() && Statistics.enemiesSlain == kills + 1, "断链结算一次击杀，放逐同伴不算击杀");
			h.check(crystals() == 1 && FLASH_CRYSTAL_DWARF.count == 1, "断链死亡仍可获得一颗闪晶");
		});

		Mob missed = new DwarfKing.DKMonk();
		prepare(h, missed, Arena.c(5, 12));
		h.world("未掉落也只能判定一次", () -> {
			int before = crystals(), kills = Statistics.enemiesSlain;
			Random.pushGenerator(0);
			try {
				missed.die(null);
			} finally {
				Random.popGenerator();
			}
			withDropRoll(() -> missed.die(null));
			h.check(crystals() == before && FLASH_CRYSTAL_DWARF.count == before && Statistics.enemiesSlain == kills + 1,
					"首次未掷中，重复死亡不重新抽取");
		});

		int x = 6;
		for (Mob subject : new Mob[]{new DwarfKing.DKGhoul(), new DwarfKing.DKMonk(),
				new DwarfKing.DKWarlock(), new DwarfKing.DKGolem()}) {
			prepare(h, subject, Arena.c(x++, 12));
			h.world("清场移除死亡标记 " + subject.getClass().getSimpleName(), () -> {
				h.require(Buff.prolong(subject, DeathMark.DeathMarkTracker.class, 8f) != null && subject.deathMarked,
						"爪牙已有死亡标记");
				int kills = Statistics.enemiesSlain, before = crystals();
				withDropRoll(() -> subject.die(null));
				h.check(Statistics.enemiesSlain == kills + 1 && !subject.isAlive(), "移除标记时不会重入击杀");
				int drops = crystals() - before;
				h.check(drops >= 0 && drops <= 1 && FLASH_CRYSTAL_DWARF.count == crystals(), "每次至多一颗，与实际计数相同");
			});
		}
		for (int i = 0; i < 3; i++) {
			Mob monk = new DwarfKing.DKMonk();
			prepare(h, monk, Arena.c(x++, 12));
			h.world("共享额度", () -> withDropRoll(() -> monk.die(null)));
		}
		h.check(h.get(() -> crystals() == 6 && FLASH_CRYSTAL_DWARF.count == 6), "四类爪牙共享六颗上限");
	}
}
