package com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.utils.PointF;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.TrollGod;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.shatteredpixel.shatteredpixeldungeon.effects.TrollGodEffects;
import com.watabou.noosa.Game;
import com.watabou.noosa.TextureFilm;

/** 三个部件朝向战场，底边对齐各自占据的最后一排地格。 */
public class TrollGodSprite extends MobSprite {

	public static final int DAMAGED_FRAME = 24;
	public static final int REMAINS_FRAME = 35;

	private final Animation invoke;
	private final TextureFilm film;
	private int currentBase;
	private float flight;

	public TrollGodSprite() {
		this(Assets.Sprites.TROLL_GOD, true);
	}

	private TrollGodSprite(String sheet, boolean part) {
		texture(sheet);
		film = new TextureFilm(texture, part ? 48 : 16, part ? 80 : 16);
		if (part) perspectiveRaise = 0;
		idle = new Animation(part ? 5 : 9, true).frames(film, 0, 1, 2, 3);
		run = idle.clone();
		invoke = part ? new Animation(13, false).frames(film, 4, 5, 6, 7)
				: new Animation(11, false).frames(film, 0, 1, 2, 3);
		attack = invoke.clone();
		zap = invoke.clone();
		int end = part ? REMAINS_FRAME - 3 : 4;
		die = new Animation(9, false).frames(film, end, end+1, end+2, end+3);
		play(idle);
	}

	public static class Left extends TrollGodSprite {
		public Left() { super(Assets.Sprites.TROLL_HAND, true); }
	}

	public static class Right extends TrollGodSprite {
		public Right() {
			super(Assets.Sprites.TROLL_HAND, true);
			flipHorizontal = true;
		}
	}

	public static class Egg extends TrollGodSprite {
		public Egg() { super(Assets.Sprites.DEMON_EGG, false); }
	}

	public static class Wind extends TrollGodSprite {
		public Wind() { super(Assets.Sprites.DEMON_WIND, false); }
	}

	@Override
	public void link(Char ch) {
		if (ch instanceof TrollGod && Dungeon.level instanceof TrollGodLevel
				&& ((TrollGodLevel)Dungeon.level).suspended()) {
			scale.set(2f);
			origin.set(0);
		}
		super.link(ch);
		if (ch instanceof TrollGod) {
			renderShadow = false;
			updateDamage();
		}
	}

	// 每档四帧待机和四帧施法。回复生命后外观也要回到对应档位。
	public static int firstFrame(TrollGod part) {
		if (part == null || part.HP * 4 <= part.HT) return DAMAGED_FRAME;
		if (part.HP * 2 <= part.HT) return 16;
		if (part.HP * 4 <= part.HT * 3) return 8;
		return 0;
	}

	private void updateDamage() {
		if (!(ch instanceof TrollGod) || !ch.isAlive() || curAnim == die) return;
		TrollGod part = (TrollGod) ch;
		int start = firstFrame(part);
		int stance = start;
		if (part.slot() == TrollGodLevel.BODY && Dungeon.level instanceof TrollGodLevel
				&& ((TrollGodLevel) Dungeon.level).beamCharging()) {
			// 残骸之后，每档破损有四帧蓄力待机，不替换释放动作和死亡帧。
			stance = REMAINS_FRAME + 1 + (start / 8) * 4;
		}
		if (currentBase == stance) return;
		currentBase = stance;
		// 换帧不重启动画，飞拳和施法的回调仍走原来的时钟。
		for (int i = 0; i < 4; i++) {
			idle.frames[i] = run.frames[i] = film.get(stance+i);
			invoke.frames[i] = attack.frames[i] = zap.frames[i] = film.get(start+4+i);
		}
		if (curAnim != null) frame(curAnim.frames[curFrame]);
	}

	@Override
	public PointF worldToCamera(int cell) {
		PointF p = super.worldToCamera(cell);
		// 六格宽的部件中心在两个地格之间，锚点取右侧一格。
		if (ch instanceof TrollGod && scale.x == 2f) p.x -= DungeonTilemap.SIZE/2f;
		return p;
	}

	@Override
	public void turnTo(int from, int to) {
		// 正面站位固定，避免朝向玩家时左右手翻转。
	}

	@Override
	public void draw() {
		if (ch instanceof TrollGod && ch.isAlive() && (flight > 0 || ((TrollGod)ch).away())) return;
		super.draw();
	}

	public void invoke() {
		if (ch == null || !ch.isAlive()) return;
		if (this instanceof Left || this instanceof Right) flight = TrollGodEffects.HAND_DURATION;
		else play(invoke);
	}

	@Override
	public void update() {
		super.update();
		// 场内由关卡统一绘制破碎动画，避免普通怪物的死亡淡出在胜利后残留。
		if (ch instanceof TrollGod && !ch.isAlive() && Dungeon.level instanceof TrollGodLevel) {
			visible = false;
			return;
		}
		updateDamage();
		if (flight > 0 && (flight -= Game.elapsed) <= 0 && ch != null && ch.isAlive()) play(invoke);
	}

	@Override
	public synchronized void onComplete(Animation anim) {
		if (anim == invoke) idle();
		else super.onComplete(anim);
	}
}
