package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.utils.PointF;

public class ImpactBurst extends Group {

	public enum Kind { STEP, SPLASH, BLOCK, BREAK, SPELL, KINETIC, HIT, STATUS }

	private final ColorBlock[] sparks = new ColorBlock[12];
	private float x, y, elapsed, duration;
	private int cell;
	private Kind kind;
	private Level level;

	public ImpactBurst() {
		for (int i = 0; i < sparks.length; i++) {
			sparks[i] = new ColorBlock(1, 1, 0xFFFFFFFF);
			sparks[i].origin.set(0.5f);
			add(sparks[i]);
		}
	}

	public static void hit(CharSprite sprite, int cell, Kind kind, int color) {
		if (sprite == null || !sprite.visible) return;
		Level level = Dungeon.level;
		Game.runOnRenderThread(() -> {
			if (!Game.switchingScene() && level == Dungeon.level && sprite.visible && sprite.parent != null) {
				show(cell, sprite.center(), kind, color);
			}
		});
	}

	public static void water(int cell, boolean landing) {
		show(cell, DungeonTilemap.tileCenterToWorld(cell), landing ? Kind.SPLASH : Kind.STEP, waterColor());
	}

	static int waterColor() {
		int color;
		String texture = Dungeon.level.waterTex();
		if (texture == null) return 0x70E7DC;
		switch (texture) {
			case Assets.Environment.WATER_HALLS:
			case Assets.Environment.WATER_E:
				color = 0xFF983C;
				break;
			case Assets.Environment.WATER_CITY:
			case Assets.Environment.WATER_D:
			case Assets.Environment.WATER_B:
				color = 0xFF9285;
				break;
			case Assets.Environment.WATER_A:
				color = 0xF5D790;
				break;
			default:
				color = 0x70E7DC;
		}
		return color;
	}

	private static void show(int cell, PointF center, Kind kind, int color) {
		if (cell < 0 || cell >= Dungeon.level.length() || !Dungeon.level.heroFOV[cell]) return;
		ImpactBurst burst = GameScene.impactBurst();
		if (burst != null) burst.reset(cell, center, kind, color);
	}

	private void reset(int cell, PointF center, Kind kind, int color) {
		revive();
		level = Dungeon.level;
		this.cell = cell;
		this.kind = kind;
		x = center.x;
		y = center.y;
		elapsed = 0;
		duration = kind == Kind.STEP ? 0.18f : kind == Kind.BLOCK ? 0.23f : 0.32f;
		for (int i = 0; i < sparks.length; i++) {
			ColorBlock spark = sparks[i];
			spark.revive();
			spark.visible = kind == Kind.HIT || kind == Kind.STATUS ? i < 4 : kind != Kind.STEP || i < 6;
			spark.hardlight(i % 3 == 0 ? 0xFFFFFF : color);
		}
		place(0);
	}

	@Override
	public void update() {
		elapsed += Game.elapsed;
		if (elapsed >= duration || level != Dungeon.level || !level.heroFOV[cell]) {
			kill();
			level = null;
		} else {
			place(elapsed / duration);
		}
	}

	// 使用固定轨迹，画面帧率和粒子数量都不应影响游戏随机序列。
	private void place(float t) {
		float out = t * (2 - t);
		for (int i = 0; i < sparks.length; i++) {
			ColorBlock s = sparks[i];
			if (!s.visible) continue;
			float a = i * 30f;
			float r = 4 + 8 * out;
			float length = 3 * (1 - t);
			if (kind == Kind.HIT || kind == Kind.STATUS) {
				float side = i % 2 == 0 ? 1 : -1;
				s.x = x + side * (3 + 4 * out);
				s.y = y + (i < 2 ? -3 : 3) - (kind == Kind.STATUS ? 5 * t : 0);
				s.angle = kind == Kind.STATUS ? 90 : side * (i < 2 ? -35 : 35);
				s.size(1 + 2 * (1 - out), 1);
			} else if (kind == Kind.STEP || kind == Kind.SPLASH) {
				float size = kind == Kind.STEP ? 0.52f : 1f;
				float side = i % 2 == 0 ? 1 : -1;
				s.x = x + side * size * (2 + (6 + i / 2) * t);
				s.y = y + size * ((i / 2) % 3 - (22 + (i / 2) % 4 * 6) * t * (1 - t));
				s.angle = side * (25 + 125 * t);
				s.size(1, 1 + length * size * 0.5f);
			} else {
				boolean shield = kind == Kind.BLOCK || kind == Kind.BREAK;
				if (shield) {
					r = 8 + (kind == Kind.BREAK ? 8 * out : 2 * (1 - out));
					length = kind == Kind.BREAK ? 4 - 3 * t : 4;
					a += kind == Kind.BREAK ? (i % 2 == 0 ? 14 : -14) * t : 0;
				} else if (kind == Kind.KINETIC) {
					a += out * 50;
					r += (i % 2) * 3;
					length *= 1.7f;
				} else {
					a -= 25 * (1 - out);
					r += i % 3 == 0 ? 3 : 0;
				}
				s.x = x + r * (float)Math.cos(Math.toRadians(a));
				s.y = y + r * (float)Math.sin(Math.toRadians(a));
				s.angle = a + (shield ? 90 : 0);
				s.size(Math.max(1, length), 1);
			}
			s.alpha(Math.min(1, 1.6f * (1 - t)));
		}
	}
}
