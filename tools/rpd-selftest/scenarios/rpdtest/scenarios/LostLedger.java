package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ArchiveDesk;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.Reflection;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class LostLedger implements Scenario {
	public String describe() { return "遗失的卷宗，盲视、鉴定、带走及读档"; }

	private ArchiveDesk desk() {
		for (Mob mob : Dungeon.level.mobs) if (mob instanceof ArchiveDesk) return (ArchiveDesk)mob;
		return null;
	}

	private Scroll scroll() { return Reflect.get(desk(), "scroll"); }

	private void open(H h) {
		h.input("点击阅卷台", () -> GameScene.handleCell(desk().pos));
		h.frames(12);
		h.require(h.findWindow(WndOptions.class) != null, "显示卷宗选项");
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, Arena.SEED);
		h.setHeroHP(500, 500);
		for (int i = 2; i < Dungeon.layout.stride; i++) {
			h.gotoLevel(3 * Dungeon.layout.stride + i, null);
			if (h.get(() -> desk() != null)) break;
		}
		h.require(h.get(() -> desk() != null && !scroll().isKnown() && !(scroll() instanceof ScrollOfUpgrade)), "未鉴定普通卷轴");
		int pos = h.get(() -> desk().pos);
		h.placeHero(pos - 1);
		h.world("观察阅卷台", Dungeon::observe);
		Class<? extends Scroll> type = h.get(() -> scroll().getClass());
		h.world("放入同类卷轴", () -> h.require(Reflection.newInstance(type).collect(), "放入背包"));
		h.saveAndReload();
		h.frames(42);
		h.check(h.get(() -> scroll().getClass() == type && !scroll().isKnown()), "读档不重抽不鉴定");
		h.screenshot("desk");
		open(h);
		h.screenshot("study");
		h.chooseOption(2);
		h.check(h.get(() -> desk() != null && !scroll().isKnown()), "离开不消耗");
		open(h);
		h.get(() -> Buff.affect(Dungeon.hero, Blindness.class, 3f));
		h.chooseOption(1);
		h.check(h.get(() -> desk() != null && !scroll().isKnown()), "致盲时无法辨认");
		h.world("恢复视力", () -> Buff.detach(Dungeon.hero, Blindness.class));
		open(h);
		h.chooseOption(1);
		h.waitReady();
		h.check(h.get(() -> desk() == null && Dungeon.hero.belongings.getItem(type).isKnown()
				&& Dungeon.hero.belongings.getItem(type).quantity() == 1), "辨认同类卷轴，不施法不复制");
		h.saveAndReload();
		h.check(h.get(() -> desk() == null && Dungeon.hero.belongings.getItem(type).isKnown()), "读档保留鉴定");
		ArchiveDesk copy = new ArchiveDesk();
		h.world("已知卷轴", () -> Reflect.set(copy, "scroll", Reflection.newInstance(type)));
		h.require(h.get(() -> Actor.findChar(pos) == null), "原位置腾空");
		h.spawn(copy, pos);
		open(h);
		h.screenshot("known");
		h.chooseOption(1);
		h.check(h.get(() -> desk() == copy), "已知卷轴只剩带走和离开");
		open(h);
		h.chooseOption(0);
		h.waitReady();
		h.check(h.get(() -> desk() == null && Dungeon.hero.belongings.getItem(type).quantity() == 2), "带走并合并");
	}
}
