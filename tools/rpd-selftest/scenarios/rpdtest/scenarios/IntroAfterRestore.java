package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.journal.Guidebook;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.ui.StatusPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class IntroAfterRestore implements Scenario {
	public String describe() { return "只有仍可拾书或阅读引导页时才隐藏操作栏"; }

	static boolean controlsVisible() {
		StatusPane status = Reflect.get(ShatteredPixelDungeon.scene(), "status");
		Toolbar toolbar = Reflect.get(ShatteredPixelDungeon.scene(), "toolbar");
		return status.visible && status.active && toolbar.visible && toolbar.active;
	}

	public void run(H h) {
		h.get(() -> { SPDSettings.intro(true); return true; });
		h.newGame(HeroClasses.WARRIOR, "RPDTEST");
		h.check(h.get(() -> SPDSettings.intro() && !controlsVisible()), "普通首局仍显示拾书引导");
		h.saveAndReload();
		h.check(h.get(() -> SPDSettings.intro() && !controlsVisible()), "尚未拾书时读档保持引导");
		h.world("拾取书籍但还没打开引导页", () -> {
			for (Heap heap : Dungeon.level.heaps.valueList()) {
				for (Item item : heap.items) {
					if (item instanceof Guidebook) {
						heap.pickUp(item);
						Document.ADVENTURERS_GUIDE.findPage(Document.GUIDE_INTRO);
						return;
					}
				}
			}
			h.require(false, "第一层应有引导书");
		});
		h.saveAndReload();
		h.check(h.get(() -> SPDSettings.intro() && !controlsVisible()), "拾书后读档仍能继续阅读");
		h.world("模拟在新设备上恢复已拾书的楼层", () -> Document.ADVENTURERS_GUIDE.deletePage(Document.GUIDE_INTRO));
		h.saveAndReload();
		h.check(h.get(() -> !SPDSettings.intro() && controlsVisible()), "无书和引导页时能正常使用状态栏及背包");
	}
}
