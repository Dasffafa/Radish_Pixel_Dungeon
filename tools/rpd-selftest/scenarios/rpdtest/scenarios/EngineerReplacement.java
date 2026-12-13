package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.MetalPart;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModState;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModType;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import rpdtest.Reflect;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerReplacement implements Scenario {

	@Override
	public String describe() {
		return "满槽改装覆盖、两槽选择、余额变化与熔核互斥";
	}

	private static void offer(H h, MetalPart parts, Item target, ModType type) {
		h.use(parts, parts.defaultAction());
		EngineerWorkshop.chooseItem(h, target);
		EngineerWorkshop.chooseMod(h, type);
		WndOptions options = h.findWindow(WndOptions.class);
		h.checkFatal(h.get(() -> Reflect.<Boolean>call(options, "enabled", new Class<?>[]{int.class}, 0)),
				"可确认改装 " + type.title());
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		Hero hero = h.get(() -> Dungeon.hero);
		Item weapon = h.get(() -> hero.belongings.weapon);
		MetalPart parts = h.give(new MetalPart());
		WandOfMagicMissile wand = h.give(new WandOfMagicMissile());
		h.world("单槽准备", () -> {
			parts.quantity(60);
			Dungeon.energy = 30;
			h.check(hero.belongings.getItem(VelvetPouch.class).items.contains(parts) && parts.value() == 600,
					"零件进绒布袋且每个售价十金币");
			h.check(ModState.install(hero, weapon, ModType.SHARP_BLADE, parts), "先装锐化刀片");
			hero.talents.get(2).put(Talent.PART_RECYCLING, 3);
		});
		float time = h.now();
		offer(h, parts, weapon, ModType.WEAPON_CONDUIT);
		h.screenshot("replace-one");
		h.chooseOption(1);
		h.closeWindows();
		h.check(h.now() == time && h.get(() -> ModState.has(weapon, ModType.SHARP_BLADE)
				&& parts.quantity() == 58 && Dungeon.energy == 30), "取消后完整保留原部件、材料与回合");
		offer(h, parts, weapon, ModType.WEAPON_CONDUIT);
		h.world("确认之前余额变化", () -> Dungeon.energy = 0);
		h.chooseOption(0);
		h.closeWindows();
		h.check(h.now() == time && h.get(() -> parts.quantity() == 58
				&& ModState.has(weapon, ModType.SHARP_BLADE)), "余额不足不会先拆旧部件");
		h.world("补充能量", () -> Dungeon.energy = 30);
		offer(h, parts, weapon, ModType.WEAPON_CONDUIT);
		h.chooseOption(0);
		h.waitReady();
		h.check(h.now() == time + 1 && h.get(() -> ModState.has(weapon, ModType.WEAPON_CONDUIT)
				&& ModState.of(weapon).size() == 1 && parts.quantity() == 53 && Dungeon.energy == 28),
				"单槽覆盖耗一回合，按新部件收费且不触发自然损毁回收");
		h.world("工匠双槽", () -> {
			hero.subClass = HeroSubClasses.CRAFTSMAN;
			hero.talents.get(2).put(Talent.MULTI_MODIFY, 3);
			ModState.find(weapon, ModType.WEAPON_CONDUIT).left = 12;
			h.check(ModState.install(hero, weapon, ModType.LONG_HANDLE, parts), "有空位先填空位");
		});
		offer(h, parts, weapon, ModType.SPELL_MODULE);
		h.screenshot("replace-two");
		h.chooseOption(1);
		h.waitReady();
		h.check(h.get(() -> ModState.has(weapon, ModType.SPELL_MODULE) && !ModState.has(weapon, ModType.LONG_HANDLE)
				&& ModState.find(weapon, ModType.WEAPON_CONDUIT).left == 12
				&& parts.quantity() == 42 && Dungeon.energy == 25), "只替换选定的第二槽，保留第一槽原耐久");
		h.world("安装两种法杖部件", () -> {
			h.check(ModState.install(hero, wand, ModType.STATIC, parts)
					&& ModState.install(hero, wand, ModType.PRISM, parts), "安装静电与棱镜");
		});
		offer(h, parts, wand, ModType.FUSION_CORE);
		h.screenshot("replace-fusion");
		h.chooseOption(0);
		h.waitReady();
		h.check(h.get(() -> ModState.of(wand).size() == 1 && ModState.has(wand, ModType.FUSION_CORE)
				&& parts.quantity() == 22 && Dungeon.energy == 16), "熔核独占法杖，替换前两个部件且没有回收");
		h.saveAndReload();
		h.check(h.get(() -> ModState.has(Dungeon.hero.belongings.getItem(WandOfMagicMissile.class), ModType.FUSION_CORE)
				&& ModState.find(Dungeon.hero.belongings.weapon, ModType.WEAPON_CONDUIT).left == 12
				&& ModState.has(Dungeon.hero.belongings.weapon, ModType.SPELL_MODULE)), "覆盖结果读档保留");
	}
}
