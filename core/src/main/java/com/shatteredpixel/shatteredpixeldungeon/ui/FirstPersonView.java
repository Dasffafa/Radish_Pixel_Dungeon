package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.watabou.gltextures.TextureCache;
import com.watabou.utils.RectF;
import com.watabou.utils.Signal;
import com.watabou.gltextures.SmartTexture;
import com.watabou.glwrap.Texture;
import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.watabou.input.KeyEvent;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;

/**
 * 极简第一人称射线渲染器。
 * 用现有地牢网格生成墙壁/地面/天花板的伪 3D 画面，并提供移动/转向按钮。
 */
public class FirstPersonView extends Group implements Signal.Listener<KeyEvent> {

	private static final int W = 800;
	private static final int H = 450;
	private static final float FOV = 0.68f;
	private static final float WALL_HEIGHT = 1.6f;

	private final Pixmap pixmap;
	private final SmartTexture texture;
	private final Image screen;

	private StyledButton forward;
	private StyledButton backward;
	private StyledButton turnLeft;
	private StyledButton turnRight;

	private float yaw = 0f;
	private float targetYaw = 0f;
	private int lastPos = -1;
	private boolean dirty = true;
	private int turnHeld = 0;
	private int moveHeld = 0;
	private int strafeHeld = 0;
	private boolean keyForward, keyBack, keyLeft, keyRight;
	private float moveTimer = 0f;
	private float turnHeldTime = 0f;
	private RenderedTextBlock compass;
	private int lastLookX = Integer.MIN_VALUE;
	private int lastLookY = Integer.MIN_VALUE;
	private boolean touchLooking;
	private boolean skipLookFrame = false;
	private float viewX, viewY;
	private boolean viewInitialized = false;
	private float bobPhase = 0f;
	private float bump = 0f;
	private float bumpCooldown = 0f;
	private int bobOffset = 0;
	private float pitch = 0f;
	private int pitchOffset = 0;

	private FirstPerson3DView world3d;
	private SmartTexture shopkeeper8;
	private SmartTexture blacksmith8;
	private SmartTexture ghost8;

	public FirstPersonView() {
		pixmap = new Pixmap(W, H, Pixmap.Format.RGBA8888);
		texture = new SmartTexture(pixmap, Texture.LINEAR, Texture.CLAMP, false);

		screen = new Image(texture);
		screen.camera = PixelScene.uiCamera;
		screen.visible = false;
		add(screen);

		try {
			world3d = new FirstPerson3DView();
		} catch (Throwable t) {
			t.printStackTrace();
			Gdx.app.error("FirstPerson3D", "3D init failed, fallback to raycaster", t);
			world3d = null;
			screen.visible = true;
		}


		forward = makeMoveButton("", 1);
		backward = makeMoveButton("", -1);
		turnLeft = makeTurnButton("", -1);
		turnRight = makeTurnButton("", 1);

		transparentArrow(forward, -90);
		transparentArrow(backward, 90);
		transparentArrow(turnLeft, 180);
		transparentArrow(turnRight, 0);

		compass = PixelScene.renderTextBlock(9);
		compass.camera = PixelScene.uiCamera;
		compass.hardlight(0xF2E8D0);
		add(compass);

		KeyEvent.addKeyListener(this);

		if (Gdx.app.getType() == Application.ApplicationType.Desktop) {
			Gdx.input.setCursorCatched(true);
			Gdx.input.setCursorPosition(Gdx.graphics.getWidth() / 2, Gdx.graphics.getHeight() / 2);
			lastLookX = Integer.MIN_VALUE;
			skipLookFrame = true;
		}
	}

	private void transparentArrow(StyledButton button, float angle) {
		button.skin.alpha(0f);
		Image arrow = arrowIcon(angle);
		arrow.alpha(0.65f);
		button.icon(arrow);
	}

