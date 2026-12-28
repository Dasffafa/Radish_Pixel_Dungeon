package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;

import java.util.ArrayList;

public final class StatueSlide {
	private static final float DURATION = 0.15f;

	private StatueSlide() {}

	public static void play(Level level, int[] from, int[] to, ArrayList<Integer> moves, Callback landed) {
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
						if (!level.heroFOV[from[i]] && !level.heroFOV[to[i]]) continue;
						remaining++;
						move(from[i], to[i], () -> {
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

	// 沿用场地的上下两片贴图和角色击退的匀减速曲线。
	private static void move(int from, int to, Callback landed) {
		boolean left = from % Dungeon.level.width() > Dungeon.level.width() / 2;
		String texture = left ? Assets.Environment.CITY_BOSS : Dungeon.level.tilesTex();
		TextureFilm film = new TextureFilm(texture, 16, 16);
		PointF start = DungeonTilemap.tileToWorld(from), end = DungeonTilemap.tileToWorld(to);
		Image top = new Image(texture);
		top.frame(film.get(left ? 14 * 8 + 4 : DungeonTileSheet.STATUE_OVERHANG));
		top.x = start.x;
		top.y = start.y - 16;
		Image bottom = new Image(texture) {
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
		bottom.frame(film.get(left ? 15 * 8 + 4 : DungeonTileSheet.RAISED_STATUE));
		bottom.point(start);
		GameScene.effect(top);
		GameScene.effect(bottom);
	}
}
