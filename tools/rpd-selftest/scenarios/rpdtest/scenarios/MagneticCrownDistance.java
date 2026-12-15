package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MagneticCrown;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Scenario;

public class MagneticCrownDistance implements Scenario {
	public String describe() { return "王冠比较直线距离，保留斜角范围和等距友方优先"; }

	public void run(H h) {
		Arena.start(h);
		MagneticCrown crown = h.give(new MagneticCrown());
		h.useAndWait(crown, EquipableItem.AC_EQUIP);
		int start = h.heroPos();
		int outside = Arena.c(6, 10);
		h.use(crown, MagneticCrown.AC_ACTIVATE);
		h.input("选择范围外的空格", () -> GameScene.handleCell(outside));
		h.check(h.heroPos() == start && h.get(() -> "3/3".equals(crown.status())), "超过三格不能拉动，也不扣充能");

		int target = Arena.c(13, 13);
		Rat rat = Arena.dummy(h, Arena.c(13, 10));
		h.useOn(crown, MagneticCrown.AC_ACTIVATE, target);
		h.check(h.get(() -> rat.pos == target && Dungeon.hero.pos == start), "直走三格的敌人比斜向三格的英雄更近");

		place(h, start);
		int corner = Arena.c(7, 7);
		h.useOn(crown, MagneticCrown.AC_ACTIVATE, corner);
		h.check(h.heroPos() == corner, "斜角三格仍在作用范围内");

		place(h, start);
		int middle = Arena.c(8, 10);
		Arena.dummy(h, Arena.c(6, 10));
		h.useOn(crown, MagneticCrown.AC_ACTIVATE, middle);
		h.check(h.heroPos() == middle, "距离相同优先友方");

		place(h, start);
		h.world("四格王冠", () -> crown.upgrade(2));
		Rat straight = Arena.dummy(h, Arena.c(13, 11));
		int farther = Arena.c(13, 7);
		h.useOn(crown, MagneticCrown.AC_ACTIVATE, farther);
		h.check(h.get(() -> straight.pos == farther && Dungeon.hero.pos == start), "直走四格比斜走三格更近");

		place(h, Arena.c(6, 7));
		h.world("五格王冠", () -> crown.upgrade(2));
		Arena.dummy(h, Arena.c(9, 6));
		int tie = Arena.c(6, 2);
		h.useOn(crown, MagneticCrown.AC_ACTIVATE, tie);
		h.check(h.heroPos() == tie, "直走五格与横三纵四等距，仍然优先拉友方");
	}

	private void place(H h, int cell) {
		h.placeHero(cell);
		h.world("刷新视野", () -> Dungeon.observe());
	}
}
