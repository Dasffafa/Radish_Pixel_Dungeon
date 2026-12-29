package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogFist;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.TestArenaLevel;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.PathFinder;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class FistEscape implements Scenario {
	@Override public String describe() { return "辉耀和暗影之拳半血逃脱不在无落点时反复选格"; }

	private static class RepeatedSearch extends RuntimeException {}
	public static class Stage extends TestArenaLevel {
		private int calls;
		private boolean limit;
		@Override public int length() {
			if (limit && ++calls > 4096) throw new RepeatedSearch();
			return super.length();
		}
		@Override public int exit() { return Arena.c(10, 3); }
	}

	@Override public void run(H h) {
		Arena.start(h);
		check(h, new YogFist.DarkFist(), true);
		check(h, new YogFist.BrightFist(), true);
		check(h, new YogFist.DarkFist(), false);
		check(h, new YogFist.BrightFist(), false);
	}

	private void check(H h, YogFist fist, boolean blocked) {
		h.gotoLevel(1, Stage.class);
		int start = Arena.c(12, 13);
		h.spawn(fist, start);
		h.world("超过半血的伤害", () -> {
			Stage level = (Stage)Dungeon.level;
			if (blocked) {
				for (int offset : PathFinder.NEIGHBOURS9) Level.set(level.exit() + offset, Terrain.WALL);
			}
			LockedFloor lock = Buff.affect(Dungeon.hero, LockedFloor.class);
			Reflect.set(lock, "left", 0f);
			if (!blocked) fist.HP = fist.HT / 2 + 1;
			boolean stopped = false;
			try {
				level.limit = true;
				fist.damage(DamageInfo.trueDamage(blocked ? fist.HT/2 + 1 : 12, Dungeon.hero));
			} catch (RepeatedSearch loop) {
				stopped = true;
			} finally {
				level.limit = false;
			}
			h.check(!stopped, fist.name() + " 地图长度读取次数 " + level.calls);
			h.check(fist.HP == fist.HT/2, "仍保留半血");
			if (blocked) {
				h.check(fist.pos == start, "无落点时留在原地");
			} else {
				h.check((float) Reflect.get(lock, "left") == 0.5f, "半血撤退只补实际损失的一点生命");
				h.check(fist.pos != start && !level.heroFOV[fist.pos] && level.passable[fist.pos]
						&& PathFinder.getStep(fist.pos, level.exit(), level.passable) != -1, "正常逃到视野外且能走回出口");
			}
		});
	}
}
