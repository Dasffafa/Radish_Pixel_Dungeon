package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Drowsy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WardenPrototype;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfLullaby;
import com.shatteredpixel.shatteredpixeldungeon.levels.WardenBossLevel;
import rpdtest.H;
import rpdtest.Scenario;

public class Extra_WardenLullaby implements Scenario {
	@Override
	public String describe() {
		return "盗贼无声步伐下实战读催眠卷轴，典狱长免疫，原型机保留真实睡眠且受伤醒来";
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ROGUE, Arena.SEED);
		h.gotoLevel(10, WardenBossLevel.class);
		h.world("开启二级无声步伐", () -> Dungeon.hero.talents.get(1).put(Talent.SILENT_STEPS, 2));
		h.setHeroHP(2000, 2000);
		ScrollOfLullaby scroll = h.give(new ScrollOfLullaby());
		WardenLab.startFight(h);
		h.checkFatal(h.get(() -> Dungeon.level.heroFOV[WardenLab.warden().pos]), "典狱长在卷轴作用视野内");
		h.useAndWait(scroll, Scroll.AC_READ);
		h.check(h.get(() -> WardenLab.warden().buff(Drowsy.class) == null), "典狱长不受催眠影响");
		h.check(h.get(() -> WardenLab.prototypes().stream().anyMatch(m -> m.buff(Drowsy.class) != null)),
				"视野内的原型机会受催眠影响");
		h.rest(6);
		h.check(h.get(() -> WardenLab.warden().buff(MagicalSleep.class) == null
				&& WardenLab.prototypes().stream().anyMatch(WardenPrototype::isWardenAlly)), "典狱长仍在激活原型机");
		WardenPrototype asleep = h.get(() -> WardenLab.prototypes().stream()
				.filter(m -> m.isWardenAlly() && m.buff(MagicalSleep.class) != null).findFirst().orElse(null));
		h.checkFatal(asleep != null, "被催眠后激活的原型机仍有魔法睡眠");
		int id = h.get(asleep::id);
		h.saveAndReload();
		WardenPrototype restored = h.get(() -> WardenLab.prototypes().stream().filter(m -> m.id() == id).findFirst().orElse(null));
		h.checkFatal(h.get(() -> restored != null && restored.buff(MagicalSleep.class) != null
				&& restored.paralysed > 0), "真实睡眠在读档后仍然有效");
		int health = h.get(() -> restored.HP + restored.shielding());
		h.world("命中原型机", () -> restored.damage(new DamageInfo(8, DamageType.PHYSICAL_NO_ARMOR, Dungeon.hero)));
		h.check(h.get(() -> restored.HP + restored.shielding() < health && restored.buff(MagicalSleep.class) == null
				&& restored.paralysed == 0 && restored.state != restored.SLEEPING), "受击立即醒来");
		h.rest(2);
		h.check(h.get(() -> restored.state == restored.HUNTING && restored.isTargeting(Dungeon.hero)),
				"两回合内重新追击盗贼");
	}
}