	private Image arrowIcon(float angle) {
		Pixmap arrow = new Pixmap(13, 13, Pixmap.Format.RGBA8888);
		arrow.setColor(1f, 1f, 1f, 1f);
		arrow.fillTriangle(2, 2, 2, 10, 11, 6);
		SmartTexture texture = new SmartTexture(arrow);
		Image icon = new Image(texture);
		icon.origin.set(icon.width() / 2f, icon.height() / 2f);
		icon.angle = angle;
		return icon;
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

	private StyledButton makeMoveButton(String label, final int direction) {
		StyledButton button = new StyledButton(Chrome.Type.GREY_BUTTON_TR, label, 12) {
			@Override
			protected void onPointerDown() {
				moveHeld = direction;
				moveTimer = 0.3f;
				move(direction > 0);
			}

			@Override
			protected void onPointerUp() {
				if (moveHeld == direction) {
					moveHeld = 0;
				}
			}
		};
		button.camera = PixelScene.uiCamera;
		add(button);
		return button;
	}

	private StyledButton makeStrafeButton(String label, final int direction) {
		StyledButton button = new StyledButton(Chrome.Type.GREY_BUTTON_TR, label, 12) {
			@Override
			protected void onPointerDown() {
				strafeHeld = direction;
				moveTimer = 0.25f;
				strafe(direction);
			}

			@Override
			protected void onPointerUp() {
				if (strafeHeld == direction) {
					strafeHeld = 0;
				}
			}
		};
		button.camera = PixelScene.uiCamera;
		add(button);
		return button;
	}

	@Override
	public boolean onSignal(KeyEvent event) {
		if (!visible) {
			return false;
		}
		boolean handled = true;
		switch (event.code) {
			case Input.Keys.W:
			case Input.Keys.UP:
				keyForward = event.pressed;
				break;
			case Input.Keys.S:
			case Input.Keys.DOWN:
				keyBack = event.pressed;
				break;
			case Input.Keys.A:
			case Input.Keys.LEFT:
				keyLeft = event.pressed;
				break;
			case Input.Keys.D:
			case Input.Keys.RIGHT:
				keyRight = event.pressed;
				break;
			default:
				handled = false;
		}
		return handled;
	}

	private StyledButton makeTurnButton(String label, final int direction) {
		StyledButton button = new StyledButton(Chrome.Type.GREY_BUTTON_TR, label, 12) {
			@Override
			protected void onPointerDown() {
				turnHeld = direction;
				turnHeldTime = 0f;
				// 点击立即转 45°，长按继续平滑转
				turn(direction);
			}

			@Override
			protected void onPointerUp() {
				if (turnHeld == direction) {
					turnHeld = 0;
				}
			}
		};
		button.camera = PixelScene.uiCamera;
		add(button);
		return button;
	}

	public void render3D() {
		if (world3d != null && !world3d.failed()) {
			world3d.renderWorld();
		}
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
		updateLook();

		float bw = 24, bh = 20;
		// 四个箭头放在对称的四个位置：上、左下、右下、下
		float cx = cw / 2 - bw / 2;
		forward.setRect(cx, ch * 0.18f, bw, bh);
		turnLeft.setRect(cw * 0.06f, ch * 0.60f, bw, bh);
		turnRight.setRect(cw * 0.94f - bw, ch * 0.60f, bw, bh);
		backward.setRect(cx, ch * 0.82f, bw, bh);

		int frameForward = (keyForward ? 1 : 0) - (keyBack ? 1 : 0);
		int frameStrafe = (keyRight ? 1 : 0) - (keyLeft ? 1 : 0);
		if (frameForward != 0 || frameStrafe != 0) {
			moveTimer -= Game.elapsed;
			if (moveTimer <= 0f) {
				move(frameForward, frameStrafe);
				moveTimer = 0.24f;
			}
		} else {
			moveTimer = 0f;
		}
		if (turnHeld != 0) {
			turnHeldTime += Game.elapsed;
			targetYaw += turnHeld * 2.4f * Game.elapsed;
			normalizeTargetYaw();
			dirty = true;
		}
		if (compass != null) {
			compass.text(compassText());
			compass.setPos(cw / 2 - compass.width() / 2, 10);
		}

		if (Dungeon.hero == null || Dungeon.level == null) {
			return;
		}

		if (!viewInitialized) {
			viewX = Dungeon.hero.pos % Dungeon.level.width();
			viewY = Dungeon.hero.pos / Dungeon.level.width();
			viewInitialized = true;
		}
		float targetX = Dungeon.hero.pos % Dungeon.level.width();
		float targetY = Dungeon.hero.pos / Dungeon.level.width();
		float moveX = targetX - viewX;
		float moveY = targetY - viewY;
		if (Math.abs(moveX) > 0.01f || Math.abs(moveY) > 0.01f) {
			// 相机直接跟到英雄格，避免平滑插值穿墙时看到建筑外面
			viewX = targetX;
			viewY = targetY;
			dirty = true;
		} else {
			viewX = targetX;
			viewY = targetY;
			bobPhase = 0f;
		}
		if (bump > 0f) {
			bump = Math.max(0f, bump - Game.elapsed);
		}
		if (bumpCooldown > 0f) {
			bumpCooldown = Math.max(0f, bumpCooldown - Game.elapsed);
		}
		bobOffset = 0;
		pitchOffset = (int) (pitch * H * 0.85f);

		float yawDelta = targetYaw - yaw;
		while (yawDelta > Math.PI) yawDelta -= Math.PI * 2;
		while (yawDelta < -Math.PI) yawDelta += Math.PI * 2;
		if (Math.abs(yawDelta) > 0.0005f) {
			yaw += yawDelta * Math.min(1f, Game.elapsed * 18f);
			normalizeYaw();
			dirty = true;
		}

		if (world3d != null && world3d.failed()) {
			world3d.visible = false;
			world3d = null;
			screen.visible = true;
			dirty = true;
		}
		if (world3d != null) {
			world3d.updateView(viewX, viewY, yaw, pitch);
		}
		if (Dungeon.hero.pos != lastPos || dirty) {
			lastPos = Dungeon.hero.pos;
			dirty = false;
			if (world3d == null) {
				render();
			}
		}
	}

	private void render() {
		int width = Dungeon.level.width();
		int height = Dungeon.level.height();
		int heroPos = Dungeon.hero.pos;
		double heroX = viewX;
		double heroY = viewY;
		int mapStartX = (int) Math.floor(heroX);
		int mapStartY = (int) Math.floor(heroY);
		double fracX = heroX - mapStartX;
		double fracY = heroY - mapStartY;

		SmartTexture tileTexture = TextureCache.get(Dungeon.level.tilesTex());
		boolean hasTileTexture = tileTexture != null && tileTexture.bitmap != null;
		drawBackground(tileTexture, hasTileTexture, (float) heroX, (float) heroY);

		double dirX = Math.cos(yaw);
		double dirY = Math.sin(yaw);
		double planeX = -dirY * FOV;
		double planeY = dirX * FOV;
		double[] wallDist = new double[W];

		for (int x = 0; x < W; x++) {
			double cameraX = 2.0 * x / W - 1.0;
			double rayX = dirX + planeX * cameraX;
			double rayY = dirY + planeY * cameraX;

			int mapX = mapStartX;
			int mapY = mapStartY;

			double deltaX = rayX == 0 ? Double.MAX_VALUE : Math.abs(1.0 / rayX);
			double deltaY = rayY == 0 ? Double.MAX_VALUE : Math.abs(1.0 / rayY);

			int stepX = rayX < 0 ? -1 : 1;
			int stepY = rayY < 0 ? -1 : 1;

			double sideX = rayX < 0 ? fracX * deltaX : (1.0 - fracX) * deltaX;
			double sideY = rayY < 0 ? fracY * deltaY : (1.0 - fracY) * deltaY;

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
			int lineHeight = (int) (H / perp * WALL_HEIGHT);
			int horizon = H / 2 + bobOffset - pitchOffset;
			int drawStart = Math.max(0, horizon - lineHeight / 2);
			int drawEnd = Math.min(H, horizon + lineHeight / 2);

			float shade = Math.max(0.18f, 1f / (1f + (float) perp * 0.14f));
			if (side == 1) {
				shade *= 0.72f;
			}

			double wallX = side == 0 ? heroY + perp * rayY : heroX + perp * rayX;
			wallX -= Math.floor(wallX);
			int texX = Math.min(15, Math.max(0, (int) (wallX * 16)));
			int tileIndex = DungeonTileSheet.FLAT_WALL;
			if (tile == Terrain.WALL_DECO) {
				tileIndex = DungeonTileSheet.FLAT_WALL_DECO;
			} else if (tile == Terrain.DOOR || tile == Terrain.OPEN_DOOR) {
				tileIndex = DungeonTileSheet.FLAT_DOOR;
			}

			if (hasTileTexture) {
				int baseX = (tileIndex % 16) * 16;
				int baseY = (tileIndex / 16) * 16;
				for (int y = drawStart; y < drawEnd; y++) {
					int texY = Math.min(15, Math.max(0,
							(y - drawStart) * 16 / Math.max(1, drawEnd - drawStart)));
					int color = tileTexture.bitmap.getPixel(baseX + texX, baseY + texY);
					if ((color & 0xff) == 0) {
						color = 0x787060ff;
					}
					pixmap.setColor(shaded(color, shade));
					pixmap.fillRectangle(x, y, 1, 1);
				}
			} else {
				int r = 120, g = 112, b = 96;
				if (tile == Terrain.DOOR || tile == Terrain.OPEN_DOOR) {
					r = 128; g = 82; b = 48;
				} else if (tile == Terrain.WALL_DECO) {
					r = 138; g = 128; b = 108;
				}
				pixmap.setColor(Color.rgba8888(
						r / 255f * shade, g / 255f * shade, b / 255f * shade, 1f));
				pixmap.fillRectangle(x, drawStart, 1, Math.max(1, drawEnd - drawStart));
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
			double viewAngle = Math.atan2(heroY - my, heroX - mx);
			int dir = ((int) Math.round(viewAngle / (Math.PI / 4)) + 8) & 7;
			SmartTexture custom = null;
			if (mob instanceof Shopkeeper) {
				if (shopkeeper8 == null) shopkeeper8 = TextureCache.get("sprites/fp/shopkeeper8.png");
				custom = shopkeeper8;
			} else if (mob instanceof Blacksmith) {
				if (blacksmith8 == null) blacksmith8 = TextureCache.get("sprites/fp/blacksmith8.png");
				custom = blacksmith8;
			} else if (mob instanceof Ghost) {
				if (ghost8 == null) ghost8 = TextureCache.get("sprites/fp/ghost8.png");
				custom = ghost8;
			}
			if (custom != null && custom.bitmap != null) {
				RectF frame = new RectF(dir / 8f, 0, (dir + 1) / 8f, 1);
				drawBillboard(custom, frame, sx, ty, (int) (H * 0.36f), 32, dir, true);
			} else if (mob.sprite != null && mob.sprite.texture != null
					&& mob.sprite.texture.bitmap != null) {
				drawBillboard(mob.sprite.texture, mob.sprite.frame(), sx, ty,
						(int) (H * 0.34f), 30, dir, false);
			} else {
				int size = Math.min((int) (H * 0.3f), Math.max(5, (int) (H / ty * 0.7)));
				int color = mob.alignment == com.shatteredpixel.shatteredpixeldungeon.actors.Char.Alignment.ENEMY
						? 0xB43A46FF : 0x6FA8DCFF;
				pixmap.setColor(color);
				pixmap.fillRectangle(Math.max(0, sx - size / 6), H / 2 - size / 2, Math.max(3, size / 3), size);
			}
		}

		// items and other visible heaps
		for (Heap heap : Dungeon.level.heaps.valueList()) {
			if (heap.pos == heroPos || !Dungeon.level.heroFOV[heap.pos]
					|| heap.sprite == null || heap.sprite.texture == null
					|| heap.sprite.texture.bitmap == null) {
				continue;
			}
			int mx = heap.pos % width;
			int my = heap.pos / width;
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
			drawBillboard(heap.sprite.texture, heap.sprite.frame(), sx, ty,
					(int) (H * 0.22f), 10, 2, false);
		}

		// crosshair
		pixmap.setColor(0xF2E8D0FF);
		pixmap.drawLine(W / 2 - 3, H / 2, W / 2 + 3, H / 2);
		pixmap.drawLine(W / 2, H / 2 - 3, W / 2, H / 2 + 3);

		texture.bitmap(pixmap);
	}

	private void drawBackground(SmartTexture tex, boolean hasTexture, float heroX, float heroY) {
		int width = Dungeon.level.width();
		int height = Dungeon.level.height();
		int horizon = H / 2 + bobOffset - pitchOffset;
		double dirX = Math.cos(yaw);
		double dirY = Math.sin(yaw);
		double planeX = -dirY * FOV;
		double planeY = dirX * FOV;
		double rayX0 = dirX - planeX;
		double rayY0 = dirY - planeY;
		double rayX1 = dirX + planeX;
		double rayY1 = dirY + planeY;

		if (!hasTexture) {
			for (int y = 0; y < H; y++) {
				boolean ceiling = y < H / 2;
				float t = ceiling ? y / (float) (H / 2) : (y - H / 2) / (float) (H / 2);
				int r = ceiling ? (int) (28 + 12 * t) : (int) (42 + 30 * (1 - t));
				int g = ceiling ? (int) (25 + 10 * t) : (int) (36 + 24 * (1 - t));
				int b = ceiling ? (int) (22 + 8 * t) : (int) (30 + 20 * (1 - t));
				pixmap.setColor(Color.rgba8888(r / 255f, g / 255f, b / 255f, 1f));
				pixmap.fillRectangle(0, y, W, 1);
			}
			return;
		}

		for (int y = 1; y < H; y++) {
			boolean ceiling = y < horizon;
			int distanceFromHorizon = ceiling ? horizon - y : y - horizon;
			if (distanceFromHorizon <= 0) {
				continue;
			}
			double rowDistance = (H * 0.5) / distanceFromHorizon;
			double stepX = rowDistance * (rayX1 - rayX0) / W;
			double stepY = rowDistance * (rayY1 - rayY0) / W;
			double floorX = heroX + rowDistance * rayX0;
			double floorY = heroY + rowDistance * rayY0;
			float shade = Math.max(0.18f, 1f / (1f + (float) rowDistance * 0.16f));
			if (ceiling) {
				shade *= 0.65f;
			}

			for (int x = 0; x < W; x++) {
				int cellX = (int) Math.floor(floorX);
				int cellY = (int) Math.floor(floorY);
				int color = 0x2A2520ff;
				if (cellX >= 0 && cellX < width && cellY >= 0 && cellY < height) {
					int tile = Dungeon.level.map[cellX + cellY * width];
					int index = DungeonTileSheet.FLOOR;
					if (!ceiling && Dungeon.level.pit[cellX + cellY * width]) {
						color = 0x050505ff;
					} else if (!ceiling) {
						if (tile == Terrain.WATER) {
							color = 0x4A6C82ff;
						} else if (tile == Terrain.GRASS || tile == Terrain.HIGH_GRASS
								|| tile == Terrain.FURROWED_GRASS) {
							index = DungeonTileSheet.GRASS;
						}
					} else {
						index = DungeonTileSheet.FLAT_WALL;
					}
					if (color != 0x4A6C82ff) {
						float u = (float) (floorX - Math.floor(floorX));
						float v = (float) (floorY - Math.floor(floorY));
						color = sampleTile(tex, index, u, v);
					}
				}
				pixmap.setColor(shaded(color, shade));
				pixmap.fillRectangle(x, y, 1, 1);
				floorX += stepX;
				floorY += stepY;
			}
		}
	}

	private static int sampleTile(SmartTexture tex, int index, float u, float v) {
		int tx = (int) ((index % 16) * 16 + Math.min(15, Math.max(0, (int) (u * 16))));
		int ty = (int) ((index / 16) * 16 + Math.min(15, Math.max(0, (int) (v * 16))));
		return tex.bitmap.getPixel(tx, ty);
	}

	private void drawBillboard(SmartTexture tex, RectF f, int sx, double ty, int maxH, int maxW, int dir, boolean prebaked) {
		int size = Math.min(maxH, Math.max(4, (int) (H / ty * 0.7)));
		int horizon = H / 2 + bobOffset - pitchOffset;
		int feet = horizon + Math.min(H / 2, (int) (H / (2f * ty)));
		int top = Math.max(0, feet - size);
		int bottom = Math.min(H, feet);
		float aspect = (f.width() * tex.width) / Math.max(1f, f.height() * tex.height);
		// 8 方向：正面/背面保持宽度，侧面压窄，斜侧取中间
		float widthFactor = prebaked ? 1f
				: (dir % 2 == 0) ? (dir % 4 == 2 ? 1f : 0.55f) : 0.75f;
		int sw = Math.max(3, Math.min(maxW, Math.round(size * aspect * widthFactor)));
		boolean flip = !prebaked && (dir == 0 || dir == 1 || dir == 7);
		boolean back = !prebaked && (dir == 5 || dir == 6 || dir == 7);
		int left = Math.max(0, sx - sw / 2);
		int drawW = Math.min(W - left, sw);
		int drawH = Math.max(1, bottom - top);

		pixmap.setColor(0x00000050);
		pixmap.fillRectangle(left, Math.max(0, bottom - 2), drawW, 2);

		float shade = Math.max(0.35f, 1f / (1f + (float) ty * 0.12f));
		if (back) {
			shade *= 0.65f;
		}
		for (int py = 0; py < drawH; py++) {
			int srcY = (int) ((f.top + f.height() * py / drawH) * tex.height);
			for (int px = 0; px < drawW; px++) {
				float u = px / (float) drawW;
				if (flip) {
					u = 1f - u;
				}
				int srcX = (int) ((f.left + f.width() * u) * tex.width);
				int color = tex.bitmap.getPixel(srcX, srcY);
				if ((color & 0xff) == 0) {
					continue;
				}
				pixmap.setColor(shaded(color, shade));
				pixmap.fillRectangle(left + px, top + py, 1, 1);
			}
		}
	}

	private static int shaded(int color, float shade) {
		int r = (int) (((color >>> 24) & 0xff) * shade);
		int g = (int) (((color >>> 16) & 0xff) * shade);
		int b = (int) (((color >>> 8) & 0xff) * shade);
		return (r << 24) | (g << 16) | (b << 8) | (color & 0xff);
	}

	private void updateLook() {
		if (Gdx.app.getType() == Application.ApplicationType.Desktop) {
			boolean pointerMode = Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT)
					|| Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT);
			if (pointerMode) {
				// 按住 Ctrl：释放并显示指针，暂停视角转动
				if (Gdx.input.isCursorCatched()) {
					Gdx.input.setCursorCatched(false);
					Gdx.input.setCursorPosition(Gdx.graphics.getWidth() / 2, Gdx.graphics.getHeight() / 2);
					lastLookX = Integer.MIN_VALUE;
					skipLookFrame = true;
				}
				return;
			}
			// 正常模式：隐藏并锁定指针到屏幕中央，用鼠标增量转向
			if (!Gdx.input.isCursorCatched()) {
				Gdx.input.setCursorCatched(true);
				Gdx.input.setCursorPosition(Gdx.graphics.getWidth() / 2, Gdx.graphics.getHeight() / 2);
				lastLookX = Integer.MIN_VALUE;
				skipLookFrame = true;
				return;
			}
			if (skipLookFrame) {
				skipLookFrame = false;
				return;
			}
			int dx = Gdx.input.getDeltaX();
			int dy = Gdx.input.getDeltaY();
			if (Math.abs(dx) > 120) {
				return;
			}
			if (dx != 0) {
				targetYaw += dx * 0.0015f;
				normalizeTargetYaw();
				dirty = true;
			}
			if (dy != 0) {
				pitch = Math.max(-0.5f, Math.min(0.5f, pitch + dy * 0.0011f));
				dirty = true;
			}
			return;
		}

		// 触屏：只有按住后产生位移才转向，单纯点击不改变视角
		if (!Gdx.input.isTouched()) {
			touchLooking = false;
			lastLookX = Integer.MIN_VALUE;
			lastLookY = Integer.MIN_VALUE;
			return;
		}
		int screenH = Gdx.graphics.getHeight();
		int x = Gdx.input.getX();
		int y = Gdx.input.getY();
		boolean inView = y > 36 && y < screenH - 110;
		if (!inView) {
			touchLooking = false;
			lastLookX = Integer.MIN_VALUE;
			lastLookY = Integer.MIN_VALUE;
			return;
		}
		if (!touchLooking) {
			// 按下第一帧只记录起点，不转向
			touchLooking = true;
			lastLookX = x;
			lastLookY = y;
			return;
		}
		float dx = x - lastLookX;
		if (dx != 0f) {
			targetYaw += dx * 0.0025f;
			normalizeTargetYaw();
			dirty = true;
		}
		int dy = y - lastLookY;
		if (dy != 0) {
			pitch = Math.max(-0.5f, Math.min(0.5f, pitch + dy * 0.0018f));
			dirty = true;
		}
		lastLookX = x;
		lastLookY = y;
	}

