package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Halo;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PointF;
import com.watabou.utils.SparseArray;

import java.util.ArrayList;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

// 每行八帧。预警一直跟随蓄力，出招特效只负责表现，不占用角色行动或战斗随机数。
public final class DragonEffects {

	public enum Sign {
		WAKE, STONE, TUNNEL, FLAME, METEOR, HEAT, CRACK, SMOKE
	}

	private enum Burst {
		RING, WING, CLAW, FIRE, DUST, JET, SHARDS
	}

	private static final TextureFilm signs = new TextureFilm(Assets.Effects.DRAGON_SIGNS, 16, 16);
	private static final TextureFilm impacts = new TextureFilm(Assets.Effects.DRAGON_IMPACTS, 32, 32);

	private static float angle(int from, int to) {
		return (float)Math.toDegrees(PointF.angle(DungeonTilemap.tileCenterToWorld(from),
				DungeonTilemap.tileCenterToWorld(to)));
	}

	// 同格只画最先结算的一组图案和数字，同回合优先保留巨龙的招式。这里只存读数，不持有角色或场景。
	private static final WeakHashMap<Group, SparseArray<ArrayList<Reading>>> clocks = new WeakHashMap<>();

	private static final class Reading {
		int turns;
		boolean core;
	}

	public static TargetedCell coreWarning(int cell, BooleanSupplier valid, int from, int center, int turns) {
		return warning(cell, valid, Sign.FLAME, from, center, () -> turns, true, false);
	}

	public static TargetedCell warning(int cell, BooleanSupplier valid, Sign sign, int from, int aim, IntSupplier turns) {
		if (sign == Sign.CRACK) {
			// 岩壁后的落石单独画在迷雾上，不把角色、龙核和其他招式一并暴露。
			TargetedCell hidden = warning(cell, valid, sign, from, aim, turns, false, true);
			hidden.visible = false;
			GameScene.effectOverFog(hidden);
		}
		return warning(cell, valid, sign, from, aim, turns, false, false);
	}

	private static TargetedCell warning(int cell, BooleanSupplier valid, Sign sign, int from, int aim,
			IntSupplier turns, boolean core, boolean overFog) {
		return new TargetedCell(cell, 0xFFFFFF) {
			final Reading reading = new Reading();
			SparseArray<ArrayList<Reading>> board;
			ArrayList<Reading> sameCell;
			Image digit;
			int last = -1;
			{
				reading.core = core;
				texture(Assets.Effects.DRAGON_SIGNS);
				if (sign == Sign.TUNNEL) angle = DragonEffects.angle(from, aim);
				boolean fringe = sign == Sign.HEAT || sign == Sign.SMOKE || sign == Sign.WAKE;
				alpha(fringe ? 0.63f : 0.92f);
				step();
			}

			private void step() {
				int f = (int)(Game.timeTotal * 12) & 7;
				if (last != f) {
					last = f;
					frame(signs.get(sign.ordinal() * 8 + f));
				}
			}

			@Override
			public void update() {
				if (!valid.getAsBoolean()) {
					killAndErase();
					destroy();
					return;
				}
				reading.turns = onLayer() ? turns.getAsInt() : -1;
				visible = reading.turns >= 0;
				if (!visible) return;
				step();
				// 预警可能在行动线程创建，同格登记、比较和移除都在渲染线程完成。
				if (sameCell == null) {
					board = clocks.computeIfAbsent(parent, group -> new SparseArray<>());
					sameCell = board.get(cell);
					if (sameCell == null) {
						sameCell = new ArrayList<>(1);
						board.put(cell, sameCell);
					}
					sameCell.add(reading);
				}
				if (digit == null && PixelScene.pixelFont != null) addDigit();
			}

			private boolean onLayer() {
				boolean above = sign == Sign.CRACK && (!Dungeon.level.heroFOV[cell] || Dungeon.level.solid[cell]);
				return overFog == above && (above || Dungeon.level.heroFOV[cell]);
			}

			private boolean first() {
				if (sameCell == null || reading.turns < 0) return false;
				Reading next = null;
				for (int i = 0; i < sameCell.size(); i++) {
					Reading other = sameCell.get(i);
					if (other.turns < 0) continue;
					if (next == null || other.turns < next.turns
							|| (other.turns == next.turns && next.core && !other.core)) next = other;
				}
				return next == reading;
			}

			@Override
			public void draw() {
				if (first() && valid.getAsBoolean() && onLayer()) super.draw();
			}

			// 墙沿会盖住上一格的下半部。特效层在墙沿之上、迷雾之下，更新时同格预警已经全部登记。
			private void addDigit() {
				digit = new Image(PixelScene.pixelFont.texture) {
					int shown = -1;

					@Override
					public void update() {
						int remaining = reading.turns;
						visible = remaining > 0 && remaining <= 9 && first();
						if (visible && shown != remaining) {
							shown = remaining;
							frame(PixelScene.pixelFont.get((char)('0' + shown)));
							hardlight(shown == 1 ? 0xFFF7DF : 0x94E9FF);
						}
					}

					@Override
					public boolean isVisible() {
						return super.isVisible() && valid.getAsBoolean() && onLayer()
								&& turns.getAsInt() == shown;
					}
				};
				// 左下角字面在脚下，独立于冲刺的旋转和飞石路径的透明度。
				digit.camera = camera();
				digit.x = x;
				digit.y = y + DungeonTilemap.SIZE - 7;
				digit.visible = false;
				if (overFog) GameScene.effectOverFog(digit);
				else GameScene.effect(digit);
			}

			@Override
			public void destroy() {
				if (sameCell != null) {
					sameCell.remove(reading);
					if (sameCell.isEmpty()) board.remove(cell);
					sameCell = null;
				}
				if (digit != null) {
					digit.killAndErase();
					digit.destroy();
					digit = null;
				}
				super.destroy();
			}
		};
	}

