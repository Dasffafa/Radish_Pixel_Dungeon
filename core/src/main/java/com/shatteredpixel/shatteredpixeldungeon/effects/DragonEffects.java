package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PointF;

import java.util.function.BooleanSupplier;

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

	public static TargetedCell warning(int cell, BooleanSupplier valid, Sign sign, int from, int aim) {
		return new TargetedCell(cell, 0xFFFFFF) {
			int last = -1;
			{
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
					return;
				}
				visible = Dungeon.level.heroFOV[cell];
				if (visible) step();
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
