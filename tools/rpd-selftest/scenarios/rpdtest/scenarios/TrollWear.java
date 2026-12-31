package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.TrollGod;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.TrollGodSprite;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.RectF;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.List;

public class TrollWear implements Scenario {

	public String describe() { return "巨魔神三个部件各自破损，读档恢复残骸，清场时一起消失"; }

	static void checkFrames(H h, int... bases) {
		h.frames(3);
		h.world("核对正在显示的帧", () -> {
			for (int slot = 0; slot < bases.length; slot++) {
				TrollGod boss = TrollArena.arena().part(slot);
				if (bases[slot] < 0) {
					h.check(boss == null, "损毁部位不再是攻击目标");
					continue;
				}
				TrollGodSprite sprite = (TrollGodSprite) boss.sprite;
				TextureFilm film = Reflect.get(sprite, "film");
				RectF frame = sprite.frame();
				boolean rendered = false;
				for (int i = bases[slot]; i < bases[slot] + 4; i++) {
					RectF wanted = film.get(i);
					if (frame.left == wanted.left && frame.top == wanted.top
							&& frame.right == wanted.right && frame.bottom == wanted.bottom) rendered = true;
				}
				h.check(rendered, "实际帧所属档位 " + slot + " / " + bases[slot]);
			}
		});
	}

	private static void remains(H h, int expected) {
		h.frames(50);
		h.world("核对残骸和存活部件", () -> {
			TrollGodLevel a = TrollArena.arena();
			int count = 0;
			for (Object member : Reflect.<List<?>>get(a.warningLayer(), "members")) {
				if (!(member instanceof Image) || !member.getClass().getSimpleName().equals("Remains")
						|| !((Image) member).visible) continue;
				count++;
				int slot = Reflect.get(member, "slot");
				TextureFilm sheet = Reflect.get(member, "sheet");
				RectF actual = ((Image)member).frame();
				boolean worn = false;
				for (int i = 24; i < 28; i++) {
					RectF wanted = sheet.get(i);
					if (wanted.left == actual.left && wanted.top == actual.top) worn = true;
				}
				h.check(worn, "击破动画结束后维持四分之一血量的外观 " + slot);
				h.check(!a.intact(slot) && Actor.findChar(a.anchor(slot)) == null
						&& a.partAnchor(a.anchor(slot)) == -1, "残骸不占活动目标 " + slot);
			}
			h.check(count == expected, "可见残骸 " + count + " / " + expected);
		});
	}

	@Override
	public void run(H h) {
		TrollArena.start(h);
		h.world("依次跨过分档边界", () -> {
			TrollArena.hold();
			TrollGodLevel a = TrollArena.arena();
			a.part(0).HP = 901;
			a.part(1).HP = 301;
			a.part(2).HP = 151;
		});
		checkFrames(h, 0, 8, 16);
		h.world("三处各再减一", () -> {
			for (int slot = 0; slot < 3; slot++) TrollBrood.hit(TrollArena.arena().part(slot), 1);
		});
		// 身躯刚掉到四分之三血时立即吐卵，先看施法帧，再看同档的待机帧。
		checkFrames(h, 12, 16, 24);
		h.screenshot("wounds");
		h.frames(30);
		checkFrames(h, 8, 16, 24);
		h.saveAndReload();
		checkFrames(h, 8, 16, 24);
		h.world("恢复左手，击毁右手", () -> {
			TrollGodLevel a = TrollArena.arena();
			a.part(1).HP = a.part(1).HT;
			TrollBrood.hit(a.part(2), 2000);
		});
		remains(h, 1);
		checkFrames(h, 8, 0, -1);
		h.screenshot("one-down");
		h.saveAndReload();
		remains(h, 1);
		checkFrames(h, 8, 0, -1);
		TrollGodSprite torso = h.get(() -> (TrollGodSprite) TrollArena.arena().part(0).sprite);
		TrollGodSprite last = h.get(() -> (TrollGodSprite) TrollArena.arena().part(1).sprite);
		h.world("击毁躯干", () -> TrollBrood.hit(TrollArena.arena().part(0), 2000));
		remains(h, 2);
		h.screenshot("two-down");
		h.world("清场", () -> TrollBrood.hit(TrollArena.arena().part(1), 2000));
		h.frames(3);
		h.check(h.get(() -> (!torso.visible || torso.parent == null) && (!last.visible || last.parent == null)),
				"末次击杀后不再绘制任何临时死亡精灵");
		h.screenshot("clear");
		remains(h, 0);
		h.check(h.get(() -> !Dungeon.level.locked), "所有部位击碎后通关");
	}
}
