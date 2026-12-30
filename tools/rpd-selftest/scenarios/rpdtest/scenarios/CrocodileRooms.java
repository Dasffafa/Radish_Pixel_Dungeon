package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic;
import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic.Theme;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.sewerboss.GooBossRoom;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.GameLog;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.audio.Music;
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

	public String describe() { return "四种中央房间、池外水、撤退、干涸和不同输入设备"; }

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
				SPDSettings.music(true);
				Theme.SEWERS.choose(seed == 1 ? DungeonMusic.CLASSIC : DungeonMusic.FIRST);
				Theme.CROCODILE.choose(seed == 1 ? DungeonMusic.CLASSIC : DungeonMusic.SECOND);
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
				h.require(floor().room(bank) == floor().room(entry) && Arrays.stream(cells).noneMatch(c -> c == bank),
						"岸边属于中央房间，位于初始黑水池之外");
				Level.set(bank, Terrain.EMPTY);
				GameScene.updateMap(bank);
			});
			int outside = h.get(() -> {
				for (int c = 0; c < floor().length(); c++) {
					if (floor().water[c] && floor().room(c) != floor().room(entry)) return c;
				}
				throw new IllegalStateException("外环未生成水道");
			});
			move(h, outside);
			h.world("在中央房间外踩水", () -> {
				floor().occupyCell(Dungeon.hero);
				h.check(!floor().locked && !hidden(), "外围水域不会误触");
				Dungeon.hero.flying = true;
			});
			move(h, bank);
			h.tap(entry);
			h.check(h.get(() -> !floor().locked && !hidden()), "飞过水面不封门");
			boolean outer = i == 2 || i == 3;
			if (!outer) h.tap(bank);
			h.world("恢复步行", () -> {
				Dungeon.hero.flying = false;
				if (seed == 4) for (int c : cells) Level.set(c, Terrain.EMPTY);
				GameScene.updateMap();
			});
			if (i == 1) {
				h.saveAndReload();
				h.check(h.get(() -> !floor().locked && Arrays.equals(cells, Reflect.<int[]>get(floor(), "lair"))),
						"开战前读档仍保留原中央潭");
			}
			if (outer) {
				h.world("让中央房间池外的格子积水", () -> {
					Level.set(bank, Terrain.WATER);
					GameScene.updateMap(bank);
				});
			}
			h.tap(outer ? bank : entry);
			h.require(h.heroPos() == (outer ? bank : entry), "走到了预定落脚点");
			h.check(h.get(() -> floor().locked && hidden() && !floor().warningActive()), "房间内踩水或原池抽干后走入触发一次");
			h.check(h.get(() -> {
				String track = Reflect.get(Music.INSTANCE, "lastPlayed");
				return seed == 1 ? track == null : Theme.SEWERS.file(DungeonMusic.FIRST).equals(track);
			}), "开场封门不启动战斗音乐");
			if (i == 1 || i == 4) {
				h.tap(bank);
				h.check(h.get(() -> !hidden() && !floor().warningActive() && occurrences("unseen") == 0
						&& !Dungeon.hero.rooted && find(SewerCrocodile.class).isActive()), "即退或干涸不拦操作，能继续战斗");
				String expected = i == 1 ? Assets.Music.SEWERS_BOSS : Theme.CROCODILE.file(DungeonMusic.SECOND);
				h.check(h.get(() -> expected.equals(Reflect.get(Music.INSTANCE, "lastPlayed"))),
						"第一次出水切换原曲或自选曲 " + expected);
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
