package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;

/**
 * 极简第一人称射线渲染器。
 * 用现有地牢网格生成墙壁/地面/天花板的伪 3D 画面，并提供移动/转向按钮。
 */
public class FirstPersonView extends Group {

	private static final int W = 160;
	private static final int H = 120;
	private static final float FOV = 0.66f;

	private final Pixmap pixmap;
	private final Texture texture;
	private final Image screen;

	private StyledButton forward;
	private StyledButton backward;
	private StyledButton turnLeft;
	private StyledButton turnRight;

	private float yaw = 0f;
	private int lastPos = -1;
	private boolean dirty = true;

	public FirstPersonView() {
		pixmap = new Pixmap(W, H, Pixmap.Format.RGBA8888);
		texture = new Texture(pixmap);
		texture.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);

		screen = new Image(texture);
		screen.camera = PixelScene.uiCamera;
		add(screen);

		forward = makeButton("↑", new Runnable() {
			@Override public void run() { move(true); }
		});
		backward = makeButton("↓", new Runnable() {
			@Override public void run() { move(false); }
		});
		turnLeft = makeButton("←", new Runnable() {
			@Override public void run() { turn(-1); }
		});
		turnRight = makeButton("→", new Runnable() {
			@Override public void run() { turn(1); }
		});
	}

	private StyledButton makeButton(String label, final Runnable action) {
		StyledButton button = new StyledButton(Chrome.Type.GREY_BUTTON_TR, label, 12) {
			@Override
			protected void onClick() {
				action.run();
			}
		};
		button.camera = PixelScene.uiCamera;
		add(button);
		return button;
	}

	@Override
	public void update() {
		super.update();
		if (PixelScene.uiCamera == null) {
			return;
		}
		float cw = PixelScene.uiCamera.width;
		float ch = PixelScene.uiCamera.height;
		screen.x = 0;
		screen.y = 0;
		screen.scale.set(cw / W, ch / H);

		float bw = 26, bh = 22;
		forward.setRect(cw / 2 - bw / 2, 50, bw, bh);
		backward.setRect(cw / 2 - bw / 2, 24, bw, bh);
		turnLeft.setRect(cw / 2 - 76, 24, bw, bh);
		turnRight.setRect(cw / 2 + 50, 24, bw, bh);

		if (Dungeon.hero == null || Dungeon.level == null) {
			return;
		}
		if (Dungeon.hero.pos != lastPos || dirty) {
			lastPos = Dungeon.hero.pos;
			dirty = false;
			render();
		}
	}

	private void render() {
		int width = Dungeon.level.width();
		int height = Dungeon.level.height();
		int heroPos = Dungeon.hero.pos;
		int heroX = heroPos % width;
		int heroY = heroPos / width;

		// ceiling / floor
		for (int y = 0; y < H; y++) {
			boolean ceiling = y < H / 2;
			float t = ceiling ? y / (float) (H / 2) : (y - H / 2) / (float) (H / 2);
			int r = ceiling ? (int) (28 + 12 * t) : (int) (42 + 30 * (1 - t));
			int g = ceiling ? (int) (25 + 10 * t) : (int) (36 + 24 * (1 - t));
			int b = ceiling ? (int) (22 + 8 * t) : (int) (30 + 20 * (1 - t));
			pixmap.setColor(Color.rgba8888(r / 255f, g / 255f, b / 255f, 1f));
			pixmap.fillRectangle(0, y, W, 1);
		}

		double dirX = Math.cos(yaw);
		double dirY = Math.sin(yaw);
		double planeX = -dirY * FOV;
		double planeY = dirX * FOV;
		double[] wallDist = new double[W];

		for (int x = 0; x < W; x++) {
			double cameraX = 2.0 * x / W - 1.0;
			double rayX = dirX + planeX * cameraX;
			double rayY = dirY + planeY * cameraX;

			int mapX = heroX;
			int mapY = heroY;

			double deltaX = rayX == 0 ? Double.MAX_VALUE : Math.abs(1.0 / rayX);
			double deltaY = rayY == 0 ? Double.MAX_VALUE : Math.abs(1.0 / rayY);

			int stepX = rayX < 0 ? -1 : 1;
			int stepY = rayY < 0 ? -1 : 1;

			double sideX = rayX < 0 ? (heroX - mapX) * deltaX : (mapX + 1.0 - heroX) * deltaX;
			double sideY = rayY < 0 ? (heroY - mapY) * deltaY : (mapY + 1.0 - heroY) * deltaY;

			boolean hit = false;
			int side = 0;
			int tile = Terrain.WALL;

			for (int depth = 0; depth < 40 && !hit; depth++) {
				if (sideX < sideY) {
					sideX += deltaX;
					mapX += stepX;
					side = 0;
				} else {
					sideY += deltaY;
					mapY += stepY;
					side = 1;
				}
				if (mapX < 0 || mapX >= width || mapY < 0 || mapY >= height) {
					break;
				}
				int cell = mapX + mapY * width;
				if (Dungeon.level.solid[cell]) {
					hit = true;
					tile = Dungeon.level.map[cell];
				}
			}

			if (!hit) {
				continue;
			}

			double perp = side == 0 ? sideX - deltaX : sideY - deltaY;
			perp = Math.max(0.05, perp);
			wallDist[x] = perp;
			int lineHeight = (int) (H / perp);
			int drawStart = Math.max(0, H / 2 - lineHeight / 2);
			int drawEnd = Math.min(H, H / 2 + lineHeight / 2);

			float shade = Math.max(0.18f, 1f / (1f + (float) perp * 0.14f));
			if (side == 1) {
				shade *= 0.72f;
			}

			int r = 120, g = 112, b = 96;
			if (tile == Terrain.WATER) {
				r = 50; g = 92; b = 122;
			} else if (tile == Terrain.DOOR || tile == Terrain.OPEN_DOOR) {
				r = 128; g = 82; b = 48;
			} else if (tile == Terrain.WALL_DECO) {
				r = 138; g = 128; b = 108;
			} else if (tile == Terrain.GRASS || tile == Terrain.HIGH_GRASS) {
				r = 60; g = 100; b = 52;
			}

			pixmap.setColor(Color.rgba8888(
					r / 255f * shade, g / 255f * shade, b / 255f * shade, 1f));
			pixmap.fillRectangle(x, drawStart, 1, Math.max(1, drawEnd - drawStart));

			// simple brick line to make wall depth readable
			if (lineHeight > 8 && side == 0) {
				pixmap.setColor(Color.rgba8888(r / 255f * shade * 1.15f,
						g / 255f * shade * 1.15f, b / 255f * shade * 1.15f, 1f));
				pixmap.drawLine(x, drawStart + lineHeight / 2,
						x, drawStart + lineHeight / 2);
			}
		}

		// simple billboards for visible enemies
		for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (mob.pos == heroPos || !Dungeon.level.heroFOV[mob.pos]) {
				continue;
			}
			int mx = mob.pos % width;
			int my = mob.pos / width;
			double rx = mx - heroX;
			double ry = my - heroY;
			double invDet = 1.0 / (planeX * dirY - dirX * planeY);
			double tx = invDet * (dirY * rx - dirX * ry);
			double ty = invDet * (-planeY * rx + planeX * ry);
			if (ty <= 0.2) {
				continue;
			}
			int sx = (int) ((W / 2.0) * (1.0 + tx / ty));
			if (sx < 0 || sx >= W || ty >= wallDist[sx]) {
				continue;
			}
			int size = Math.max(5, (int) (H / ty * 0.7));
			int sw = Math.max(3, size / 2);
			int top = Math.max(0, H / 2 - size / 2);
			int bottom = Math.min(H, H / 2 + size / 2);
			int color = mob.alignment == com.shatteredpixel.shatteredpixeldungeon.actors.Char.Alignment.ENEMY
					? 0xB43A46FF : 0x6FA8DCFF;
			pixmap.setColor(color);
			pixmap.fillRectangle(Math.max(0, sx - sw / 2), top, sw, Math.max(1, bottom - top));
		}

		// crosshair
		pixmap.setColor(0xF2E8D0FF);
		pixmap.drawLine(W / 2 - 3, H / 2, W / 2 + 3, H / 2);
		pixmap.drawLine(W / 2, H / 2 - 3, W / 2, H / 2 + 3);

		texture.draw(pixmap, 0, 0);
	}

	private void move(boolean forward) {
		if (Dungeon.hero == null || Dungeon.level == null) {
			return;
		}
		int dx = Math.round((float) Math.cos(yaw));
		int dy = Math.round((float) Math.sin(yaw));
		if (!forward) {
			dx = -dx;
			dy = -dy;
		}
		int target = Dungeon.hero.pos + dx + dy * Dungeon.level.width();
		if (target < 0 || target >= Dungeon.level.length()) {
			return;
		}
		if (Dungeon.hero.handle(target)) {
			dirty = true;
		}
		Dungeon.observe();
		GameScene.updateFog();
	}

	private void turn(int direction) {
		yaw += direction * (float) Math.PI / 2f;
		if (yaw > Math.PI * 2) {
			yaw -= (float) Math.PI * 2;
		}
		if (yaw < 0) {
			yaw += (float) Math.PI * 2;
		}
		dirty = true;
	}

	@Override
	public void destroy() {
		super.destroy();
		if (texture != null) {
			texture.dispose();
		}
		if (pixmap != null) {
			pixmap.dispose();
		}
	}
}
