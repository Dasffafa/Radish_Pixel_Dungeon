package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.glwrap.Blending;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;

public class ClockLight extends Image {

	private static final int TILE = DungeonTilemap.SIZE;
	private static final String KEY = ClockLight.class.getName();

	public ClockLight() {
		super(mark());
		origin.set(TILE / 2f);
		visible = false;
	}

	// 一格一个指向钟臂末端的刻度，关闭环境光后仍能辨认受影响的格子。
	private static SmartTexture mark() {
		if (TextureCache.contains(KEY)) return TextureCache.get(KEY);
		Pixmap map = new Pixmap(TILE, TILE, Pixmap.Format.RGBA8888);
		map.setBlending(Pixmap.Blending.None);
		for (int x = 0; x < TILE; x++) {
			double d = Math.abs(x + 0.5 - TILE / 2.0);
			for (int y = 0; y < TILE; y++) {
				double ridge = y - 4 - d * 0.8;
				double tick = Math.max(0, Math.min(1, 6 - d)) * Math.exp(-0.48*ridge*ridge);
				int alpha = (int)(118 * Math.exp(-d*d/12) + 137 * tick);
				map.drawPixel(x, y, 0x74E8FF00 | alpha);
			}
		}
		SmartTexture texture = new SmartTexture(map, SmartTexture.LINEAR, SmartTexture.CLAMP, false);
		TextureCache.put(KEY, texture);
		return texture;
	}

	protected final void illuminate(int cell) {
		alpha(0.88f + 0.06f * (float)Math.sin(Game.timeTotal * 3f));
		AtmosphericLight.onTile(this, cell, 0x65C9FF, 0.22f);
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
