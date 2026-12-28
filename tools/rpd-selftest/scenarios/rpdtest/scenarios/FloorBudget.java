package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.GiantWorm;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.journal.Journal;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
import java.util.ArrayList;
import rpdtest.H;
import rpdtest.Scenario;

public class FloorBudget implements Scenario {
	public String describe() { return "扩层主线恢复普通房间与首批敌人配额，首层自然经验足够升到二级，旧档沿用原配额"; }

	private static class Measured extends SewerLevel {
		int slots;
		ArrayList<Mob> initial = new ArrayList<>();
		@Override protected int standardRooms(boolean max) { return 6; }
		@Override public int mobLimit() { return 6; }
		@Override public Mob createMob() {
			Mob mob = super.createMob();
			initial.add(mob);
			return mob;
		}
		@Override protected ArrayList<Room> initRooms() {
			ArrayList<Room> rooms = super.initRooms();
			slots = 0;
			for (Room room : rooms) {
				if (room instanceof StandardRoom && room != roomEntrance && room != roomExit) {
					slots += ((StandardRoom) room).sizeFactor();
				}
			}
			return rooms;
		}
	}

	private void start(int seed, FloorLayout layout, int depth) {
		SPDSettings.customSeed(DungeonSeed.convertToCode(seed));
		Dungeon.init();
		Dungeon.layout = layout;
		Dungeon.depth = depth;
	}

	public void run(H h) {
		h.get(() -> {
			Badges.loadGlobal();
			Journal.loadGlobal();
			GamesInProgress.curSlot = 1;
			GamesInProgress.selectedClass = HeroClasses.WARRIOR;
			Dungeon.daily = Dungeon.dailyReplay = false;
			SPDSettings.challenges(0);
			for (FloorLayout layout : FloorLayout.values()) {
				start(1119409, layout, 4);
				Measured level = new Measured();
				level.create();
				level.initial.retainAll(level.mobs);
				int rooms = layout == FloorLayout.CLASSIC ? 7 : 6;
				if (level.feeling == Level.Feeling.LARGE) rooms = (int) Math.ceil(rooms * 1.5f);
				h.check(level.slots == rooms, layout + " 普通房间名额 " + level.slots);
				h.check(level.initial.size() == (layout == FloorLayout.CLASSIC ? 8 : 6),
						layout + " 首批敌人数 " + level.initial.size());
			}
			boolean eight = false, nine = false;
			for (int i = 0; i < 8; i++) {
				start(1119409 + i * 731, FloorLayout.EXPANDED, 1);
				Level level = Dungeon.newLevel();
				int xp = 0, foes = 0;
				// 排除石像、食人鱼等特殊房间守卫。
				for (Mob mob : level.mobs) if (mob.alignment == Char.Alignment.ENEMY
						&& (mob instanceof Rat || mob instanceof Snake || mob instanceof GiantWorm)) {
					foes++;
					xp += mob.experienceTenths(mob.EXP);
				}
				h.check(foes >= 8 && foes <= 9 && xp >= Hero.maxExp(1) * 10 && Dungeon.hero.expTenths() == 0,
						"首层只靠击败敌人升级 " + i + "，" + foes + " 只，经验 " + Hero.formatExp(xp));
				eight |= foes == 8;
				nine |= foes == 9;
			}
			h.check(eight && nine, "覆盖八只足够和补足第九只两种首层");
			return null;
		});
	}
}
