package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;
import com.watabou.utils.RectF;

import java.util.ArrayList;
import java.util.HashSet;

public final class StatueSlide {
	private static final float DURATION = 0.15f;

	private StatueSlide() {}

	public static void play(Level level, int[] from, int[] to, ArrayList<Integer> moves, boolean hooked, Callback landed) {
		Actor.add(new Actor() {
			private int remaining;
			{
				actPriority = VFX_PRIO;
			}

			@Override
			protected boolean act() {
				Actor.remove(this);
				Game.runOnRenderThread(() -> {
					if (Dungeon.level != level || Game.switchingScene()) {
						next();
						return;
					}
					for (int i : moves) {
						if (!hooked && !level.heroFOV[from[i]] && !level.heroFOV[to[i]]) continue;
						remaining++;
						move(from[i], to[i], hooked, () -> {
							if (--remaining == 0) {
								if (Dungeon.level == level && !Game.switchingScene()) landed.call();
								next();
							}
						});
					}
					if (remaining == 0) {
						landed.call();
						next();
					}
				});
				return false;
			}
		});
	}

	// 地形图块把雕像下半身和地砖画在了一起。两侧最外列只有地砖，
	// 用它们识别背景色，移动时只绘制雕像。两种朝向各缓存一张。
	private static SmartTexture statueBase(String atlas, RectF frame) {
		String key = "moving-statue:" + atlas;
		if (TextureCache.contains(key)) return TextureCache.get(key);

		Pixmap source = TextureCache.get(atlas).bitmap;
		int left = Math.round(frame.left * source.getWidth());
		int top = Math.round(frame.top * source.getHeight());
		HashSet<Integer> floor = new HashSet<>();
		for (int y = 0; y < 16; y++) {
			floor.add(source.getPixel(left, top + y));
			floor.add(source.getPixel(left + 15, top + y));
		}
		Pixmap pixels = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
		pixels.setBlending(Pixmap.Blending.None);
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int pixel = source.getPixel(left + x, top + y);
				if (!floor.contains(pixel)) pixels.drawPixel(x, y, pixel);
			}
		}
		SmartTexture result = new SmartTexture(pixels);
		TextureCache.put(key, result);
		return result;
	}

	// 沿用场地的上下两片贴图和角色击退的匀减速曲线。
	private static void move(int from, int to, boolean hooked, Callback landed) {
		boolean left = CityBossLevel.statueFacesLeft(from);
		String texture = left ? Assets.Environment.CITY_BOSS : Dungeon.level.tilesTex();
		TextureFilm film = new TextureFilm(texture, 16, 16);
		PointF start = DungeonTilemap.tileToWorld(from), end = DungeonTilemap.tileToWorld(to);
		Image top = new Image(texture);
		top.frame(film.get(left ? 14 * 8 + 4 : DungeonTileSheet.STATUE_OVERHANG));
		top.x = start.x;
		top.y = start.y - 16;
		RectF feet = film.get(left ? 15 * 8 + 4 : DungeonTileSheet.RAISED_STATUE);
		Image bottom = new Image(statueBase(texture, feet)) {
			private float elapsed;

			@Override
			public void update() {
				super.update();
				elapsed += Game.elapsed;
				if (elapsed >= DURATION) {
					top.killAndErase();
					killAndErase();
					landed.call();
					return;
				}
				float t = elapsed / DURATION;
				t *= 2 - t;
				top.x = x = start.x + (end.x - start.x) * t;
				y = start.y + (end.y - start.y) * t;
				top.y = y - 16;
			}
		};
		bottom.point(start);
		// 只有勾爪牵引时的临时图像越过迷雾。炮弹击退和落地地形仍按视野显示。
		if (hooked) {
			GameScene.effectOverFog(top);
			GameScene.effectOverFog(bottom);
		} else {
			GameScene.effect(top);
			GameScene.effect(bottom);
		}
	}
}
