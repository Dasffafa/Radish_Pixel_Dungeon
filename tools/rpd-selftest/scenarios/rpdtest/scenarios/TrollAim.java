package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfDisintegration;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.YetWand.WandOfCorret;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import rpdtest.H;
import rpdtest.Scenario;

/** 点选边缘保留实际射线，贯穿整块只命中一次。 */
public class TrollAim implements Scenario {
	public String describe() { return "侧射绕开中线掩体，穿透射线按部件计次"; }

	public static class Beam extends WandOfDisintegration {
		int rolls;
		@Override
		public int damageRoll(int level) {
			rolls++;
			return super.damageRoll(level);
		}
	}

	@Override
	public void run(H h) {
		TrollArena.start(h);
		h.placeHero(TrollArena.c(10,10));
		h.world("正中设障", () -> {
			TrollArena.hold();
			h.require(TrollArena.arena().placeShelf(TrollArena.c(10,7)), "中线有书架");
			Dungeon.observe();
		});
		WandOfMagicMissile wand = h.give(new WandOfMagicMissile());
		int full = health(h);
		h.zap(wand, TrollGodLevel.anchor(0));
		h.check(health(h) == full, "向正中射击会被正中书架拦下");
		h.zap(wand, TrollArena.c(11,5));
		h.check(health(h) < full, "向外缘射击绕过书架，实际伤害落到身躯");
		h.placeHero(TrollArena.c(7,3));
		Beam beam = h.give(new Beam());
		int before = health(h);
		h.zap(beam, TrollArena.c(14,3));
		h.check(health(h) < before && beam.rolls == 1, "解离穿过身躯上排三格只结算一次 " + beam.rolls);
		WandOfCorret smite = h.give(new WandOfCorret());
		before = health(h);
		h.zap(smite, TrollArena.c(14,3));
		h.check(health(h) < before, "惩击同样能打到身躯外缘");
	}

	private int health(H h) {
		return h.get(() -> TrollArena.arena().part(0).HP);
	}
}
