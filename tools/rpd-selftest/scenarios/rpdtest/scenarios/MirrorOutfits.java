package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.CountessDress;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SoulMix;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MirrorSprite;
import com.watabou.noosa.Image;
import com.watabou.noosa.MovieClip.Animation;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class MirrorOutfits implements Scenario {
	@Override public String describe() { return "镜像与虹色幻影复制穿着，换同阶护甲及读档后仍与本体一致"; }

	private int row(Image image) {
		return Math.round(image.frame().top * image.texture.height / 15f);
	}

	private void check(H h, int expected) {
		h.require(h.waitUntil(() -> !RegionBossSupport.find(MirrorImage.class).sprite.isMoving
				&& !RegionBossSupport.find(PrismaticImage.class).sprite.isMoving, 60), "移动完成");
		h.frames(1);
		h.world("比较镜像与本体衣装", () -> {
			Image mirror = RegionBossSupport.find(MirrorImage.class).sprite;
			Image guard = RegionBossSupport.find(PrismaticImage.class).sprite;
			h.require(row(Dungeon.hero.sprite) == expected, "本体衣装行 " + expected);
			h.check(row(mirror) == expected, "镜像衣装行应为 " + expected + "，实际 " + row(mirror));
			h.check(row(guard) == expected, "虹色幻影衣装行应为 " + expected + "，实际 " + row(guard));
		});
	}

	private void switching(H h) {
		int[] callbacks = {0};
		h.world("变身换帧与镜像攻击交错", () -> {
			MirrorSprite sprite = (MirrorSprite) RegionBossSupport.find(MirrorImage.class).sprite;
			Animation standing = Reflect.get(Dungeon.hero.sprite, "idle");
			Animation original = Reflect.get(sprite, "idle");
			Animation incoming = new Animation(1, true);
			try {
				Reflect.set(Dungeon.hero.sprite, "idle", incoming);
				sprite.updateArmor();
				h.check(Reflect.get(sprite, "idle") == original, "新帧未就绪时保留旧外观");
				incoming.frames(standing.frames.clone());
				sprite.attack(Dungeon.hero.pos, () -> {
					callbacks[0]++;
					sprite.idle();
				});
				sprite.updateArmor();
				h.check(Reflect.get(sprite, "idle") == original, "攻击中不换帧");
			} finally {
				Reflect.set(Dungeon.hero.sprite, "idle", standing);
			}
		});
		h.check(h.waitUntil(() -> callbacks[0] == 1, 60), "攻击回调完成");
	}

	@Override public void run(H h) {
		Arena.start(h, HeroClasses.ENGINEER);
		h.world("力量足够", () -> Dungeon.hero.STR = 25);
		h.useAndWait(h.give(new CountessDress()), Armor.AC_EQUIP);
		PrismaticImage guard = new PrismaticImage();
		h.world("释放镜像", () -> {
			guard.duplicate(Dungeon.hero, 40);
			guard.state = guard.PASSIVE;
			h.require(ScrollOfMirrorImage.spawnImages(Dungeon.hero, 1) == 1, "生成镜像");
		});
		h.spawn(guard, Arena.c(12, 10));
		check(h, 18);
		h.useAndWait(h.give(new LeatherArmor()), Armor.AC_EQUIP);
		check(h, 2);
		h.useAndWait(h.give(new CountessDress()), Armor.AC_EQUIP);
		check(h, 18);
		h.useAndWait(h.give(new SoulMix()), Armor.AC_EQUIP);
		check(h, 21);
		h.saveAndReload();
		check(h, 21);
		h.frames(30);
		h.screenshot("mirror");
		switching(h);
	}
}
