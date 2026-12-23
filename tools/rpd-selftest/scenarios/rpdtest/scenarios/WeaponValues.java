package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.*;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import rpdtest.H;
import rpdtest.Scenario;

public class WeaponValues implements Scenario {
	public String describe() { return "显示当前武器特效数值，保护未鉴定信息，检查双语竖屏详情"; }

	private void check(H h, MeleeWeapon item, String base, String plusThree, Languages lang) {
		String tag = lang + "-" + item.getClass().getSimpleName();
		h.world("核对数值", () -> {
			item.levelKnown = false;
			String typical = item.statsInfo();
			item.level(3);
			h.check(typical.equals(item.statsInfo()) && typical.contains(base), tag + " 未鉴定数值 " + typical);
			item.identify();
			String info = item.statsInfo();
			h.check(info.contains(plusThree) && !info.contains("!!!") && !info.contains("%d")
					&& !info.contains("%s") && !info.contains("%%") && !info.contains("5回合")
					&& !info.contains("5 turns") && !info.contains("武器等级") && !info.contains("weapon level"),
					tag + " 当前数值 " + info);
			GameScene.show(new WndInfoItem(item));
		});
		h.frames(5);
		WndInfoItem window = h.findWindow(WndInfoItem.class);
		h.check(window != null && h.get(() -> window.camera.height <= PixelScene.uiCamera.height
				&& window.camera.width <= PixelScene.uiCamera.width), tag + " 竖屏物品窗");
		h.screenshot(tag);
		h.closeWindows();
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.ROGUE);
		Languages original = h.get(Messages::lang);
		for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
			h.world("切换语言", () -> Messages.setup(lang));
			check(h, new ZenStaff(), "10%", "17.5%", lang);
			check(h, new RavenousHydra(), "4", "7", lang);
			check(h, new RottenLance(), "1", "4", lang);
			check(h, new HeavyCannon(), "1.5", "2.1", lang);
			check(h, new GrapplingHook(), "1", "1", lang);
			check(h, new Morello(), "2", "4", lang);
			check(h, new WingSword(), "40%", "52%", lang);
			check(h, new ReplacePoint(), "3", "4", lang);
			h.world("小数和上限", () -> {
				GrapplingHook hook = new GrapplingHook();
				hook.identify();
				hook.level(1);
				h.check(hook.statsInfo().contains("0.67"), lang + " 额外耗时");
				hook.level(5);
				h.check(hook.statsInfo().contains("0.67"), lang + " 节省耗时");
				ZenStaff staff = new ZenStaff();
				staff.identify();
				staff.level(40);
				h.check(staff.statsInfo().contains("100%"), lang + " 度化概率有上限");
			});
		}
		h.world("还原", () -> Messages.setup(original));
	}
}
