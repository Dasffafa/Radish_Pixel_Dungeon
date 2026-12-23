package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.RegularPainter;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.PlantsRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StripedRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.GardenRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretGardenRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GnollKingBossLevel;
import com.watabou.utils.Random;
import java.util.ArrayList;
import com.watabou.utils.SparseArray;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;

import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_RoomGrass implements Scenario {

	@Override
	public String describe() {
		return "荒芜之地下的预置高草只判定一次，不移动种植点，不改变普通铺草和掉落的随机序列";
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		h.world("第三大区房间绘制", () -> {
			int depth = Dungeon.depth;
			try {
				Dungeon.depth = 14;
				for (Room room : new Room[]{new PlantsRoom(), new StripedRoom(), new GardenRoom(), new SecretGardenRoom()}) {
					Level map = new CavesLevel();
					map.setSize(Arena.W, Arena.W);
					map.mobs = new HashSet<>();
					map.heaps = new SparseArray<>();
					map.plants = new SparseArray<>();
					map.traps = new SparseArray<>();
					map.blobs = new HashMap<>();
					room.set(2, 2, 18, 18);
					room.connected.put(new PlantsRoom(), new Room.Door(2, 8));
					room.paint(map);
					int[] original = map.map.clone();
					int[] plants = map.plants.keyArray();
					Dungeon.challenges &= ~Challenges.NO_HERBALISM;
					long control = paint(map);
					h.check(Arrays.equals(original, map.map), room.getClass().getSimpleName() + " 无挑战时不动模板");
					Dungeon.challenges |= Challenges.NO_HERBALISM;
					long after = paint(map);
					int green = 0, dry = 0, other = 0;
					for (int c = 0; c < map.length(); c++) {
						if (original[c] != Terrain.HIGH_GRASS) {
							if (original[c] != map.map[c]) other++;
						} else if (map.map[c] == Terrain.HIGH_GRASS) green++;
						else if (map.map[c] == Terrain.FURROWED_GRASS) dry++;
						else other++;
					}
					h.check(dry > 0 && green > 0 && other == 0 && Arrays.equals(map.plants.keyArray(), plants),
							room.getClass().getSimpleName() + " 枯草=" + dry + " 绿草=" + green + " 其他变化=" + other);
					h.check(control == after, "模板判定不扰动外层随机序列");
				}
			} finally {
				Dungeon.depth = depth;
			}
		});
		h.gotoLevel(18, GnollKingBossLevel.class);
		int[] map = h.get(() -> Dungeon.level.map.clone());
		int dry = 0, green = 0;
		for (int terrain : map) {
			if (terrain == Terrain.FURROWED_GRASS) dry++;
			if (terrain == Terrain.HIGH_GRASS) green++;
		}
		h.check(dry > 0 && green > 0, "双王固定地图也有枯草 " + dry);
		h.saveAndReload();
		h.check(h.get(() -> Arrays.equals(map, Dungeon.level.map)), "读档不重掷预置草");
	}

	private long paint(Level level) {
		RegularPainter painter = new RegularPainter() {
			@Override
			protected void decorate(Level level, ArrayList<Room> rooms) {}
		};
		Random.pushGenerator(2612L);
		try {
			painter.paint(level, null);
			return Random.Long();
		} finally {
			Random.popGenerator();
		}
	}
}
