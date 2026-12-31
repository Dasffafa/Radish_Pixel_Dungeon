package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Image;

public class BridgeCrack extends Image {

	private static final String KEY = BridgeCrack.class.getName();

	public BridgeCrack(int cell) {
		super(fissure());
		point(DungeonTilemap.tileToWorld(cell));
		visible = false;
	}

	private static SmartTexture fissure() {
		if (TextureCache.contains(KEY)) return TextureCache.get(KEY);
		Pixmap map = new Pixmap(DungeonTilemap.SIZE, DungeonTilemap.SIZE, Pixmap.Format.RGBA8888);
		for (int x = 0; x <= 1; x++) {
			map.setColor(x == 0 ? 0x390E03FF : 0xFFD37BFF);
			map.drawLine(9+x, 0, 5+x, 5);
			map.drawLine(5+x, 5, 9+x, 8);
			map.drawLine(9+x, 8, 4+x, 15);
			map.drawLine(7+x, 6, 12+x, 5);
			map.drawLine(6+x, 12, 2+x, 10);
		}
		SmartTexture texture = new SmartTexture(map, SmartTexture.NEAREST, SmartTexture.CLAMP, false);
		TextureCache.put(KEY, texture);
		return texture;
	}

	protected final void illuminate(int cell, boolean falling) {
		alpha(falling ? 1f : 0.85f);
		AtmosphericLight.onTile(this, cell, 0xFF9839, falling ? 0.36f : 0.18f);
	}
}
