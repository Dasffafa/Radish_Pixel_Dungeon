package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.MetalPart;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModState;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModType;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.PulseWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import rpdtest.H;
import rpdtest.Scenario;

public class EngineerMods implements Scenario {
	@Override
	public String describe() {
		return "装备改装的费用、槽位、保护、工匠专属与耐久的存取和维修";
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		Hero hero = h.get(() -> Dungeon.hero);
		Item weapon = h.get(() -> hero.belongings.weapon());
		Armor armor = h.get(() -> hero.belongings.armor());
		PulseWand kit = h.get(() -> hero.belongings.getItem(PulseWand.class));
		MetalPart parts = h.give(new MetalPart());
		WandOfMagicMissile wand = h.give(new WandOfMagicMissile());
		h.check(h.get(() -> !ModState.install(hero, weapon, ModType.LONG_HANDLE, parts)
				&& ModState.of(weapon) == null && parts.quantity() == 1), "零件短缺不扣款");
		h.world("材料到位", () -> parts.quantity(50));
		h.check(h.get(() -> !ModState.install(hero, weapon, ModType.WEAPON_CONDUIT, parts)
				&& parts.quantity() == 50), "能量短缺不扣款");
		h.world("炼金能量", () -> Dungeon.energy = 50);
		h.check(h.get(() -> !ModState.install(hero, weapon, ModType.PNEUMATIC_MODULE, parts)
				&& !ModState.install(hero, kit, ModType.STATIC, parts)
				&& !ModState.install(hero, wand, ModType.REINFORCE, parts)
				&& parts.quantity() == 50 && Dungeon.energy == 50), "限制工匠专属、脉冲法杖与错误部位");
		h.world("工匠天赋", () -> {
			hero.subClass = HeroSubClasses.CRAFTSMAN;
			Talent.initSubclassTalents(hero);
			hero.talents.get(2).put(Talent.DURABLE_MODIFIES, 3);
			hero.talents.get(3).put(Talent.ULTIMATE_DESIGN, 4);
			hero.talents.get(1).put(Talent.STRONG_PULSE, 2);
		});
		h.check(h.get(() -> ModState.install(hero, weapon, ModType.WEAPON_CONDUIT, parts)
				&& parts.quantity() == 45 && Dungeon.energy == 48
				&& ModState.find(weapon, ModType.WEAPON_CONDUIT).max == 38
				&& hero.buff(Adrenaline.class) != null && hero.buff(Bless.class) != null),
				"安装准确扣款，耐久与终极设计生效");
		h.check(h.get(() -> !ModState.install(hero, weapon, ModType.LONG_HANDLE, parts)
				&& !ModState.install(hero, weapon, ModType.WEAPON_CONDUIT, parts)
				&& parts.quantity() == 45 && Dungeon.energy == 48), "未指定覆盖目标及重复安装无消耗");
		h.world("多重改造", () -> hero.talents.get(2).put(Talent.MULTI_MODIFY, 3));
		h.check(h.get(() -> ModState.install(hero, weapon, ModType.LONG_HANDLE, parts)
				&& ModState.install(hero, armor, ModType.REINFORCE, parts)
				&& ModState.install(hero, armor, ModType.EXOSKELETON, parts)
				&& !ModState.install(hero, weapon, ModType.SHARP_BLADE, parts)), "武器与护甲分别允许两种部件");
		h.check(h.get(() -> !ModState.install(hero, kit, ModType.FUSION_CORE, parts)
				&& ModState.install(hero, kit, ModType.STATIC, parts)
				&& ModState.install(hero, wand, ModType.FUSION_CORE, parts)
				&& !ModState.install(hero, wand, ModType.FINCH_THROAT, parts)), "脉冲法杖解锁常规改装，熔核互斥");
		h.check(h.get(() -> weapon.info().contains("38/38") && armor.info().contains("45/45")
				&& wand.info().contains("23/23")), "装备均显示当前耐久");
		h.saveAndReload();
		Hero restored = h.get(() -> Dungeon.hero);
		Item restoredWeapon = h.get(() -> restored.belongings.weapon());
		MetalPart restoredParts = h.get(() -> restored.belongings.getItem(MetalPart.class));
		h.checkFatal(h.get(() -> ModState.of(restoredWeapon).size() == 2
				&& ModState.find(restoredWeapon, ModType.WEAPON_CONDUIT).left == 38
				&& ModState.of(restored.belongings.armor()).size() == 2
				&& ModState.has(restored.belongings.getItem(WandOfMagicMissile.class), ModType.FUSION_CORE)),
				"存取档保留各个装备的部件");
		int before = h.get(restoredParts::quantity);
		ModState.Entry worn = h.get(() -> ModState.find(restoredWeapon, ModType.LONG_HANDLE));
		h.world("设置待修复部件", () -> {
			restored.talents.get(3).put(Talent.INSTANT_REPAIR, 3);
			worn.left -= 5;
		});
		h.rest(1);
		h.check(h.get(() -> worn.left == worn.max - 1 && worn.partsSpent == 4
				&& restoredParts.quantity() == before - 1), "等待消耗一零件修复四点并记录总投入");
		h.rest(1);
		h.check(h.get(() -> worn.left == worn.max - 1 && restoredParts.quantity() == before - 1),
				"不足一次修理量时不浪费零件");
		h.world("只够最后一次制作", () -> restoredParts.quantity(5));
		PulseWand restoredKit = h.get(() -> restored.belongings.getItem(PulseWand.class));
		h.check(h.get(() -> ModState.install(restored, restoredKit, ModType.FINCH_THROAT, restoredParts)
				&& !restored.belongings.contains(restoredParts)
				&& !ModState.install(restored, restoredKit, ModType.PRISM, restoredParts)), "耗尽零件从背包移除，旧引用不能重复制作");
	}
}
