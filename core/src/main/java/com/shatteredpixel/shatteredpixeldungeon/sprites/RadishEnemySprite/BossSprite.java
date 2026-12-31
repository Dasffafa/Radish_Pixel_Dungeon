package com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite;

import com.shatteredpixel.shatteredpixeldungeon.effects.DragonEffects;
import com.shatteredpixel.shatteredpixeldungeon.effects.ImpactBurst;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.Game;
import com.watabou.noosa.tweeners.Tweener;
import com.watabou.noosa.ColorBlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.watabou.utils.PointF;
import com.watabou.utils.Callback;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.watabou.noosa.TextureFilm;

public abstract class BossSprite extends MobSprite {

	// 0–3 待机，4–7 移动，8–11 攻击，12–15 死亡。鳄鱼水面姿态从 20 开始，龙和机甲的 16–19 为沉睡和驾驶舱打开。
	// 龙核只用前八帧。炸弹每种炉色用三行，按列表示四档倒计时，共用第四行的熄灭帧。
	protected final TextureFilm film;

	private BossSprite(String sheet, int width, int height, int death) {
		texture(sheet);
		film = new TextureFilm(texture, width, height);
		idle = new Animation(5, true).frames(film, 0, 1, 2, 3);
		run = death > 4 ? new Animation(10, true).frames(film, 4, 5, 6, 7) : idle.clone();
		attack = death > 4 ? new Animation(12, false).frames(film, 8, 9, 10, 11) : new Animation(10, false).frames(film, 0, 1, 2, 3);
		zap = attack.clone();
		die = new Animation(10, false).frames(film, death, death + 1, death + 2, death + 3);
		play(idle);
	}

	protected Animation rest(Char unit) {
		return idle;
	}

	@Override
	public void idle() {
		play(rest(ch));
	}

	@Override
	public void linkVisuals(Char unit) {
		super.linkVisuals(unit);
		play(rest(unit));
	}

	public static class Crocodile extends BossSprite {
		private final Animation crawl = run;
		// 水面待机帧上方八行完全透明，按实际有像素的八行计时。
		private static final int WATER_ROWS = 8;
		private int coveredRows;

		// 只移动可见的顶点并裁掉水线以下的纹理，不改变精灵中心、血条位置或触控区域。
		@Override
		protected void updateVertices() {
			super.updateVertices();
			if (coveredRows > 0) {
				vertices[1] = vertices[5] = coveredRows;
				vertices[11] = vertices[15] = frame.bottom - (float) coveredRows / texture.height;
			}
		}

		@Override
		public boolean canReflect() {
			return coveredRows == 0 && super.canReflect();
		}

		private void cover(int rows) {
			coveredRows = rows;
			updateFrame();
			updateVertices();
		}

		public static void diveSplash(int cell) {
			if (GameScene.ripple(cell) == null) return;
			ImpactBurst.water(cell, true);
			CellEmitter.get(cell).start(Speck.factory(Speck.BUBBLE), 0.08f, 3);
		}

		public void dive(int cell) {
			visible = true;
			play(afloat);
			isMoving = true;
			waterline(false, () -> {
				visible = false;
				cover(0);
				if (ch != null && ch.isAlive() && Dungeon.level.heroFOV[cell]) {
					diveSplash(cell);
				}
				// 反远程潜水时可能立即轮到本体，等水花出现后才能从别处现身。
				synchronized (this) {
					isMoving = false;
					notifyAll();
				}
			});
		}

		public void rise(Callback after) {
			cover(WATER_ROWS);
			waterline(true, after);
		}

		private void waterline(boolean rising, Callback after) {
			// 0.2 秒短于四帧攻击。计时器不挂在精灵上，途中精灵离场也可结束行动。
			GameScene.effectOverFog(new Tweener(this, 0.2f) {
				@Override
				protected void updateValues(float progress) {
					int rows = Math.round(WATER_ROWS * progress);
					cover(rising ? WATER_ROWS - rows : rows);
				}

				@Override
				protected void onComplete() {
					killAndErase();
					after.call();
				}
			});
		}

		private final Animation afloat = new Animation(5, true).frames(film, 20, 21, 20, 22, 20, 21, 23, 22);
		private final Animation swim = new Animation(12, true).frames(film, 20, 21, 22, 23);

		public Crocodile() {
			super(Assets.Sprites.SEWER_CROCODILE, 20, 16, 12);
		}

		@Override
		protected Animation rest(Char unit) {
			return unit instanceof SewerCrocodile && ((SewerCrocodile)unit).inWater() ? afloat : idle;
		}

		@Override
		public void move(int from, int to) {
			run = Dungeon.level.water[to] ? swim : crawl;
			super.move(from, to);
		}

		@Override
		public void update() {
			// 水位可以在原地改变。只切换循环动作，不打断撕咬、翻滚和死亡回调。
			if (ch != null && !isMoving && (curAnim == idle || curAnim == afloat || curAnim == run)) {
				Animation pose = rest(ch);
				if (pose != curAnim) play(pose);
			}
			super.update();
		}

	}

	public static class Core extends BossSprite {
		public Core() {
			super(Assets.Sprites.DRAGON_CORE, 16, 16, 4);
		}
	}

