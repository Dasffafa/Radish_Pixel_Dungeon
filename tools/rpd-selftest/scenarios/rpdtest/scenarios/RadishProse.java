package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.Andromeda;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MagneticCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SteelBlade;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoMob;
import rpdtest.H;
import rpdtest.Scenario;

public class RadishProse implements Scenario {
	public String describe() { return "怪物背景、神器、饰品和次要护甲中英文说明"; }

	public void run(H h) {
		Arena.start(h);
		Mob[] bosses = {new SewerCrocodile(), new CaveDragon(), new DwarfMech()};
		MagneticCrown crown = new MagneticCrown();
		SteelBlade blade = new SteelBlade();
		Andromeda gloves = new Andromeda();
		h.world("介绍与数值分开", () -> {
			for (Languages lang : new Languages[]{Languages.ENGLISH, Languages.CHINESE}) {
				Messages.setup(lang);
				boolean zh = lang == Languages.CHINESE;
				for (Mob boss : bosses) {
					String text = Messages.get(boss, "desc");
					h.check(EnchantmentText.readable(text, zh) && !text.matches("(?s).*[0-9].*"), boss.name());
				}
				h.check(EnchantmentText.readable(crown.desc(), zh) && !crown.desc().matches("(?s).*[0-9].*"), "王冠介绍");
				blade.level(3);
				blade.levelKnown = false;
				h.check(blade.statsDesc().contains("_31%_") && !blade.statsDesc().contains("50%"), "未鉴定显示通常值");
				blade.identify();
				h.check(blade.statsDesc().contains("_25%_") && blade.statsDesc().contains("_50%_"), "鉴定后显示实际值");
				h.check(EnchantmentText.readable(gloves.desc(), zh) && gloves.desc().contains("_30"), "预警手套");
			}
		});
		int x = 8;
		for (Mob mob : bosses) {
			mob.state = mob.PASSIVE;
			h.spawn(mob, Arena.c(x++, 8));
			h.world("查看首领", () -> GameScene.show(new WndInfoMob(mob)));
			h.frames(5);
			h.screenshot(mob.getClass().getSimpleName());
			h.closeWindows();
		}
		for (Item item : new Item[]{crown, blade, gloves}) {
			h.world("查看装备", () -> GameScene.show(new WndInfoItem(item)));
			h.frames(5);
			h.screenshot(item.getClass().getSimpleName());
			h.closeWindows();
		}
	}
}
