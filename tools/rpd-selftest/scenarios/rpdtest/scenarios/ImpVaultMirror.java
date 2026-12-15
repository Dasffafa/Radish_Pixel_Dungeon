package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VaultMirror;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DwarfToken;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import rpdtest.H;
import rpdtest.Scenario;

public class ImpVaultMirror implements Scenario {
	public String describe() { return "九职业镜像奖励、机关与宝库守卫行动"; }

	public void run(H h) {
		ImpVault.enter(h, "CAVERN", 17);
		h.setHeroHP(500, 500);
		h.world("检查各职业镜像", () -> {
			for (HeroClass cls : new HeroClass[]{HeroClasses.WARRIOR, HeroClasses.MAGE, HeroClasses.ROGUE,
					HeroClasses.HUNTRESS, HeroClasses.RECTOR, HeroClasses.MOONLIGHT, HeroClasses.CARDTRICKSTER,
					HeroClasses.ENGINEER, HeroClasses.JUMBLE}) {
				VaultMirror mirror = new VaultMirror();
				mirror.createReward(cls);
				h.check(mirror.reward != null, cls.name() + " 可领取镜像奖励");
			}
		});
		h.rest(12);
		h.saveAndReload();
		h.rest(6);
		h.check(h.get(() -> Dungeon.level instanceof VaultLevel && Dungeon.hero.isAlive()), "巡逻与机关读档后仍运行");
		h.give(new DwarfToken().quantity(10));
		ImpVault.leave(h);
		h.check(h.get(() -> Imp.Quest.earnedShop() && !Imp.Quest.pendingStatue), "未取得雕像但已满千分可开店");
	}
}
