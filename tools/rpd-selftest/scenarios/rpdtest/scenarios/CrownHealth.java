package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.LightKing;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import rpdtest.H;
import rpdtest.Scenario;

public class CrownHealth implements Scenario {
	public String describe() { return "光明之冠的四个生命门槛、低生命减伤和两种语言的实际说明"; }

	public void run(H h) {
		Arena.start(h);
		LightKing crown = h.give(new LightKing());
		Rat rat = Arena.dummy(h, Arena.c(11,10));
		h.world("门槛两侧", () -> {
			Hero hero = Dungeon.hero;
			hero.belongings.setWeapon(null);
			WandOfMagicMissile wand = new WandOfMagicMissile() {
				public int min(int lvl) { return 100; }
				public int max(int lvl) { return 100; }
			};
			crown.identify();
			hero.HT = 100;
			for (int i = 0; i < 4; i++) {
				crown.level(i);
				hero.HP = 90 - i * 5;
				int high = new int[]{125, 133, 141, 150}[i];
				int low = new int[]{80, 75, 71, 67}[i];
				h.check(hero.attackProc(rat, 100) == high && wand.damageRoll() == high, "达到门槛 " + high);
				h.check(hero.attackProc(rat, 0) == 0, "无伤害时不会凭空多出一点伤害");
				hero.HP--;
				h.check(hero.attackProc(rat, 100) == low && wand.damageRoll() == low, "低于门槛 " + low);
				for (Languages language : new Languages[]{Languages.ENGLISH, Languages.CHINESE}) {
					Messages.setup(language);
					String text = crown.statsDesc();
					h.check(text.contains((90 - i * 5) + "%") && text.contains((high - 100) + "%")
							&& text.contains((100 - low) + "%") && text.contains(Messages.get(crown, "stats_desc_no")),
							"增减幅度 " + language + " +" + i);
				}
			}
			GameScene.show(new WndInfoItem(crown));
		});
		h.frames(5);
		h.screenshot("crown");
	}
}
