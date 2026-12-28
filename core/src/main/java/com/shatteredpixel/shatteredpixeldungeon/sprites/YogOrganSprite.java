package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.watabou.noosa.TextureFilm;

public abstract class YogOrganSprite extends MobSprite {

	private final int bloodColor;

	protected YogOrganSprite(int row, int bloodColor) {
		this.bloodColor = bloodColor;
		texture(Assets.Sprites.YOG_ORGANS);
		TextureFilm film = new TextureFilm(texture, 20, 18);
		// 每行 8 帧，前两帧呼吸，2、3 移动，4、5 蓄力与出击，6、7 倒地。
		int n = 8 * row;
		idle = new Animation(6, true);
		idle.frames(film, n, n, n, n + 1, n, n + 1);
		run = new Animation(10, true);
		run.frames(film, n, n + 2, n + 1, n + 3);
		attack = new Animation(14, false);
		attack.frames(film, n + 4, n + 5, n + 5, n + 1);
		die = new Animation(11, false);
		die.frames(film, n, n + 6, n + 7);
		play(idle);
	}

	@Override
	public int blood() {
		return bloodColor;
	}

	@Override
	public void die() {
		Splash.at(center(), blood(), 8);
		super.die();
	}

	public static class Heart extends YogOrganSprite {
		public Heart() { super(0, 0xB12942); }
	}

	public static class Brain extends YogOrganSprite {
		public Brain() { super(1, 0xB05893); }
	}

	public static class Teeth extends YogOrganSprite {
		public Teeth() { super(2, 0x841C31); }
	}

	public static class Shadow extends YogOrganSprite {
		public Shadow() { super(3, 0x493268); }
	}
}
