package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ConeAOE;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.glwrap.Quad;
import com.watabou.noosa.Game;
import com.watabou.noosa.NoosaScript;
import com.watabou.noosa.Visual;

import java.nio.Buffer;
import java.nio.FloatBuffer;

public final class NewStarHalo extends Visual {

	private static final int TILE = DungeonTilemap.SIZE;
	private static final float FADE = 0.26f;

	private final Level level;
	private final int center;
	private final int[] cells;
	private final SmartTexture ring;
	private final FloatBuffer vertices;
	private final float[] quad = new float[16];
	private final float radius, sweep;
	private float elapsed;

	public static void show(ConeAOE area, int radius) {
		Level level = Dungeon.level;
		int center = area.coreRay.sourcePos;
		if (radius <= 0 || area.cells.isEmpty() || !level.heroFOV[center]) return;
		Game.runOnRenderThread(() -> {
			if (!Game.switchingScene() && level == Dungeon.level && level.heroFOV[center]) {
				GameScene.effect(new NewStarHalo(level, center, area, radius));
			}
		});
	}

	private NewStarHalo(Level level, int center, ConeAOE area, int radius) {
		super((center % level.width() - radius) * TILE, (center / level.width() - radius) * TILE,
				(2 * radius + 1) * TILE, (2 * radius + 1) * TILE);
		this.level = level;
		this.center = center;
		this.radius = radius;
		sweep = Math.min(0.3f, 0.12f + 0.033f * radius);
		cells = new int[area.cells.size()];
		int i = 0;
		for (int cell : area.cells) cells[i++] = cell;
		vertices = Quad.createSet(cells.length);
		ring = texture();
	}

	private static SmartTexture texture() {
		if (TextureCache.contains(NewStarHalo.class)) return TextureCache.get(NewStarHalo.class);
		Pixmap pixels = new Pixmap(128, 128, Pixmap.Format.RGBA8888);
		pixels.setBlending(Pixmap.Blending.None);
		for (int y = 0; y < 128; y++) {
			for (int x = 0; x < 128; x++) {
				float d = (float) Math.hypot(x - 63.5, y - 63.5) - 54;
				float light = Math.max(0, 1 - Math.abs(d) / 1.45f);
				float glow = Math.max(0, 1 - Math.abs(d) / (d > 0 ? 5 : 15));
				int alpha = Math.round(135 * light + 110 * glow * glow);
				if (alpha > 0) pixels.drawPixel(x, y, (light > 0 ? 0xFFFAC600 : 0xFFBB4300) | alpha);
			}
		}
		SmartTexture ring = new SmartTexture(pixels, SmartTexture.LINEAR, SmartTexture.CLAMP, false);
		TextureCache.put(NewStarHalo.class, ring);
		return ring;
	}

	@Override
	public void update() {
		elapsed += Game.elapsed;
		if (elapsed >= sweep + FADE || Dungeon.level != level || !level.heroFOV[center]) {
			killAndErase();
		} else if (elapsed > sweep) {
			float t = (elapsed - sweep) / FADE;
			alpha(1 - t * t);
		}
	}

	@Override
	public void draw() {
		if (Dungeon.level != level) return;
		super.draw();
		float t = Math.min(1, elapsed / sweep);
		// 亮边在最外圈格内停下，把外侧留给柔光，避免斜向的格角截断圆弧。
		float reach = 0.5f + (radius - 0.62f) * t * (1.6f - 0.6f * t);
		float uv = 54f / (128 * reach);
		// 对同一张扩散的光环按命中格裁切，一次提交所有可见格，墙后和视野外不亮。
		((Buffer) vertices).position(0);
		for (int cell : cells) {
			if (!level.heroFOV[cell]) continue;
			float dx = cell % level.width() - center % level.width();
			float dy = cell / level.width() - center / level.width();
			float left = (radius + dx) * TILE;
			float top = (radius + dy) * TILE;
			Quad.fill(quad, left, left + TILE, top, top + TILE,
					0.5f + (dx - 0.5f) * uv, 0.5f + (dx + 0.5f) * uv,
					0.5f + (dy - 0.5f) * uv, 0.5f + (dy + 0.5f) * uv);
			vertices.put(quad);
		}
		int count = vertices.position() / 16;
		NoosaScript script = NoosaScript.get();
		ring.bind();
		script.camera(camera());
		script.uModel.valueM4(matrix);
		script.lighting(rm, gm, bm, am, ra, ga, ba, aa);
		script.drawQuadSet(vertices, count);
	}
}
