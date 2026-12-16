package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StormAttackArrow;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.Druid;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackHitEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.plants.Icecap;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class DruidNatureBond implements Scenario {
	private static int count;
	private static int hpAtFreeze;
	private static boolean stormFreeze;

	public static class TestIcecap extends Icecap {
		@Override
		public void activate(Char ch) {
			count++;
			hpAtFreeze = ch == null ? 0 : ch.HP;
			AttackBundle shot = AttackBundle.active();
			if (shot != null && shot.getPrimaryDamage() instanceof StormAttackArrow && shot.getPrimaryDealt() == 1) {
				stormFreeze = true;
			}
			super.activate(ch);
		}
	}

	public String describe() { return "自然连结触发冰冠花时，灵箭本身不应立即打破冻结"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		SpiritBow bow = h.give(new SpiritBow());
		Rat rat = Arena.dummy(h, Arena.c(13, 10));
		h.world("实射普通灵箭和额外灵箭", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.DRUID;
			Talent.initSubclassTalents(hero);
			hero.lvl = 20;
			rat.defenseSkill = 0;
			rat.HP = rat.HT = 10000;
			Class<?>[] original = Reflect.getStatic(SpiritBow.class, "harmfulPlants");
			Random.pushGenerator(276);
			try {
				// 固定植物种类，命中和触发概率仍走游戏流程。
				Reflect.setStatic(SpiritBow.class, "harmfulPlants", new Class<?>[]{TestIcecap.class});
				hero.talents.get(2).put(Talent.NATURE_BOND, 2);
				count = 0;
				for (int i = 0; i < 20; i++) hero.shoot(rat, bow.knockArrow());
				h.check(count == 0, "自然连结二级不触发植物");
				hero.talents.get(2).put(Talent.NATURE_BOND, 3);
				String[] cases = {"普通灵箭", "额外灵箭", "雷云内的灵箭"};
				for (int index = 0; index < cases.length; index++) {
					String arrow = cases[index];
					if (index == 2) {
						Druid.ThunderField field = Buff.affect(hero, Druid.ThunderField.class);
						field.cell = rat.pos;
						field.depth = Dungeon.depth;
						field.branch = Dungeon.branchId;
						field.turns = 10;
						Reflect.set(field, "remainingBolts", 100);
					}
					int before = rat.HP;
					count = 0;
					for (int i = 0; count == 0 && i < 100; i++) {
						before = rat.HP;
						hero.shoot(rat, index == 1 ? bow.altknockArrow() : bow.knockArrow());
					}
					h.require(count == 1 && rat.HP < before, arrow + "命中并触发一次冰冠花");
					if (index == 2) h.check(before - rat.HP > 36, "冻结前还结算了雷云的 36 点伤害");
					h.check(hpAtFreeze == rat.HP && rat.buff(Frost.class) != null,
							arrow + "先扣血再冻结，命中前/冻结时/命中后 " + before + "/" + hpAtFreeze + "/" + rat.HP);
					rat.damage(DamageInfo.trueDamage(1, hero));
					h.check(rat.buff(Frost.class) == null, "后续独立伤害仍可解除冻结");
				}
				Buff.detach(hero, Druid.ThunderField.class);
				hero.talents.get(0).put(Talent.STORM_ATTACK, 1);
				stormFreeze = false;
				for (int i = 0; !stormFreeze && i < 100; i++) hero.shoot(rat, bow.knockArrow());
				h.check(stormFreeze && rat.buff(Frost.class) != null, "疾风骤雨追加箭扣除 1 点血后才冻结");
				hero.talents.get(0).put(Talent.STORM_ATTACK, 0);
				rat.HP = 1;
				count = 0;
				hero.shoot(rat, bow.knockArrow());
				h.require(!rat.isAlive(), "一血目标被灵箭击杀");
				// 若击杀那一箭没有抽中植物，按相同的击杀后状态验证空目标分支。
				AttackHitEvent kill = new AttackHitEvent(hero, rat, 1, DamageInfo.trueDamage(1, hero), bow.knockArrow(), null, null);
				for (int i = 0; count == 0 && i < 100; i++) Druid.onSpiritBowHit(kill);
				h.check(count == 1 && hpAtFreeze == 0, "击杀仍可在原地触发范围植物，单体目标为空");
			} finally {
				Reflect.setStatic(SpiritBow.class, "harmfulPlants", original);
				Random.popGenerator();
			}
		});
	}
}
