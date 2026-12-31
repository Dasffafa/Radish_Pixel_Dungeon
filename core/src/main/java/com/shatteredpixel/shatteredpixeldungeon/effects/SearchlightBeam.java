package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.glwrap.Blending;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;

public class SearchlightBeam extends Image {

	private static final int TILE = DungeonTilemap.SIZE;
	public static final int ROWS = 5;
	private static final String KEY = SearchlightBeam.class.getName() + ".beam";
	private final int row;

	public SearchlightBeam(int row) {
		super(beam(), 0, row * TILE, TILE, TILE);
		this.row = row;
		visible = false;
	}

	// 整束光只生成一次，按行裁切以便在石柱和视野边缘截光。横向始终限制在报警格内。
	private static SmartTexture beam() {
		if (TextureCache.contains(KEY)) return TextureCache.get(KEY);
		int height = TILE * ROWS;
		Pixmap map = new Pixmap(TILE, height, Pixmap.Format.RGBA8888);
		map.setBlending(Pixmap.Blending.None);
		for (int y = 0; y < height; y++) {
			double t = (y + 0.5) / height;
			double radius = 0.55 + 0.45 * Math.sqrt(t);
			for (int x = 0; x < TILE; x++) {
				double dx = (2.0 * x + 1) / TILE - 1;
				double d = dx / radius;
				double edge = Math.max(0, 1 - d*d);
				double rays = 0.73 + 0.19 * Math.cos(7*d - t) + 0.08 * Math.cos(16*d + 2*t);
				double pool = Math.exp(-6*dx*dx - 125*(t-0.08)*(t-0.08));
				double power = edge * rays * (0.82 - 0.32*t) + 0.36 * pool;
				double fade = Math.min(1, Math.min(t * 18, (1-t)*12));
				int alpha = (int)Math.round(225 * Math.min(1, power) * fade);
				map.drawPixel(x, y, 0xFFDB8300 | alpha);
			}
		}
		SmartTexture texture = new SmartTexture(map, SmartTexture.LINEAR, SmartTexture.CLAMP, false);
		TextureCache.put(KEY, texture);
		return texture;
	}

	protected final void illuminate(int cell) {
		alpha(0.86f + 0.04f * (float)Math.sin(Game.timeTotal * 2.4f));
		if (row == 0) AtmosphericLight.onTile(this, cell, 0xFFD386, 0.42f);
	}

	@Override
	public void draw() {
		Blending.setLightMode();
		try {
			super.draw();
		} finally {
			Blending.setNormalMode();
		}
	}
}
