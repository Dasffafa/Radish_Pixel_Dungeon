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

	private final Animation invoke;
	private float flight;

	public TrollGodSprite() {
		this(Assets.Sprites.TROLL_GOD, true);
	}

	private TrollGodSprite(String sheet, boolean part) {
		texture(sheet);
		TextureFilm film = new TextureFilm(texture, part ? 48 : 16, part ? 80 : 16);
		if (part) perspectiveRaise = 0;
		idle = new Animation(part ? 5 : 9, true).frames(film, 0, 1, 2, 3);
		run = idle.clone();
		invoke = part ? new Animation(13, false).frames(film, 4, 5, 6, 7)
				: new Animation(11, false).frames(film, 0, 1, 2, 3);
		attack = invoke.clone();
		zap = invoke.clone();
		int end = part ? 8 : 4;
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
		if (ch instanceof TrollGod) renderShadow = false;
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
		if (flight > 0 && (flight -= Game.elapsed) <= 0 && ch != null && ch.isAlive()) play(invoke);
	}

	@Override
	public synchronized void onComplete(Animation anim) {
		if (anim == invoke) idle();
		else super.onComplete(anim);
	}
}
