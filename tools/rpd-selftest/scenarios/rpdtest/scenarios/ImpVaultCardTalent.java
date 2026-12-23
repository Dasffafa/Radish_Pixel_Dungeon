package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.TalentRequirement;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import rpdtest.H;
import rpdtest.Scenario;

public class ImpVaultCardTalent implements Scenario {
	public String describe() { return "旧档杂散在宝库首次获得抽卡器，返程只补发一次"; }

	@Override
	public void run(H h) {
		ImpVaultMirrorJumble.warriorLoadout(h);
		h.world("杂散获得空转大师身份，尚未学习空转卡", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.JUMBLE;
			hero.jumbleFirst = HeroSubClasses.SPIN_MASTER;
			hero.jumbleSecond = HeroSubClasses.BATTLEMAGE;
			Talent.initSubclassTalents(hero);
			hero.talents.get(2).put(Talent.SPIN_CARD, 0);
			h.require(hero.belongings.getItem(CardDrawer.class) == null, "主线尚无抽卡器");
		});
		ImpVault.openEntrance(h, 23);
		h.require(h.get(() -> Dungeon.hero.belongings.getItem(CardDrawer.class) == null), "进库前确认尚无抽卡器");
		ImpVault.confirmEntrance(h);
		h.world("还原旧版在库内学习天赋后已发放的抽卡器", () -> {
			Hero hero = Dungeon.hero;
			hero.talents.get(2).put(Talent.SPIN_CARD, 1);
			hero.talentRequirementItems.add(CardDrawer.class.getName());
			h.require(new CardDrawer().collect(hero.belongings.backpack), "旧档库内已有抽卡器");
		});
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.hasTalent(Talent.SPIN_CARD)), "保留已学天赋");
		h.check(h.get(() -> Dungeon.hero.belongings.getItem(CardDrawer.class) == null
				&& !Dungeon.hero.talentRequirementItems.contains(CardDrawer.class.getName())), "同时清理库内抽卡器和错误的已发放记录");
		ImpVault.takeStatue(h);
		ImpVault.leave(h);
		h.check(h.get(() -> Dungeon.hero.belongings.getAllItems(CardDrawer.class).size() == 1), "返程补发主线没有的抽卡器");
		h.saveAndReload();
		h.world("再次同步天赋", () -> {
			Hero hero = Dungeon.hero;
			TalentRequirement.sync(hero);
			h.check(hero.belongings.getAllItems(CardDrawer.class).size() == 1
					&& hero.talentRequirementItems.contains(CardDrawer.class.getName()), "重复同步不再补发");
		});
	}
}