	private static boolean seen(CharSprite sprite, int cell) {
		return sprite != null && sprite.parent != null && Dungeon.level != null
				&& Dungeon.level.insideMap(cell) && Dungeon.level.heroFOV[cell];
	}

	private static class Flash extends Image {
		final Level level = Dungeon.level;
		final int cell;
		final Burst row;
		final float duration;
		final PointF start;
		final PointF end;
		float time;
		int clipFrom = -1;
		int last = -1;

		Flash(Burst row, int from, int to, float delay, float duration, float size) {
			super(Assets.Effects.DRAGON_IMPACTS);
			this.row = row;
			cell = to;
			time = -delay;
			this.duration = duration;
			start = DungeonTilemap.raisedTileCenterToWorld(from);
			end = DungeonTilemap.raisedTileCenterToWorld(to);
			scale.set(size);
			origin.set(16, 16);
			if (from != to) angle = DragonEffects.angle(from, to);
			step();
		}

		@Override
		public void update() {
			time += Game.elapsed;
			if (time >= duration || Dungeon.level != level) killAndErase();
			else step();
		}

		private void step() {
			visible = time >= 0 && level.heroFOV[cell];
			if (!visible) return;
			float t = time / duration;
			if (clipFrom != -1) {
				int w = level.width();
				int col = Math.round((clipFrom % w) * (1 - t) + (cell % w) * t);
				int line = Math.round((clipFrom / w) * (1 - t) + (cell / w) * t);
				if (!level.heroFOV[col + line * w]) {
					visible = false;
					return;
				}
			}
			int f = Math.min(7, (int)(t * 8));
			if (f != last) {
				last = f;
				frame(impacts.get(row.ordinal() * 8 + f));
			}
			float pos = row == Burst.WING ? t * (2 - t) : t;
			x = start.x + (end.x - start.x) * pos - 16;
			y = start.y + (end.y - start.y) * pos - 16;
			alpha(Math.min(1, (1 - t) * 3f));
		}
	}

	public static void awaken(CharSprite sprite, int cell) {
		if (!seen(sprite, cell)) return;
		sprite.parent.add(new Flash(Burst.RING, cell, cell, 0, 0.42f, 3));
		sprite.parent.add(new Flash(Burst.RING, cell, cell, 0.12f, 0.39f, 2));
		Sample.INSTANCE.play(Assets.Sounds.CHALLENGE, 0.8f, 0.73f);
		PixelScene.shake(3, 0.32f);
	}

