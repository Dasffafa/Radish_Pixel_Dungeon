package com.shatteredpixel.shatteredpixeldungeon.levels.branches;

import com.watabou.utils.Bundle;

// 楼层编号是存档、钥匙和楼梯的身份。仅在查旧权重表、计算数值时折回原来的区域进度。
public enum FloorLayout {
	CLASSIC(5), EXPANDED(6);

	public static final String KEY = "main_region_size";
	public final int stride;
	public final int last;

	FloorLayout(int stride) {
		this.stride = stride;
		last = 5 * stride + 1;
	}

	public static FloorLayout read(Bundle data) {
		if (!data.contains(KEY)) return CLASSIC;
		return ofSize(data.getInt(KEY));
	}

	public static FloorLayout ofSize(int size) {
		for (FloorLayout layout : values()) {
			if (layout.stride == size) return layout;
		}
		throw new IllegalArgumentException("Unknown main region size: " + size);
	}

	public void store(Bundle data) {
		data.put(KEY, stride);
	}

	// 区域从 0 计，区内层数从 1 计。终点独立于五个区域。
	public int region(int depth) {
		return (depth - 1) / stride;
	}

	public int floor(int depth) {
		return (depth - 1) % stride + 1;
	}

	public boolean boss(int depth) {
		return depth > 0 && depth < last && depth % stride == 0;
	}

	public boolean first(int depth) {
		return depth > 0 && depth < last && floor(depth) == 1;
	}

	// 原编号表示的唯一节点，如首领、任务和商店。新增楼层没有对应的原编号。
	public int at(int original) {
		if (original < 1 || original > 26) throw new IllegalArgumentException("Invalid anchor: " + original);
		return ((original - 1) / 5) * stride + (original % 5 == 0 ? stride : original % 5);
	}

	public int rules(int depth) {
		if (this == CLASSIC || depth < 1) return depth;
		int n = floor(depth);
		return region(depth) * 5 + (n == stride ? 5 : Math.min(n, 4));
	}
}
