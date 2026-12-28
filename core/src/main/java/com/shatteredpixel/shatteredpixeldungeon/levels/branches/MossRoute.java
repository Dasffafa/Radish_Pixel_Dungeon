package com.shatteredpixel.shatteredpixeldungeon.levels.branches;

import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

// 一局只有一条苔藓路线。主线的两端分别与洞内的第一、第二层配对。
public enum MossRoute {
	SECOND(2), THIRD(3), FOURTH(4);

	private static final String KEY = "moss_entrance_depth";

	public final int entrance;
	public final int exit;
	public final String entranceLink;
	public final String exitLink;

	MossRoute(int depth) {
		entrance = depth;
		exit = depth + 1;
		entranceLink = "moss:main-" + entrance;
		exitLink = "moss:main-" + exit;
	}

	public static MossRoute forSeed(long seed) {
		// 单独抽取，不挤占物品外观和特殊房间的随机序列。
		Random.pushGenerator(seed + 0x4D4F5353L);
		try {
			return Random.element(values());
		} finally {
			Random.popGenerator();
		}
	}

	public void store(Bundle bundle) {
		bundle.put(KEY, entrance);
	}

	public static MossRoute read(Bundle bundle) {
		// 扩层后也有一段时间固定在第二层，不能仅凭楼层布局识别旧档。
		if (!bundle.contains(KEY) || FloorLayout.read(bundle) == FloorLayout.CLASSIC) return SECOND;
		for (MossRoute route : values()) if (route.entrance == bundle.getInt(KEY)) return route;
		throw new IllegalArgumentException("Unknown moss entrance: " + bundle.getInt(KEY));
	}
}
