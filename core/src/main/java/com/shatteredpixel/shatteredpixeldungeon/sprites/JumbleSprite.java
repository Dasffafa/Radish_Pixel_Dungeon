package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.JumbleChangeBuff;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.Callback;

// 每种外观独占两行，不能套用普通英雄按护甲换行的规则。
public class JumbleSprite extends HeroSprite {

	private static final int FRAME_W = 12;
	private static final int FRAME_H = 16;

	private static final int COLS = 28;   //每行帧数

	private int group;

	private Animation enterInvisible;
	private Animation exitInvisible;

	public int group() {
		return group;
	}

	/** 清除变身演出的回调，供读档/超时收尾跳过未完成动画。 */
	public synchronized void cancelAnimationCallback() {
		animCallback = null;
	}

	@Override
	public void updateArmor() {
		if (ch != null && ch == Dungeon.hero) {
			JumbleChangeBuff.resetCountdownIfMissing();
			JumbleChangeBuff buff = ch.buff(JumbleChangeBuff.class);
			if (buff != null) group = buff.currentGroup();
		}
		setGroup(group);
	}

	public void setGroup( int g ) {
		group = ((g % 6) + 6) % 6;
		texture( Assets.Sprites.JUMBLE );

		TextureFilm film = new TextureFilm( texture, FRAME_W, FRAME_H );

		int base = group * 2 * COLS;        //该组第一行行首索引
		int base2 = (group * 2 + 1) * COLS; //该组第二行行首索引

		// 站立：列 0-1
		idle = new Animation( 2, true ).named( "jumble.idle g" + group );
		idle.frames( film, base + 0, base + 0, base + 0, base + 1, base + 0, base + 0, base + 1, base + 1 );

		// 行走：列 2-7
		run = new Animation( 20, true ).named( "jumble.run g" + group );
		run.frames( film, base + 2, base + 3, base + 4, base + 5, base + 6, base + 7 );

		// 死亡：列 8-11
		die = new Animation( 20, false ).named( "jumble.die g" + group );
		die.frames( film, base + 8, base + 9, base + 10, base + 11 );

		// 每行最后五个有效格固定为操作、飞行、阅读，前面攻击动作的长度随外观变化。
		int use = base + (group == 4 ? 22 : group == 5 ? 23 : 16);
		int attackStart = base + 12;
		Object[] attackFrames = new Object[use - attackStart];
		for (int i = 0; i < attackFrames.length; i++) attackFrames[i] = attackStart + i;

		attack = new Animation( 15, false ).named( "jumble.attack g" + group );
		attack.frames( film, attackFrames );
		zap = attack.clone();

		operate = new Animation( 8, false ).named( "jumble.operate g" + group );
		operate.frames( film, use, use+1, use, use+1 );

		fly = new Animation( 1, true ).named( "jumble.fly g" + group );
		fly.frames( film, use+2 );

		int r = use + 3;
		read = new Animation( 20, false ).named( "jumble.read g" + group );
		read.frames( film, r, r+1, r+1, r+1, r+1, r+1, r+1, r+1, r+1, r );

		enterInvisible = new Animation( 12, false ).named( "jumble.enterInvisible g" + group );
		enterInvisible.frames( film, base2 + 0, base2 + 1, base2 + 2, base2 + 3, base2 + 4, base2 + 5, base2 + 6, base2 + 7, base2 + 8, base2 + 9 );

		exitInvisible = new Animation( 12, false ).named( "jumble.exitInvisible g" + group );
		exitInvisible.frames( film, base2 + 10, base2 + 11, base2 + 12, base2 + 13, base2 + 14, base2 + 15, base2 + 16, base2 + 17, base2 + 18, base2 + 19, base2 + 20 );

		if (ch == null || ch.isAlive())
			idle();
		else
			die();
	}

	/** 播放消失动画。 */
	public void enterInvisible() {
		play( enterInvisible );
	}

	/** 播放出现动画。 */
	public void exitInvisible() {
		play( exitInvisible );
	}

	/** 播放当前组的变身（消失）动画，结束后回调。 */
	public void playChange( Callback onComplete ) {
		animCallback = onComplete;
		play( enterInvisible );
	}

	/**
	 * 切换到指定组并播放其出现动画（表示变身完成后的新形态），结束后回调并回到待机。
	 */
	public void playAppear( int newGroup, Callback onComplete ) {
		setGroup(newGroup);
		animCallback = onComplete;
		play( exitInvisible );
	}
}
