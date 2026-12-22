package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.TalentRequirement;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.PulseWand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import rpdtest.H;
import rpdtest.Scenario;

public class ImpVaultMirrorRequirements implements Scenario {
	public String describe() { return "无牌组杂散在宝库获得法杖天赋，镜像不占用主线首次发放"; }

	public void run(H h) {
		ImpVaultMirrorJumble.warriorLoadout(h);
		h.world("固定为未获得两件专属物品的杂散", () -> {
			Hero hero = Dungeon.hero;
			h.require(hero.cardDeck == null && hero.belongings.getItem(PulseWand.class) == null
					&& hero.belongings.getItem(MagesStaff.class) == null, "初始没有牌组和两件法杖");
			hero.talents.get(1).put(Talent.PULSE_ENERGY, 0);
			hero.talents.get(2).put(Talent.EMPOWERED_STRIKE, 0);
		});
		ImpVault.enterFromMain(h, 19);
		h.world("固定为脉冲法杖镜像", () -> ImpVaultMirror.mirror().createReward(HeroClasses.ENGINEER));
		ImpVaultMirror.claim(h);
		h.world("有同类镜像及没有镜像时分别点天赋", () -> {
			Hero hero = Dungeon.hero;
			hero.upgradeTalent(Talent.PULSE_ENERGY);
			hero.upgradeTalent(Talent.EMPOWERED_STRIKE);
			h.require(hero.hasTalent(Talent.PULSE_ENERGY) && hero.hasTalent(Talent.EMPOWERED_STRIKE), "两项天赋已加点");
			h.check(hero.belongings.getAllItems(PulseWand.class).size() == 1
					&& !hero.talentRequirementItems.contains(PulseWand.class.getName()), "镜像不登记为主线已发");
			h.check(hero.belongings.getItem(MagesStaff.class) == null
					&& !hero.talentRequirementItems.contains(MagesStaff.class.getName()), "库内不发内嵌魔弹的魔杖");
		});
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.cardDeck == null && Dungeon.hero.belongings.getItem(MagesStaff.class) == null),
				"读档时仍延后发放");
		ImpVault.takeStatue(h);
		ImpVault.leave(h);
		checkRestored(h);
		h.saveAndReload();
		checkRestored(h);
	}

	private static void checkRestored(H h) {
		h.world("主线物品登记", () -> {
			Hero hero = Dungeon.hero;
			h.check(hero.belongings.getAllItems(PulseWand.class).size() == 1
					&& hero.talentRequirementItems.contains(PulseWand.class.getName()), "主线发放一次脉冲法杖");
			h.check(hero.belongings.getAllItems(MagesStaff.class).size() == 1
					&& hero.belongings.getItem(MagesStaff.class).wandClass() != null
					&& hero.talentRequirementItems.contains(MagesStaff.class.getName()), "主线发放一次内嵌法杖的魔杖");
			TalentRequirement.sync(hero);
			h.check(hero.belongings.getAllItems(PulseWand.class).size() == 1
					&& hero.belongings.getAllItems(MagesStaff.class).size() == 1, "重复同步不增发");
		});
	}
}
