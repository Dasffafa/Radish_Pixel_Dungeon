package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deminion;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Gorgon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Grudge;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Phoenix;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ZombieHand;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import rpdtest.H;
import rpdtest.Scenario;

import java.util.HashSet;

public class StatusArt implements Scenario {
	public String describe() { return "新增负面和中立状态大小图标均独立加载，双语名称有效"; }

	public void run(H h) {
		Arena.start(h);
		h.world("状态图集", () -> {
			Buff[] buffs = {new CardDrawer.DrawCooldown(), new CardDrawer.CompressCooldown(),
					new CancelAttackCooldown(), new CatapultStartCooldown(), new WheelchairCrashBuff(),
					new HealingBlocked(), new Gorgon.Petrification(), new Grudge.Haunted(), new Deminion.Sigil(),
					new Phoenix.Scorch(), new HolyLowBurinng(), new Crystal.Crystallized(), new ZombieHand.Infection()};
			Window window = new Window(128, 100);
			for (boolean big : new boolean[]{false, true}) {
				HashSet<String> seen = new HashSet<>();
				BuffIcon empty = new BuffIcon(BuffIndicator.NONE, big);
				for (int i = 0; i < buffs.length; i++) {
					Buff buff = buffs[i];
					BuffIcon icon = new BuffIcon(buff, big);
					int size = big ? 16 : 7;
					h.check(icon.width() == size && icon.height() == size && seen.add(buff.icon())
							&& (icon.texture != empty.texture || icon.frame().left != empty.frame().left
							|| icon.frame().top != empty.frame().top), buff.icon() + " " + size);
					icon.x = 6 + 24 * (i % 5) + (big ? 0 : 4);
					icon.y = 4 + 32 * (i / 5) + (big ? 0 : 19);
					window.add(icon);
				}
			}
			for (Languages lang : new Languages[]{Languages.ENGLISH, Languages.CHINESE}) {
				Messages.setup(lang);
				for (Buff buff : buffs) {
					String text = buff.name();
					h.check(text != null && !text.isEmpty() && !text.contains("NO TEXT FOUND")
							&& !text.contains("!!!"), lang + " " + buff.icon() + " " + text);
				}
			}
			GameScene.show(window);
		});
		h.frames(6);
		h.screenshot("buff-sizes");
		h.closeWindows();
	}
}
