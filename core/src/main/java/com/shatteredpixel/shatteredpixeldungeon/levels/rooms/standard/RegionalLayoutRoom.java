package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.watabou.utils.Bundle;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

public class RegionalLayoutRoom extends StandardRoom {

	// 每区两张内框，外墙与相邻房间的门交给建图器。编号顺序用于读档。
	private static final String[][] PLANS = {
		{ // 01 回水岔口
			"...,,,,...,,...",
			".,,...O...O.,,.",
			".~~~~~..~~~~~~.",
			"~~~..~..~..~~~~",
			".~~~~~..~~~~~~.",
			".,,O....O...,,.",
			"...,,....,,,..."
		},
		{ // 02 蝶翼菜畦
			"..,....~....,..",
			".,,,..~~~..,,,.",
			".,,,###.###,,,.",
			"..,.........,..",
			".,,,###.###,,,.",
			".,,,..~~~..,,,.",
			"..,....~....,.."
		},
		{ // 07 会客廊
			"...............",
			".###^^^^^###...",
			"...#.......#...",
			"...+.......+...",
			"...#.......#...",
			"...###^^^^^###.",
			"..............."
		},
		{ // 08 错门牢巷
			"...#...+...#...",
			"...+...#...#...",
			"...#..O#...+...",
			"...#...#...#...",
			"...+...#O..#...",
			"...#...#...+...",
			"...#...+...#..."
		},
		{ // 13 折脊岩梁
			"..OO...^^^...O.",
			"...^^^..^^.^^..",
			"..^^^^..^^.^^^.",
			"....^^^....^^..",
			"..^..^^.^^.....",
			"..^O....^..^...",
			"....O.....O...."
		},
		{ // 14 石笋泉眼
			"..~.OO....~...O",
			".~~~..~..~~~...",
			".~~O~~~~~~O~~..",
			"...~..~~~..~...",
			"..~~O~~~~O~~~..",
			"..~~~..~..~~~..",
			"O..~....OO.~..."
		},
		{ // 19 斜列仪仗
			".....O...O.....",
			"..O....O....O..",
			".#..O....O...#O",
			"...............",
			"O#...O....O..#.",
			"..O....O....O..",
			".....O...O....."
		},
		{ // 20 熄炉回廊
			"....~~~~~~~....",
			".~~~.#####.~~~.",
			".~.###...###.~.",
			"...+.......#...",
			".~.###...##+.~.",
			".~~~.##+##.~~~.",
			"....~~~~~~~...."
		},
		{ // 25 咽喉岔桥
			"..O^^^...^^^O..",
			"...---...^^^...",
			"...^^^.O.^^^...",
			"...^^^...---...",
			"...^^^O..^^^...",
			"...---...^^^...",
			".O.^^^...^^^.O."
		},
		{ // 26 断视骨篱
			"..###.....###..",
			"..#...#.....#..",
			".....#...#.....",
			"...............",
			"....#.....#....",
			"..#.....#...#..",
			"..###.....###.."
		}
	};

	private static final int TRANSPOSE = 1;
	private static final int FLIP_X = 2;
	private static final int FLIP_Y = 4;
	private int plan;
	private int orientation;

	public static RegionalLayoutRoom forFloor() {
		FloorLayout layout = Dungeon.layout;
		int depth = Dungeon.depth;
		if (!Branches.MAIN.equals(Dungeon.branchId) || depth < 1 || depth >= layout.last
				|| layout.boss(depth)) return null;

		int region = layout.region(depth);
		int floor = layout.floor(depth);
		// 随本局种子选出两个不同的普通层，不依赖到访顺序，也不向旧档增加全局计数。
		int index;
		Random.pushGenerator(Dungeon.seed + 0x524F4F4DL + 31L * region);
		try {
			int first = Random.Int(layout.stride - 1) + 1;
			int second = Random.Int(layout.stride - 2) + 1;
			if (second >= first) second++;
			if (floor != first && floor != second) return null;
			index = 2 * region + (floor == first ? 0 : 1);
		} finally {
			Random.popGenerator();
		}
		RegionalLayoutRoom room = new RegionalLayoutRoom();
		room.plan = index;
		room.orientation = Random.Int(8);
		return room;
	}

	@Override
	public float[] sizeCatProbs() {
		return new float[]{0, 1, 0};
	}

	@Override
	public int minWidth() {
		return (orientation & TRANSPOSE) == 0 ? 17 : 9;
	}

	@Override
	public int maxWidth() { return minWidth(); }

	@Override
	public int minHeight() {
		return (orientation & TRANSPOSE) == 0 ? 9 : 17;
	}

	@Override
	public int maxHeight() { return minHeight(); }

	private int terrain(int x, int y) {
		int u = (orientation & TRANSPOSE) == 0 ? x : y;
		int v = (orientation & TRANSPOSE) == 0 ? y : x;
		if ((orientation & FLIP_X) != 0) u = 14 - u;
		if ((orientation & FLIP_Y) != 0) v = 6 - v;
		switch (PLANS[plan][v].charAt(u)) {
			case '.': return Terrain.EMPTY;
			case '~': return Terrain.WATER;
			case ',': return Terrain.HIGH_GRASS;
			case '+': return Terrain.DOOR;
			case '-': return Terrain.EMPTY_SP;
			case '#': return Terrain.WALL;
			case 'O': return Terrain.STATUE;
			case '^': return Terrain.CHASM;
			default: throw new IllegalStateException();
		}
	}

	@Override
	public boolean canConnect(Point p) {
		if (!super.canConnect(p)) return false;
		Point in = pointInside(p, 1);
		if (!inside(in)) return false;
		int tile = terrain(in.x - left - 1, in.y - top - 1);
		return tile != Terrain.DOOR && (Terrain.flags[tile] & Terrain.PASSABLE) != 0;
	}

	@Override
	public boolean canMerge(Level level, Room other, Point point, int mergeTerrain) { return false; }

	@Override
	public boolean canPlaceWater(Point p) { return false; }

	@Override
	public boolean canPlaceGrass(Point p) { return false; }

	@Override
	public boolean canPlaceTrap(Point p) { return false; }

	@Override
	public void paint(Level level) {
		Painter.fill(level, this, Terrain.WALL);
		for (int y = top + 1; y < bottom; y++) {
			for (int x = left + 1; x < right; x++) {
				Painter.set(level, x, y, terrain(x - left - 1, y - top - 1));
			}
		}
		for (Door door : connected.values()) door.set(Door.Type.REGULAR);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("plan", plan);
		bundle.put("orientation", orientation);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		plan = bundle.getInt("plan");
		orientation = bundle.getInt("orientation");
	}
}
