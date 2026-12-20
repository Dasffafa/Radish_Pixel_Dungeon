package rpdtest.scenarios;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.JumbleChangeBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.sprites.JumbleSprite;
import com.watabou.noosa.MovieClip.Animation;
import com.watabou.utils.RectF;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class JumbleAnimations implements Scenario {
	public String describe() { return "杂散六种外观的动作帧、读卷轴、变身过渡与读档"; }

	private boolean hasPixels(Pixmap image, int x, int y) {
		for (int u = x; u < x + 12; u++) {
			for (int v = y; v < y + 16; v++) {
				if ((image.getPixel(u, v) & 255) != 0) return true;
			}
		}
		return false;
	}

	private void frames(H h, Pixmap image, JumbleSprite sprite, String action, int row, int... columns) {
		Animation anim = Reflect.get(sprite, action);
		boolean sequence = anim.frames.length == columns.length;
		boolean visible = true;
		for (int i = 0; i < anim.frames.length; i++) {
			RectF f = anim.frames[i];
			int x = Math.round(f.left * image.getWidth()), y = Math.round(f.top * image.getHeight());
			sequence &= i < columns.length && x == columns[i] * 12 && y == row * 16;
			visible &= hasPixels(image, x, y);
		}
		h.check(sequence, "第" + (row / 2 + 1) + "组 " + action + " 帧序");
		h.check(visible, "第" + (row / 2 + 1) + "组 " + action + " 无空帧");
	}

	private void checkGroup(H h, int group) {
		JumbleSprite sprite = (JumbleSprite) Dungeon.hero.sprite;
		JumbleChangeBuff buff = Dungeon.hero.buff(JumbleChangeBuff.class);
		int saved = buff.currentGroup();
		sprite.setGroup(group + 6);
		h.check(sprite.group() == group && buff.currentGroup() == saved, "指定外观不改动存档状态");
		Reflect.set(buff, "currentGroup", group);
		sprite.updateArmor();
		h.check(sprite.group() == group, "外观组与变身结果一致");
		boolean flying = Dungeon.hero.flying;
		try {
			Dungeon.hero.flying = true;
			sprite.idle();
			h.check(Reflect.get(sprite, "curAnim") == Reflect.get(sprite, "fly"), "飞行时使用悬空帧");
		} finally {
			Dungeon.hero.flying = flying;
			sprite.idle();
		}
		int row = 2 * group;
		int use = new int[]{16, 16, 16, 16, 22, 23}[group];
		int[] attack = new int[use - 12];
		for (int i = 0; i < attack.length; i++) attack[i] = 12 + i;
		Pixmap image = new Pixmap(Gdx.files.internal(Assets.Sprites.JUMBLE));
		try {
			frames(h, image, sprite, "idle", row, 0, 0, 0, 1, 0, 0, 1, 1);
			frames(h, image, sprite, "run", row, 2, 3, 4, 5, 6, 7);
			frames(h, image, sprite, "die", row, 8, 9, 10, 11);
			frames(h, image, sprite, "attack", row, attack);
			frames(h, image, sprite, "zap", row, attack);
			frames(h, image, sprite, "operate", row, use, use+1, use, use+1);
			frames(h, image, sprite, "fly", row, use+2);
			int r = use + 3;
			frames(h, image, sprite, "read", row, r, r+1, r+1, r+1, r+1, r+1, r+1, r+1, r+1, r);
			frames(h, image, sprite, "enterInvisible", row+1, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9);
			frames(h, image, sprite, "exitInvisible", row+1, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20);
		} finally {
			image.dispose();
		}
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.JUMBLE);
		for (int i = 0; i < 6; i++) {
			int group = i;
			h.world("检查贴图与动作", () -> checkGroup(h, group));
			ScrollOfRecharging scroll = h.give(new ScrollOfRecharging());
			float before = h.now();
			h.useAndWait(scroll, Scroll.AC_READ);
			h.check(h.now() - before == 1 && h.get(() -> !Dungeon.hero.animationBusy),
					"第" + (group+1) + "组阅读一回合后恢复行动");
		}
		h.saveAndReload();
		h.check(h.get(() -> ((JumbleSprite) Dungeon.hero.sprite).group() == 5
				&& Dungeon.hero.buff(JumbleChangeBuff.class).currentGroup() == 5), "读档时保留最后一组外观");
	}
}