	public static void rush(CharSprite sprite, int from, int to, boolean underground) {
		if (!seen(sprite, to)) return;
		if (seen(sprite, from)) {
			sprite.parent.add(new Flash(underground ? Burst.DUST : Burst.WING, from, to, 0, 0.2f, 1.25f));
		}
		sprite.parent.add(new Flash(Burst.DUST, to, to, 0.09f, 0.32f, 1.25f));
		Sample.INSTANCE.play(underground ? Assets.Sounds.ROCKS : Assets.Sounds.MISS, 0.72f, 0.7f);
	}

	public static void swipe(CharSprite sprite, int from, int cell) {
		if (!seen(sprite, cell)) return;
		Flash strike = new Flash(Burst.CLAW, cell, cell, 0.11f, 0.31f, 0.9f);
		strike.angle = angle(from, cell);
		sprite.parent.add(strike);
	}

	// 探地符石只标记 mapped。已探索处留一点光，不开视野，不揭露周围的生物和地形。
	public static void coreLight(CharSprite sprite) {
		Level level = Dungeon.level;
		Halo glow = new Halo(9, 0xFF9B34, 0.6f) {
			int previous = -1;

			@Override
			public void update() {
				if (Dungeon.level != level || !sprite.alive || sprite.parent == null || sprite.ch == null
						|| sprite.ch.sprite != sprite || !level.mobs.contains(sprite.ch)) {
					killAndErase();
					return;
				}
				int cell = sprite.ch.pos;
				visible = level.insideMap(cell) && (level.heroFOV[cell] || level.visited[cell] || level.mapped[cell]);
				if (!visible) return;
				if (cell != previous) {
					previous = cell;
					PointF center = DungeonTilemap.tileCenterToWorld(cell);
					point(center.x, center.y - 2);
				}
				float pulse = (float)Math.sin(Game.timeTotal * 3f);
				alpha(level.heroFOV[cell] ? 0.18f + 0.06f * pulse : 0.68f + 0.14f * pulse);
			}
		};
		glow.visible = false;
		GameScene.effectOverFog(glow);
	}

	public static void coreShot(CharSprite sprite, int from, int to) {
		if (!seen(sprite, to) || from == to) return;
		Sample.INSTANCE.play(Assets.Sounds.BURNING, 0.32f, 1.25f);
		// 只在点燃中心时给出方向，不等动画结束，也不对沿途格子判定命中。
		for (int i = 0; i < 3; i++) {
			Flash flame = new Flash(Burst.JET, from, to, i * 0.045f, 0.26f, 0.78f - 0.14f * i);
			flame.clipFrom = from;
			flame.visible = false;
			sprite.parent.add(flame);
		}
	}

	public static void breath(CharSprite sprite, int from, int to, boolean wet) {
		if (!seen(sprite, to)) return;
		if (seen(sprite, from)) {
			for (int i = 0; i < 4; i++) {
				sprite.parent.add(new Flash(Burst.JET, from, to, 0.04f * i, 0.23f, 1f - i * 0.1f));
			}
		}
		sprite.parent.add(new Flash(wet ? Burst.SHARDS : Burst.FIRE, to, to, 0.19f, 0.39f, 1.4f));
		Sample.INSTANCE.play(wet ? Assets.Sounds.GAS : Assets.Sounds.BURNING, 0.7f, 0.78f);
	}

	public static void impact(CharSprite sprite, int cell, boolean fire, float delay) {
		if (!seen(sprite, cell)) return;
		sprite.parent.add(new Flash(fire ? Burst.FIRE : Burst.DUST, cell, cell, delay, 0.32f, fire ? 1.5f : 1));
	}

	public static void breakScales(CharSprite sprite, int cell, int element) {
		if (!seen(sprite, cell)) return;
		Flash scales = new Flash(Burst.SHARDS, cell, cell, 0, 0.55f, 1.65f);
		scales.hardlight(new int[]{0xFF803B, 0x8FFA6A, 0xFFF45A, 0x6ADFFF}[element]);
		sprite.parent.add(scales);
		Sample.INSTANCE.play(Assets.Sounds.SHATTER, 0.55f, 0.8f + 0.1f * element);
	}
}
