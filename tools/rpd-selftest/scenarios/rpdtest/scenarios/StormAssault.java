package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.MagicWarrior;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.MagicWarrior.StormAssaultTracker;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import rpdtest.H;
import rpdtest.Scenario;

public class StormAssault implements Scenario {
	public String describe() { return "魔武士的天赋物品与骤雨攻势的十回合窗口"; }

	private static void checkHits(H h, int expected) {
		h.world("攻防次数 " + expected, () -> {
			Hero hero = Dungeon.hero;
			StormAssaultTracker tracker = hero.buff(StormAssaultTracker.class);
			int count = tracker == null ? 0 : tracker.hits();
			h.check(count == expected, "有效攻防次数 " + count + "/" + expected);
			h.check(MagicWarrior.stormAssaultMultiplier(hero) == (expected >= 5 ? 1.7f : 1f), "附魔强度");
		});
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.WARRIOR);
		h.world("浮点边界与同刻连击", () -> {
			StormAssaultTracker tracker = new StormAssaultTracker();
			tracker.time = Actor.now() + Math.nextUp(10f);
			h.check(tracker.hits() == 0, "冷却舍入不会点亮空槽");
			tracker.onHit();
			tracker.onHit();
			h.check(tracker.hits() == 2, "同刻连击逐次生效");
		});
		h.world("独立升级两个天赋", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.MAGIC_WARRIOR;
			for (Talent talent : new Talent[]{Talent.SPECTRAL_WARD, Talent.STORM_ASSAULT}) {
				hero.talents.get(2).put(talent, 0);
				hero.upgradeTalent(talent);
				TalentRequirement.sync(hero);
				h.check(hero.hasTalent(talent) && hero.belongings.getItem(MagesStaff.class) == null,
						"不赠送法师魔杖 " + talent);
			}
		});
		for (int i = 0; i < 5; i++) {
			if (i > 0) RegionBossSupport.advance(h, 1);
			final boolean attack = i % 2 == 0;
			h.world("交替攻击和受击", () -> {
				Hero hero = Dungeon.hero;
				if (attack) hero.subClass.onAttackProc(hero, null, 0, true, true);
				else hero.subClass.onDefenseProc(hero, null, 0);
			});
			checkHits(h, i + 1);
		}
		RegionBossSupport.advance(h, 5);
		h.saveAndReload();
		checkHits(h, 5);
		h.check(h.get(() -> Dungeon.hero.belongings.getItem(MagesStaff.class) == null), "重载不补发");
		RegionBossSupport.advance(h, 1);
		checkHits(h, 4);
		h.world("补足五次", () -> Dungeon.hero.buff(StormAssaultTracker.class).onHit());
		checkHits(h, 5);
		RegionBossSupport.advance(h, 1);
		checkHits(h, 4);
		RegionBossSupport.advance(h, 9);
		checkHits(h, 0);
		h.world("保留已有魔杖", () -> {
			MagesStaff staff = new MagesStaff();
			h.check(staff.collect(), "获得魔杖");
			TalentRequirement.sync(Dungeon.hero);
			h.check(Dungeon.hero.belongings.getItem(MagesStaff.class) == staff, "原魔杖仍在");
		});
	}
}