	private void move(boolean forward) {
		move(forward ? 1 : -1, 0);
	}

	private void strafe(int direction) {
		move(0, direction);
	}

	private void move(int forward, int strafe) {
		if (Dungeon.hero == null || Dungeon.level == null) {
			return;
		}
		double fx = Math.cos(yaw), fy = Math.sin(yaw);
		double rx = -fy, ry = fx;
		int dx = Math.round((float) (fx * forward + rx * strafe));
		int dy = Math.round((float) (fy * forward + ry * strafe));
		if (dx == 0 && dy == 0) {
			return;
		}
		int target = Dungeon.hero.pos + dx + dy * Dungeon.level.width();
		if (target < 0 || target >= Dungeon.level.length()) {
			return;
		}
		int before = Dungeon.hero.pos;
		if (Dungeon.level.pit[target]) {
			GLog.w("下面是虚空，无法直接过去。");
			bump = 0.45f;
			return;
		}
		if (Dungeon.level.map[target] == Terrain.DOOR) {
			// 普通门：直接打开并走进去，同时重建 3D 网格让门洞出现
			Dungeon.level.map[target] = Terrain.OPEN_DOOR;
			GameScene.updateMap(target);
			if (world3d != null) {
				world3d.rebuild();
			}
			Dungeon.hero.move(target, false);
			Dungeon.hero.spend(1f);
			dirty = true;
			Dungeon.observe();
			GameScene.updateFog();
			return;
		}

		boolean plainFloor = Dungeon.level.passable[target]
				&& Dungeon.hero.pos != target
				&& com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(target) == null
				&& Dungeon.level.heaps.get(target) == null
				&& Dungeon.level.getTransition(target) == null
				&& Dungeon.level.map[target] != Terrain.DOOR
				&& Dungeon.level.map[target] != Terrain.OPEN_DOOR
				&& Dungeon.level.map[target] != Terrain.LOCKED_DOOR
				&& Dungeon.level.map[target] != Terrain.CRYSTAL_DOOR
				&& Dungeon.level.map[target] != Terrain.LOCKED_EXIT;
		if (plainFloor) {
			// 第一人称移动直接落到相邻格，避免 HeroAction 被战斗/交互队列卡住
			Dungeon.hero.move(target, false);
			Dungeon.hero.spend(1f);
			dirty = true;
		} else if (Dungeon.hero.handle(target)) {
			dirty = true;
		} else if (Dungeon.hero.pos == before && dx != 0 && dy != 0) {
			int slideX = Dungeon.hero.pos + dx;
			int slideY = Dungeon.hero.pos + dy * Dungeon.level.width();
			if (Dungeon.hero.handle(slideX) || Dungeon.hero.handle(slideY)) {
				dirty = true;
			}
		}
		if (Dungeon.hero.pos == before) {
			bump = 0.45f;
			// 撞墙不再刷屏提示，避免用户以为操作失败
		}
		Dungeon.observe();
		GameScene.updateFog();
	}

	private void turn(int direction) {
		targetYaw += direction * (float) Math.PI / 4f;
		normalizeTargetYaw();
		dirty = true;
	}

	private void normalizeYaw() {
		while (yaw >= Math.PI * 2) {
			yaw -= (float) Math.PI * 2;
		}
		while (yaw < 0) {
			yaw += (float) Math.PI * 2;
		}
	}

	private void normalizeTargetYaw() {
		while (targetYaw >= Math.PI * 2) {
			targetYaw -= (float) Math.PI * 2;
		}
		while (targetYaw < 0) {
			targetYaw += (float) Math.PI * 2;
		}
	}

	private String compassText() {
		int dir = ((int) Math.round(yaw / (Math.PI / 4)) + 8) & 7;
		String[] names = {"E", "SE", "S", "SW", "W", "NW", "N", "NE"};
		return names[dir];
	}

	@Override
	public void destroy() {
		KeyEvent.removeKeyListener(this);
		if (Gdx.app.getType() == Application.ApplicationType.Desktop && Gdx.input.isCursorCatched()) {
			Gdx.input.setCursorCatched(false);
		}
		super.destroy();
		if (texture != null) {
			texture.delete();
		}
	}
}
