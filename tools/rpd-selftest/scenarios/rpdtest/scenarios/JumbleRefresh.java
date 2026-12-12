package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.JumbleChangeBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Scenario;

public class JumbleRefresh implements Scenario {
	@Override
	public String describe() {
		return "变身期间快捷栏延迟读取法杖等级，渲染不中断，结束后自动刷新";
	}

	public static class Staff extends MagesStaff {
		private volatile int reads;

		public Staff() {
			super(new WandOfMagicMissile());
		}

		@Override
		public int buffedVisiblyUpgraded() {
			reads++;
			return super.buffedVisiblyUpgraded();
		}
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.JUMBLE, "RPDTEST");
		Staff staff = h.give(new Staff());
		h.world("显示法师法杖", () -> {
			Dungeon.quickslot.setSlot(0, staff);
			Item.updateQuickslot();
		});
		h.frames(5);
		h.checkFatal(staff.reads > 0, "快捷栏会读取法杖等级");
		int before;
		JumbleChangeBuff.STATE_LOCK.lock();
		try {
			before = staff.reads;
			h.get(() -> {
				Item.updateQuickslot();
				return true;
			});
			h.frames(5);
			h.check(staff.reads == before && GameScene.updateItemDisplays, "变身期间保留刷新请求，不遍历正在替换的背包");
		} finally {
			JumbleChangeBuff.STATE_LOCK.unlock();
		}
		h.frames(5);
		h.check(staff.reads > before && !GameScene.updateItemDisplays, "变身后下一次刷新能读取完整装备");
	}
}
