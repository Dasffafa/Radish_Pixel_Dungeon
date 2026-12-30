package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.MetalPart;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.AlchemistsToolkit;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.GrenadierBombs;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.RegrowthBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModState;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModType;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;

import rpdtest.H;
import rpdtest.HarnessLogger;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class EngineerToolkit implements Scenario {
	public String describe() { return "工具箱支付工程师改装与炸弹费用，确认前重新检查状态和余额"; }

	private static boolean ready(Hero hero, MetalPart parts) {
		return ModState.installProblem(hero, hero.belongings.weapon, ModType.WEAPON_CONDUIT, parts) == null;
	}

	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		Hero hero = Dungeon.hero;
		MetalPart parts = h.give(new MetalPart());
		AlchemistsToolkit kit = h.give(new AlchemistsToolkit());
		Item weapon = hero.belongings.weapon;
		h.world("缺水晶", () -> {
			parts.quantity(12);
			Dungeon.energy = 0;
			Reflect.set(kit, "charge", 6);
			h.check(!ready(hero, parts), "背包里的工具箱不可用");
		});
		h.useAndWait(kit, EquipableItem.AC_EQUIP);
		h.world("检查工具箱", () -> {
			h.check(!ready(hero, parts), "没有完成预热");
			Reflect.set(kit, "warmUpDelay", 0f);
			kit.cursed = true;
			h.check(!ready(hero, parts), "诅咒不能绕过");
			kit.cursed = false;
			hero.heroClass = HeroClasses.WARRIOR;
			h.check(!ready(hero, parts), "非工程师仍按普通能量结算");
			hero.heroClass = HeroClasses.ENGINEER;
		});
		h.affect(hero, MagicImmune.class, 5f);
		h.check(!h.get(() -> ready(hero, parts)), "魔免时不消耗神器");
		h.detach(hero, MagicImmune.class);
		h.check(h.get(() -> ready(hero, parts)), "没有水晶也能用已预热的工具箱");
		h.world("零件不足", () -> {
			parts.quantity(4);
			h.check(!ModState.install(hero, weapon, ModType.WEAPON_CONDUIT, parts)
					&& kit.availableEnergy() == 6 && parts.quantity() == 4, "零件不足不消耗工具箱");
			parts.quantity(12);
		});
		h.use(parts, parts.defaultAction());
		EngineerWorkshop.chooseItem(h, weapon);
		h.screenshot("resources");
		EngineerWorkshop.chooseMod(h, ModType.WEAPON_CONDUIT);
		h.chooseOption(1);
		h.check(h.get(() -> parts.quantity() == 12 && kit.availableEnergy() == 6), "取消不扣费");
		float start = h.now();
		EngineerWorkshop.chooseMod(h, ModType.WEAPON_CONDUIT);
		h.world("确认时工具箱刚失效", () -> kit.cursed = true);
		h.chooseOption(0);
		h.check(h.now() == start && h.get(() -> parts.quantity() == 12 && kit.availableEnergy() == 6
				&& !ModState.has(weapon, ModType.WEAPON_CONDUIT)), "重新验证，不丢零件或回合");
		h.world("水晶和充能都够", () -> { kit.cursed = false; Dungeon.energy = 2; });
		EngineerWorkshop.chooseMod(h, ModType.WEAPON_CONDUIT);
		h.chooseOption(0);
		h.waitReady();
		h.check(h.now() == start + 1 && h.get(() -> parts.quantity() == 7 && Dungeon.energy == 2
				&& kit.availableEnergy() == 4 && ModState.has(weapon, ModType.WEAPON_CONDUIT)), "改装优先扣充能，耗时不变");
		h.world("爆破手", () -> hero.subClass = HeroSubClasses.GRENADIER);
		h.use(parts, parts.defaultAction());
		EngineerWorkshop.chooseItem(h, parts);
		h.chooseOption(0);
		h.waitReady();
		Bomb bomb = h.get(() -> hero.belongings.getItem(Bomb.class));
		h.require(bomb != null, "做出炸弹");
		h.check(h.get(() -> kit.availableEnergy() == 2 && Dungeon.energy == 2 && parts.quantity() == 4),
				"制造炸弹只用工具箱");
		PotionOfHealing potion = h.give(new PotionOfHealing());
		h.world("配方缺一点能量", () -> {
			Dungeon.energy = 0;
			h.check(!GrenadierBombs.enhance(hero, bomb, potion) && hero.belongings.contains(bomb)
					&& hero.belongings.contains(potion) && kit.availableEnergy() == 2, "不足时保留炸弹、材料和充能");
			Dungeon.energy = 1;
		});
		h.use(bomb, Bomb.AC_ENHANCE);
		EngineerWorkshop.chooseItem(h, potion);
		h.screenshot("enhance");
		h.chooseOption(0);
		h.waitReady();
		h.check(h.get(() -> kit.availableEnergy() == 0 && Dungeon.energy == 0
				&& hero.belongings.getItem(RegrowthBomb.class) != null), "炼制先付两点工具箱，水晶补差额");
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.belongings.getItem(AlchemistsToolkit.class).availableEnergy() == 0
				&& Dungeon.energy == 0 && Dungeon.hero.belongings.getItem(MetalPart.class).quantity() == 4
				&& Dungeon.hero.belongings.getItem(RegrowthBomb.class) != null), "读档不退费也不重复支付");
		Dagger other = h.give(new Dagger());
		h.world("只花零件的改装", () -> {
			Hero owner = Dungeon.hero;
			AlchemistsToolkit reloaded = owner.belongings.getItem(AlchemistsToolkit.class);
			Reflect.set(reloaded, "charge", 2);
			h.check(ModState.install(owner, other, ModType.SHARP_BLADE, owner.belongings.getItem(MetalPart.class))
					&& reloaded.availableEnergy() == 2 && Dungeon.energy == 0, "不花能量的改装不会消耗工具箱");
		});
		h.check(HarnessLogger.missingTextKeys().isEmpty(), "提示均已翻译 " + HarnessLogger.missingTextKeys());
	}
}
