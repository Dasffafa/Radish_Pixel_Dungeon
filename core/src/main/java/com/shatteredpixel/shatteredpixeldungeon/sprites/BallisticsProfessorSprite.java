package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

/**
 * 弹道学教授皮肤精灵（女猎手的可选皮肤）。
 *
 * 贴图为 ballistics_professor.png（252x16），按 12x16 帧格划分，共 21 帧：
 * 0-1 待机，2-7 行走，8-10 攻击，11-15 死亡，16-19 操作/阅读，20 惊叹。
 */
public class BallisticsProfessorSprite extends HeroSprite {

	private static final int FRAME_W = 12;
	private static final int FRAME_H = 16;

	@Override
	public void updateArmor() {
		texture( Assets.Sprites.BALLISTICS_PROFESSOR );

		TextureFilm film = new TextureFilm( texture, FRAME_W, FRAME_H );

		idle = new Animation( 1, true );
		idle.frames( film, 0, 0, 0, 1, 0, 0, 1, 1 );

		run = new Animation( 20, true );
		run.frames( film, 2, 3, 4, 5, 6, 7 );

		die = new Animation( 20, false );
		die.frames( film, 11, 12, 13, 14, 15 );

		attack = new Animation( 15, false );
		attack.frames( film, 8, 9, 10, 0 );

		zap = attack.clone();

		operate = new Animation( 8, false );
		operate.frames( film, 16, 17, 16, 17 );

		fly = new Animation( 1, true );
		fly.frames( film, 18 );

		read = new Animation( 20, false );
		read.frames( film, 19, 20, 20, 20, 20, 20, 20, 20, 20, 19 );

		if (ch != null && ch.isAlive()) {
			idle();
		} else {
			die();
		}
	}
}
