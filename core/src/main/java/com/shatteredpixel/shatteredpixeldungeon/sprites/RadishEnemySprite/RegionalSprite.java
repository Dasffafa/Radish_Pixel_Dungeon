package com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.watabou.noosa.TextureFilm;

public abstract class RegionalSprite extends MobSprite {

	private RegionalSprite(String sheet, int width, int height) {
		texture(sheet);
		TextureFilm film = new TextureFilm(texture, width, height);
		idle = new Animation(5, true).frames(film, 0, 1, 2, 3);
		run = new Animation(10, true).frames(film, 4, 5, 6, 7);
		attack = new Animation(12, false).frames(film, 8, 9, 10, 11);
		die = new Animation(10, false).frames(film, 12, 13, 14, 15);
		zap = attack.clone();
		play(idle);
	}

	// 群内提供的原图各自有不同的帧数与动作区间，跳过尾部的空格。
	private RegionalSprite(String sheet, Object[] still, Object[] move, Object[] hit, Object[] death) {
		this(sheet, new TextureFilm(sheet, 16, 16), still, move, hit, death);
	}

	private RegionalSprite(String sheet, TextureFilm film, Object[] still, Object[] move, Object[] hit, Object[] death) {
		texture(sheet);
		idle = new Animation(7, true).frames(film, still);
		run = new Animation(10, true).frames(film, move);
		attack = new Animation(12, false).frames(film, hit);
		die = new Animation(9, false).frames(film, death);
		zap = attack.clone();
		play(idle);
	}

	public static class Rabbit extends RegionalSprite {
		public Rabbit() {
			super(Assets.Sprites.SEWER_RABBIT, 16, 16);
		}
	}

	public static class Corpse extends RegionalSprite {
		public Corpse() {
			super(Assets.Sprites.ROTTING_CORPSE, 16, 16);
		}
	}

	public static class Adventurer extends RegionalSprite {
		public Adventurer() {
			super(Assets.Sprites.DESPERATE_ADVENTURER, 16, 16);
		}
	}

	public static class Crab extends RegionalSprite {
		public Crab() {
			super(Assets.Sprites.OVERSIZED_CRAB, new TextureFilm(Assets.Sprites.OVERSIZED_CRAB, 20, 20),
					new Object[]{0, 1, 0, 2}, new Object[]{3, 4, 5, 6},
					new Object[]{7, 8, 9}, new Object[]{10, 11, 12, 13});
		}
	}

	public static class Spirit extends RegionalSprite {
		public Spirit() {
			super(Assets.Sprites.WOOD_SPIRIT, 16, 16);
		}
	}

	public static class Wyvern extends RegionalSprite {
		public Wyvern() {
			super(Assets.Sprites.WYVERN, new Object[]{0, 1, 2, 3},
					new Object[]{0, 1, 2, 3},
					new Object[]{4, 5, 6, 7, 8},
					new Object[]{9, 10, 11});
		}
	}

	public static class Machine extends RegionalSprite {
		public Machine() {
			super(Assets.Sprites.MD100, new Object[]{0, 1, 2, 3},
					new Object[]{4, 5, 6, 7},
					new Object[]{6, 7, 8, 9},
					new Object[]{9, 10, 11, 12});
		}
	}

	public static class Phoenix extends RegionalSprite {
		public Phoenix() {
			super(Assets.Sprites.PHOENIX, new Object[]{0, 1, 2, 3},
					new Object[]{4, 5, 6, 7},
					new Object[]{8, 9, 10, 11},
					new Object[]{12, 13, 14});
		}
	}

	public static class Flower extends RegionalSprite {
		public Flower() {
			super(Assets.Sprites.FIRE_CRYSTAL_FLOWER, 16, 16);
		}
	}

	public static class Fiend extends RegionalSprite {
		public Fiend() {
			super(Assets.Sprites.HELL_FIEND, frames(), new Object[]{0, 1},
					new Object[]{2, 3, 4, 5, 6, 7},
					new Object[]{8, 9, 10, 11, 12},
					new Object[]{13, 14, 15, 16});
		}

		private static TextureFilm frames() {
			TextureFilm film = new TextureFilm(Assets.Sprites.HELL_FIEND);
			// 原图首帧占 16 列，此后每帧占 15 列，底部两行留白。首帧只裁掉右侧空列以对齐待机。
			for (int i = 0; i < 17; i++) {
				int left = i == 0 ? 0 : 1 + 15 * i;
				film.add(i, left, 0, left + 15, 14);
			}
			return film;
		}
	}
}