	public static void rainEffects(CharSprite sprite, int[] points, boolean fire) {
		if (sprite == null || sprite.parent == null) return;
		boolean visible = false;
		for (int cell : points) {
			if (!Dungeon.level.heroFOV[cell]) continue;
			visible = true;
			DragonEffects.impact(sprite, cell, fire, fire ? 0.26f : 0.08f);
			if (fire) {
				PointF end = DungeonTilemap.raisedTileCenterToWorld(cell);
				PointF start = new PointF(end.x - 16, end.y - 64);
				((MagicMissile) sprite.parent.recycle(MagicMissile.class)).reset(MagicMissile.FIRE,
						start, end, () -> CellEmitter.center(cell).burst(FlameParticle.FACTORY, 12));
			} else {
				CellEmitter.get(cell).start(Speck.factory(Speck.ROCK), 0.07f, 10);
			}
		}
		if (visible) {
			Sample.INSTANCE.play(fire ? Assets.Sounds.BLAST : Assets.Sounds.ROCKS, 0.64f, 0.86f);
			PixelScene.shake(3, 0.45f);
		}
	}

	public static class Dragon extends BossSprite {
		private final Animation sleeping;

		public Dragon() {
			super(Assets.Sprites.CAVE_DRAGON, 32, 32, 12);
			sleeping = new Animation(3, true).frames(film, 16, 17, 18, 19);
		}

		@Override
		public void attack(int cell) {
			if (ch != null && visible) DragonEffects.swipe(this, ch.pos, cell);
			super.attack(cell);
		}

		@Override
		protected Animation rest(Char unit) {
			return unit instanceof CaveDragon && ((CaveDragon) unit).isDormant() ? sleeping : idle;
		}
	}

	// 弹道只负责表现，延后绘制的子弹不再结算伤害，也不持有行动回调。
	public static ColorBlock tracer(CharSprite shooter, int cell, int index) {
		PointF start = shooter.center();
		PointF end = DungeonTilemap.raisedTileCenterToWorld(cell);
		float dx = end.x - start.x;
		float dy = end.y - start.y;
		float delay = 0.075f * index;
		Sample.INSTANCE.playDelayed(Assets.Sounds.ATK_CROSSBOW, delay, 0.65f, 1.4f);
		ColorBlock bullet = new ColorBlock(7, 1.5f, 0xFFFFD066) {
			private float age = -delay;
			@Override
			public void update() {
				super.update();
				age += Game.elapsed;
				if (age >= 0.09f) {
					killAndErase();
				} else if (age >= 0) {
					visible = true;
					x = start.x + dx * age / 0.09f;
					y = start.y + dy * age / 0.09f;
				}
			}
		};
		bullet.visible = false;
		bullet.angle = (float) Math.toDegrees(Math.atan2(dy, dx));
		shooter.parent.add(bullet);
		return bullet;
	}

	public static class Mech extends BossSprite {
		private final Animation opened;

		public Mech() {
			super(Assets.Sprites.DWARF_MECH, 20, 20, 12);
			scale.set(1.2f);
			opened = new Animation(5, true).frames(film, 16, 17, 18, 19);
		}

		@Override
		protected Animation rest(Char unit) {
			return unit instanceof DwarfMech && ((DwarfMech) unit).exposed() ? opened : idle;
		}
	}

	public static class Bomb extends BossSprite {
		private final Animation[][] stages = new Animation[PrimedBomb.Payload.values().length][4];

		public static void launch(PrimedBomb bomb, int from, Callback landed) {
			// 只借用外观和英勇之跃的抛物线。落地前不 link，不占格，也不显示血条。
			CharSprite shot = bomb.sprite();
			shot.ch = bomb;
			if (shot instanceof Bomb) ((Bomb) shot).renderShadow = true;
			shot.place(from);
			// 只让飞行中的投影越过战争迷雾，着地后仍由场上精灵负责显示。
			GameScene.effectOverFog(shot);
			if (shot.parent == null) {
				landed.call();
				return;
			}
			shot.jump(from, bomb.pos, () -> {
				shot.killAndErase();
				shot.destroy();
				landed.call();
			});
		}

		public Bomb() {
			super(Assets.Sprites.PRIMED_BOMB, 16, 16, 12);
			// 前十二帧是火焰，后接四帧通用死亡动画。其余三色各占十二帧。
			for (PrimedBomb.Payload payload : PrimedBomb.Payload.values()) {
				int offset = payload == PrimedBomb.Payload.FIRE ? 0 : 4 + 12 * payload.ordinal();
				for (int i = 0; i < 4; i++) {
					int f = offset + i;
					stages[payload.ordinal()][i] = new Animation(4 + i, true).frames(film, f, f+4, f+8, f+4);
				}
			}
			play(stages[0][0]);
		}

		@Override
		protected Animation rest(Char unit) {
			if (!(unit instanceof PrimedBomb)) return stages[0][0];
			PrimedBomb bomb = (PrimedBomb) unit;
			int kind = bomb.payload() == null ? 0 : bomb.payload().ordinal();
			return stages[kind][Math.max(0, Math.min(3, 4 - bomb.remaining()))];
		}
	}
}
