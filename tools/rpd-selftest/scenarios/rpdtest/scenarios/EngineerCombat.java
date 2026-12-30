package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.MetalPart;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModState;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModType;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class EngineerCombat implements Scenario {
	@Override
	public String describe() {
		return "武器与护甲改装在真实命中、闪避、伤害结算中的倍率、损耗与回收";
	}

	public static class Dummy extends Rat {
		@Override
		public int drRoll() {
			return 0;
		}
	}

	private static ModState.Entry add(Item item, ModType type) {
		return ModState.ensure(item).add(type, type.life, type.parts, type.energy > 0);
	}

	private static boolean close(float a, float b) {
		return Math.abs(a - b) < 0.0001f;
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		Hero hero = h.get(() -> Dungeon.hero);
		Rat rat = h.spawn(new Dummy(), h.heroPos() + 1);
		Weapon sword = new Shortsword();
		Armor armor = h.get(hero.belongings::armor);
		h.world("固定攻击者与防御者", () -> {
			hero.STR = 30;
			hero.HP = hero.HT = rat.HP = rat.HT = 1000;
			hero.belongings.weapon.onLoss(hero);
			hero.belongings.weapon = sword;
			sword.identify();
			sword.activate(hero);
		});
		int req = h.get(sword::STRReq);
		float accuracy = h.get(() -> sword.accuracyFactor(hero, rat));
		float delay = h.get(() -> sword.delayFactor(hero));
		h.world("气动与术战", () -> {
			add(sword, ModType.PNEUMATIC_MODULE);
			add(sword, ModType.SPELL_MODULE);
		});
		h.check(h.get(() -> sword.STRReq() == req + 1 && close(sword.delayFactor(hero), delay * 0.625f * 1.5f)
				&& close(sword.accuracyFactor(hero, rat), accuracy * 1.25f)), "双模块力量、延迟、精准相乘");
		h.check(h.get(() -> ModState.find(sword, ModType.SPELL_MODULE).left == 25), "预览不会损耗");
		h.world("固定基础伤害 20 的一次攻击", () -> hero.attack(rat, 0f, 20f, Float.POSITIVE_INFINITY));
		h.note(h.get(() -> "术战命中后生命 " + rat.HP));
		h.check(h.get(() -> rat.HP == 970 && ModState.find(sword, ModType.SPELL_MODULE).left == 24
				&& ModState.find(sword, ModType.PNEUMATIC_MODULE).left == 24), "追加一段 50% 魔法伤害且每部件只消耗一次");
		h.world("导能与长柄", () -> {
			sword.mods.clear();
			add(sword, ModType.WEAPON_CONDUIT).left = 1;
			add(sword, ModType.LONG_HANDLE);
			hero.talents.get(2).put(Talent.PART_RECYCLING, 3);
			hero.talents.get(3).put(Talent.ULTIMATE_DESIGN, 2);
		});
		h.check(h.get(() -> close(ModEffects.weaponPower(hero), 2f) && close(ModEffects.glyphPower(hero), 1f)
				&& sword.reachFactor(hero) == 2 && close(sword.accuracyFactor(hero, rat), 1.25f * accuracy)),
				"武器导能不污染护甲，长柄和终极设计正确");
		int energy = h.get(() -> Dungeon.energy);
		h.world("用尽导能", () -> hero.attack(rat, 0f, 1f, Float.POSITIVE_INFINITY));
		h.check(h.get(() -> !ModState.has(sword, ModType.WEAPON_CONDUIT)
				&& ModState.find(sword, ModType.LONG_HANDLE).left == 15
				&& Dungeon.energy == energy + 1 && hero.belongings.getItem(MetalPart.class).quantity() == 2),
				"贴身命中不损耗长柄，耗尽导能回收两零件和一点能量");
		h.world("触发锐化刀片", () -> {
			ModState.Entry blade = add(sword, ModType.SHARP_BLADE);
			Random.pushGenerator(37);
			try {
				for (int i = 0; i < 24 && blade.left == 10; i++) hero.attack(rat, 0f, 12f, Float.POSITIVE_INFINITY);
			} finally {
				Random.popGenerator();
			}
		});
		h.check(h.get(() -> rat.buff(Bleeding.class) != null && close(rat.buff(Bleeding.class).level(), 3)
				&& ModState.find(sword, ModType.SHARP_BLADE).left == 9), "刀片仅在触发时掉耐久并造成四分之一流血");
		int armorReq = h.get(armor::STRReq), min = h.get(() -> armor.DRMin(0)), max = h.get(() -> armor.DRMax(0));
		h.world("加固及外骨骼", () -> {
			add(armor, ModType.REINFORCE);
			add(armor, ModType.EXOSKELETON);
		});
		h.check(h.get(() -> armor.STRReq() == armorReq - 1 && hero.STR() == 31
				&& close(armor.speedFactor(hero, 1f), 1.25f * 1.15f)
				&& armor.DRMin(0) == Math.round((min + max) * 0.5f)), "加固、外骨骼与终极设计速度");
		h.world("护甲受击", () -> rat.attack(hero, 0f, 5f, Float.POSITIVE_INFINITY));
		h.check(h.get(() -> ModState.find(armor, ModType.REINFORCE).left == 24
				&& ModState.find(armor, ModType.EXOSKELETON).left == 29), "两种受击改装各损耗一次");
		h.world("敌法导能与偏转", () -> {
			armor.mods.clear();
			armor.inscribe(new AntiMagic());
			add(armor, ModType.ARMOR_CONDUIT);
			add(armor, ModType.DEFLECTOR);
			hero.talents.get(1).put(Talent.FAVORITE_WORK, 2);
			rat.attack(hero, 0f, 5f, Float.POSITIVE_INFINITY);
		});
		h.check(h.get(() -> close(armor.evasionFactor(hero, 10), 18.75f) && close(ModEffects.glyphPower(hero), 2f)
				&& ModState.find(armor, ModType.ARMOR_CONDUIT).left == 15
				&& ModState.find(armor, ModType.DEFLECTOR).left == 15), "闪避加成叠乘，普通受击不会损耗敌法导能或偏转");
		h.world("闪避并受到魔法伤害", () -> {
			rat.attack(hero, 0f, 5f, 0f);
			hero.damage(new DamageInfo(20, DamageType.MAGICAL, rat, null, rat));
		});
		h.check(h.get(() -> ModState.find(armor, ModType.DEFLECTOR).left == 14
				&& ModState.find(armor, ModType.ARMOR_CONDUIT).left == 14), "偏转与敌法导能各自只扣一次");
		int hp = h.get(() -> rat.HP);
		h.world("爆反装甲", () -> {
			armor.mods.clear();
			add(armor, ModType.REACTIVE_ARMOR);
			rat.attack(hero, 0f, 2f, Float.POSITIVE_INFINITY);
		});
		h.check(h.get(() -> ModState.of(armor) == null && rat.HP == hp - 2 * armor.tier), "爆反装甲一次性触发并伤及近邻");
	}
}
