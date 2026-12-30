package com.shatteredpixel.shatteredpixeldungeon.tiles;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;

// 鳄鱼按八向水域潜伏。只切开水格自己的岸线，露出底层的流动水面，陆地和机关不变。
final class WaterCorners {
	private static final int[][] frames = new int[16][16];

	static SmartTexture sheet(String path, SmartTexture source) {
		String key = "crocodile-water:" + path;
		if (TextureCache.contains(key)) return TextureCache.get(key);
		// 原图 16×16 格。四边岸线的 16 种组合中，共有 31 种额外的开角方式。
		Pixmap image = new Pixmap(256, 288, Pixmap.Format.RGBA8888);
		image.setBlending(Pixmap.Blending.None);
		image.drawPixmap(source.bitmap, 0, 0);
		int frame = 256;
		for (int edges = 0; edges < 16; edges++) {
			// 上右下左四条边，只有两侧都画了岸线的角才需要打通。
			int available = edges & ((edges >> 1) | (edges << 3));
			for (int mask = 1; mask < 16; mask++) {
				if ((mask & available) != mask) continue;
				int cut = mask;
				frames[edges][cut] = frame;
				int dx = (frame % 16) * 16, dy = (frame / 16) * 16;
				image.drawPixmap(source.bitmap, edges * 16, DungeonTileSheet.WATER / 16 * 16, 16, 16, dx, dy, 16, 16);
				for (int corner = 0; corner < 4; corner++) {
					if ((cut & (1 << corner)) == 0) continue;
					for (int x = 0; x < 6; x++) for (int y = 0; y < 6; y++) {
						if (Math.abs(x-y) <= 2) {
							image.drawPixel(dx + (corner < 2 ? 15-x : x), dy + (corner == 0 || corner == 3 ? y : 15-y), 0);
						}
					}
				}
				frame++;
			}
		}
		SmartTexture sheet = new SmartTexture(image);
		TextureCache.put(key, sheet);
		return sheet;
	}

	static int connect(int shore, int cell, int[] map, int width) {
		int edges = shore - DungeonTileSheet.WATER;
		int corners = (map[cell-width+1] == Terrain.WATER ? 1 : 0)
				| (map[cell+width+1] == Terrain.WATER ? 2 : 0)
				| (map[cell+width-1] == Terrain.WATER ? 4 : 0)
				| (map[cell-width-1] == Terrain.WATER ? 8 : 0);
		int frame = frames[edges][corners & edges & ((edges >> 1) | (edges << 3))];
		return frame == 0 ? shore : frame;
	}
}
