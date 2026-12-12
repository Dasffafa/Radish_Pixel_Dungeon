package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PhysicalEmpower;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.ForceField;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.SummoningBeacon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerRules;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.EngineerArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModState;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModType;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerAbilities implements Scenario {
	@Override
	public String describe() {
		return "工程师皇冠继承改装，力场物理减伤、余效、刷新、读档与召唤信标落点";
	}

	private static void hit(Hero hero, Rat enemy, DamageType type) {
		hero.damage(new DamageInfo(40, type, enemy));
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		KingsCrown crown = h.give(new KingsCrown());
		h.world("准备工程师护甲", () -> {
			Hero hero = Dungeon.hero;
			hero.HT = hero.HP = 500;
			ModState.ensure(hero.belongings.armor).add(ModType.REINFORCE, 25, 5, false).left = 14;
		});
		h.input("选择力场装甲", () -> crown.upgradeArmor(Dungeon.hero, Dungeon.hero.belongings.armor, new ForceField()));
		h.waitReady();
		ClassArmor armor = h.get(() -> (ClassArmor) Dungeon.hero.belongings.armor);
		h.checkFatal(h.get(() -> armor instanceof EngineerArmor && ModState.find(armor, ModType.REINFORCE).left == 14),
				"皇冠生成工程师护甲并保留实际耐久");
		h.world("充能和天赋", () -> {
			armor.tier = 0;
			armor.charge = 100;
			Dungeon.hero.talents.get(3).put(Talent.MOMENTUM_TRANSFORM, 2);
		});
		h.useAndWait(armor, armor.defaultAction());
		Rat rat = h.spawn(new Rat(), h.heroPos() + 1);
		h.affect(rat, Paralysis.class, 100);
		Hero hero = h.get(() -> Dungeon.hero);
		h.check(h.get(() -> hero.buff(ForceField.Field.class) != null && armor.charge < 100), "力场激活并扣能量");
		h.world("固定物理攻击", () -> hit(hero, rat, DamageType.PHYSICAL));
		h.note(h.get(() -> "受击后生命 " + hero.HP));
		h.check(h.get(() -> hero.HP >= 465 && hero.HP <= 475 && hero.buff(PhysicalEmpower.class) != null),
				"实际吸收五至十五点物理伤害并转为增伤");
		int hp = h.get(() -> hero.HP);
		h.world("对照魔法攻击", () -> hit(hero, rat, DamageType.MAGICAL));
		h.check(h.get(() -> hero.HP == hp - 40), "魔法伤害不享受力场");
		h.rest(16);
		h.check(h.get(() -> hero.buff(ForceField.Field.class) != null), "到期保留一次减伤");
		h.saveAndReload();
		Hero restored = h.get(() -> Dungeon.hero);
		Rat nearby = h.get(() -> (Rat) Dungeon.level.findMob(restored.pos + 1));
		h.checkFatal(nearby != null, "读档后找回相邻目标");
		h.world("余效挡住最后一击", () -> hit(restored, nearby, DamageType.PHYSICAL));
		h.check(h.get(() -> restored.buff(ForceField.Field.class) == null
				&& nearby.buff(Blindness.class) != null && nearby.buff(Vertigo.class) != null),
				"余效读档后消散并使近敌失明眩晕");
		ClassArmor reloaded = h.get(() -> (ClassArmor) restored.belongings.armor);
		h.world("恢复充能", () -> reloaded.charge = 100);
		h.useAndWait(reloaded, reloaded.defaultAction());
		h.rest(16);
		h.world("余效时再次开启", () -> reloaded.charge = 100);
		h.useAndWait(reloaded, reloaded.defaultAction());
		h.world("再次物理命中", () -> hit(restored, nearby, DamageType.PHYSICAL));
		h.check(h.get(() -> restored.buff(ForceField.Field.class) != null
				&& restored.buff(ForceField.Field.class).cooldown() > 0
				&& restored.buff(ForceField.Field.class).cooldown() <= 15), "余效期间重开能正确刷新计时");
		h.world("召唤信标", () -> {
			restored.armorAbility = new SummoningBeacon();
			reloaded.charge = 100;
		});
		h.useAndWait(reloaded, reloaded.defaultAction());
		h.check(h.get(() -> Dungeon.level.mobs.stream().filter(m -> EngineerRules.isMechanical(m)
				&& m.buff(ScrollOfSirensSong.Enthralled.class) != null).map(m -> m.pos).distinct().count() == 2),
				"基础信标生成两名互不重叠的沉沦机械");
	}
}
