package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Berserk;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deminion;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.HellFiend;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Stone;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.*;
import java.util.function.Supplier;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class PortraitProse implements Scenario {
	public String describe() { return "竖屏查看实战怪物、状态、天赋、战技和升级预览"; }
	private void show(H h, String label, Supplier<Window> create) {
		h.input(label, () -> {
			Window window = create.get();
			GameScene.show(window);
			if (window instanceof WndCombo || window instanceof WndBerserk) {
				for (Object child : Reflect.<java.util.List<?>>get(window, "members")) {
					if (child instanceof com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock) {
						com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock title =
								(com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock) child;
						h.check(title.left() >= 0 && title.right() <= Reflect.<Integer>get(window, "width"), label + " 标题完整");
					}
				}
			}
			int h0 = Reflect.get(window, "height");
			int w0 = Reflect.get(window, "width");
			h.check(h0 <= PixelScene.uiCamera.height && w0 <= PixelScene.uiCamera.width,
					label + " 内容 " + w0 + "×" + h0 + " 屏幕 " + PixelScene.uiCamera.width + "×" + PixelScene.uiCamera.height);
		});
		h.frames(7);
		h.screenshot(label);
		h.closeWindows();
	}

	public void run(H h) {
		Arena.start(h);
		Deminion imp = h.spawn(new Deminion(), Arena.c(11,10));
		HellFiend fiend = h.spawn(new HellFiend(), Arena.c(10,11));
		LeatherArmor armor = h.give(new LeatherArmor());
		h.world("布置实战状态", () -> {
			armor.identify();
			armor.level(10);
			armor.inscribe(new Stone());
			armor.glyphHardened = true;
			Combo combo = Buff.affect(Dungeon.hero, Combo.class);
			for (int i = 0; i < 7; i++) combo.hit();
			Berserk b = Buff.affect(Dungeon.hero, Berserk.class);
			b.damage(1000);
			Buff.prolong(Dungeon.hero, Deminion.Sigil.class, Deminion.Sigil.DURATION);
		});
		Languages original = h.get(Messages::lang);
		for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
			h.world("切换语言", () -> Messages.setup(lang));
			String p = lang == Languages.CHINESE ? "zh-" : "en-";
			show(h, p+"combo", () -> {
				Combo combo = Dungeon.hero.buff(Combo.class);
				combo.isFinish = false;
				return new WndCombo(combo);
			});
			show(h, p+"finish", () -> {
				Combo combo = Dungeon.hero.buff(Combo.class);
				combo.isFinish = true;
				return new WndCombo(combo);
			});
			show(h, p+"berserk", () -> new WndBerserk(Dungeon.hero.buff(Berserk.class)));
			show(h, p+"rage", () -> new WndInfoBuff(Dungeon.hero.buff(Berserk.class)));
			show(h, p+"staff", () -> new WndInfoTalent(Talent.WAND_DODGE, 1, null));
			show(h, p+"superstition", () -> new WndInfoTalent(Talent.SUPERSTITION, 1, null));
			show(h, p+"upgrade", () -> new WndUpgrade(new ScrollOfUpgrade(), armor, false));
			show(h, p+"deminion", () -> new WndInfoMob(imp));
			show(h, p+"fiend", () -> new WndInfoMob(fiend));
			show(h, p+"sigil", () -> new WndInfoBuff(Dungeon.hero.buff(Deminion.Sigil.class)));
		}
		h.world("恢复", () -> Messages.setup(original));
	}
}
