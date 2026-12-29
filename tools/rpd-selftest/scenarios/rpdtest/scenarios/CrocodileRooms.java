package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.sewerboss.GooBossRoom;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.GameLog;
import com.watabou.input.PointerEvent;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.CrocodileDive.hidden;
import static rpdtest.scenarios.CrocodileOpening.*;
import static rpdtest.scenarios.RegionBossSupport.*;

public class CrocodileRooms implements Scenario {

	public String describe() { return "四种中央池、水边撤退、池底干涸和不同输入设备"; }

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "SEWERROLL");
		h.setHeroHP(1000, 1000);
		Set<Class<?>> seen = new HashSet<>();
		for (int i = 1; i <= 4; i++) {
			int seed = i;
			h.world("各房型独立开场", () -> {
				GameLog.wipe();
				Dungeon.seed = seed;
			});
			h.gotoLevel(6, SewerBossLevel.Crocodile.class);
			int[] cells = h.get(() -> Reflect.get(floor(), "lair"));
			int entry = cells[0];
			int bank = h.get(() -> entry - floor().width());
			h.world("核对水潭", () -> {
				Class<?> type = floor().room(entry).getClass();
				h.check(GooBossRoom.class.isAssignableFrom(type) && seen.add(type), "房间 " + type.getSimpleName());
				h.check(cells.length >= 12 && Arrays.stream(cells).allMatch(c -> floor().water[c]),
						"只标记中央池的水格，共" + cells.length + "格");
				Level.set(bank, Terrain.WATER);
				GameScene.updateMap(bank);
			});
			move(h, bank);
			h.world("在同一水域的外围和水面上空", () -> {
				floor().occupyCell(Dungeon.hero);
				h.check(!floor().locked && !hidden(), "外围水域不会误触");
				Dungeon.hero.flying = true;
			});
			h.tap(entry);
			h.check(h.get(() -> !floor().locked && !hidden()), "飞过水面不封门");
			h.tap(bank);
			h.world("回到岸上", () -> {
				Dungeon.hero.flying = false;
				Level.set(bank, Terrain.EMPTY);
				if (seed == 4) for (int c : cells) Level.set(c, Terrain.EMPTY);
				GameScene.updateMap();
			});
			if (i == 1) {
				h.saveAndReload();
				h.check(h.get(() -> !floor().locked && Arrays.equals(cells, Reflect.<int[]>get(floor(), "lair"))),
						"开战前读档仍保留原中央潭");
			}
			h.tap(entry);
			h.require(h.get(() -> floor().locked && hidden() && !floor().warningActive()), "落地走入原池触发一次");
			if (i == 1 || i == 4) {
				h.tap(bank);
				h.check(h.get(() -> !hidden() && !floor().warningActive() && occurrences("unseen") == 0
						&& !Dungeon.hero.rooted && find(SewerCrocodile.class).isActive()), "即退或干涸不拦操作，能继续战斗");
				continue;
			}
			advance(h, 1);
			float before = h.get(Actor::now);
			waitButton(h, i == 2 ? KEYBOARD : PointerEvent.NONE);
			h.check(h.get(() -> Actor.now() == before && occurrences("unseen") == 8), "第一次按键或触控被吞");
			waitButton(h, PointerEvent.LEFT);
			h.check(h.get(() -> Actor.now() == before+1 && occurrences("last_turn") == 1), "第二次点击可行动");
		}
		h.check(seen.size() == 4, "四种中央池全覆盖");
	}
}
