package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;

public class EclipseRing extends Image {

	private final Level level;
	private final int cell;
	private float age;

	public static void show(int cell) {
		Level level = Dungeon.level;
		if (!(Game.scene() instanceof GameScene) || level == null || !level.heroFOV[cell]) return;
		Game.runOnRenderThread(() -> {
			if (!Game.switchingScene() && level == Dungeon.level && level.heroFOV[cell]) {
				GameScene.effect(new EclipseRing(level, cell));
			}
		});
	}

	private EclipseRing(Level level, int cell) {
		super(ring());
		this.level = level;
		this.cell = cell;
		PointF center = DungeonTilemap.raisedTileCenterToWorld(cell);
		originToCenter();
		x = center.x - origin.x;
		y = center.y - origin.y;
		scale.set(0.1f);
	}

	private static SmartTexture ring() {
		if (TextureCache.contains(EclipseRing.class)) return TextureCache.get(EclipseRing.class);
		Pixmap pixels = new Pixmap(160, 160, Pixmap.Format.RGBA8888);
		pixels.setBlending(Pixmap.Blending.None);
		// 内侧渐暗，外沿留一圈月光，中心保持透明。
		for (int y = 0; y < 160; y++) {
			for (int x = 0; x < 160; x++) {
				float d = (float)Math.hypot(x - 79.5, y - 79.5);
				float shadow = Math.max(0, 1 - Math.abs(d - 68) / (d < 68 ? 16 : 3));
				float rim = Math.max(0, 1 - Math.abs(d - 71) / 1.6f);
				int alpha = Math.round(Math.max(shadow * 235, rim * 198));
				if (alpha > 0) pixels.drawPixel(x, y, (d < 70.5f ? 0x0B041500 : 0xB288EF00) | alpha);
			}
		}
		SmartTexture texture = new SmartTexture(pixels, SmartTexture.LINEAR, SmartTexture.CLAMP, false);
		TextureCache.put(EclipseRing.class, texture);
		return texture;
	}

	@Override
	public void update() {
		age += Game.elapsed / 0.62f;
		if (age >= 1 || Dungeon.level != level || !level.heroFOV[cell]) {
			killAndErase();
			destroy();
			return;
		}
		scale.set(0.1f + 1.9f * age * (1.45f - 0.45f * age));
		alpha(1 - age * age);
	}
}
