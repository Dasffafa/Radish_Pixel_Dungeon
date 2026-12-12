package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.JumbleChangeBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.JumbleTalents;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.HeroicLeap;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.toys.TieredToy;
import java.lang.reflect.Field;
import rpdtest.H;
import rpdtest.Scenario;

public class JumbleShift implements Scenario {
	@Override
	public String describe() {
		return "杂散转职、使用皇冠、倒计时变身与读档";
	}

	private static void resetForNextTick() {
		try {
			Field turns = JumbleChangeBuff.class.getDeclaredField("turnsRemaining");
			turns.setAccessible(true);
			turns.setFloat(Dungeon.hero.buff(JumbleChangeBuff.class), 1f);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.JUMBLE, "RPDTEST");
		h.checkFatal(h.get(() -> Dungeon.hero.heroClass == HeroClasses.JUMBLE && Dungeon.hero.jumbleLoadout != null
				&& Dungeon.hero.buffs(JumbleChangeBuff.class).size() == 1), "新局有一套开局物品与一个倒计时");
		h.world("杂散转职", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.JUMBLE;
			JumbleTalents.initSubclass(hero);
			hero.belongings.armor.attachToy(new TieredToy.SplittingArrows());
		});
		HeroSubClass first = h.get(() -> Dungeon.hero.jumbleFirst);
		HeroSubClass second = h.get(() -> Dungeon.hero.jumbleSecond);
		h.check(first != second && first != HeroSubClasses.NONE && second != HeroSubClasses.NONE, "两种固定转职");
		KingsCrown crown = h.give(new KingsCrown());
		h.input("杂散使用皇冠", () -> crown.upgradeArmor(Dungeon.hero, Dungeon.hero.belongings.armor, new HeroicLeap()));
		h.waitReady();
		h.check(h.get(() -> Dungeon.hero.belongings.armor instanceof ClassArmor
				&& Dungeon.hero.belongings.armor.hasToy(TieredToy.SplittingArrows.class)), "皇冠保留玩具");
		for (int n = 0; n < 24; n++) {
			h.world("倒计时剩余一回合", JumbleShift::resetForNextTick);
			float before = h.now();
			h.rest(1);
			h.check(h.get(() -> !Dungeon.hero.animationBusy && Dungeon.hero.belongings.armor instanceof ClassArmor
					&& Dungeon.hero.armorAbility instanceof HeroicLeap && Dungeon.hero.talents.get(2).size() == 6
					&& !Dungeon.hero.talents.get(3).containsKey(Talent.REEF_TIER4))
					&& h.now() - before == 2f, "变身耗时一回合且保留皇冠技能");
			if (n % 6 == 1) h.saveAndReload();
		}
		h.check(h.get(() -> Dungeon.hero.hasSubClass(first) && Dungeon.hero.hasSubClass(second)
				&& Dungeon.hero.buffs(JumbleChangeBuff.class).size() == 1), "读档前后双转职与变身计时器不变");
	}
}
