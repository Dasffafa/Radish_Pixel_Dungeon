package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hex;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerTalents;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.PulseWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TrapHack;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.BitmapText;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class EngineerPulse implements Scenario {
	@Override
	public String describe() {
		return "骇客脉冲范围、充能上限、增益与读档，增效修复的确认、取消和结算";
	}

	private static PulseWand kit() {
		return Dungeon.hero.belongings.getItem(PulseWand.class);
	}

	private static String quickslotText() {
		QuickSlotButton[] buttons = Reflect.getStatic(QuickSlotButton.class, "instance");
		QuickSlotButton button = buttons[Dungeon.quickslot.getSlot(kit())];
		BitmapText status = Reflect.get(Reflect.get(button, "slot"), "status");
		return status.text();
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		int cell = h.heroPos() + 4;
		int width = h.get(() -> Dungeon.level.width());
		h.world("骇客天赋", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.HACKER;
			Talent.initSubclassTalents(hero);
			hero.talents.get(0).put(Talent.PULSE_ENERGY, 2);
			hero.talents.get(1).put(Talent.STRONG_PULSE, 2);
			hero.talents.get(2).put(Talent.BACKFIRE, 3);
			hero.talents.get(2).put(Talent.ELECTRONIC_REPAIR, 3);
			hero.talents.get(2).put(Talent.COORDINATED_ACTION, 3);
			for (int i = 0; i < 2; i++) hero.upgradeTalent(Talent.WAND_ENGINEERING);
			if (Dungeon.quickslot.getSlot(kit()) < 0) Dungeon.quickslot.setSlot(1, kit());
			kit().curCharges = 0;
			kit().partialCharge = 0;
			Wand.updateQuickslot();
			Dungeon.energy = 6;
		});
		h.frames(4);
		h.require(h.get(() -> "0/1".equals(quickslotText())), "空杖在杖构工学 +2 时显示 0/1");
		h.input("杖构工学升至 +3", () -> Dungeon.hero.upgradeTalent(Talent.WAND_ENGINEERING));
		h.frames(4);
		h.check(h.get(() -> kit().maxCharges == 2 && kit().curCharges == 0 && kit().partialCharge == 0),
				"杖构工学 +3 提升上限但不补充能");
		h.check(h.get(() -> "0/2".equals(quickslotText())), "不走回合，空杖快捷栏立即显示 0/2");
		h.world("补满充能再存档", () -> kit().curCharges = kit().maxCharges);
		h.saveAndReload();
		h.note(h.get(() -> "恢复充能 " + kit().curCharges + "/" + kit().maxCharges));
		h.check(h.get(() -> kit().curCharges == 2 && kit().maxCharges == 2), "读档保留容量与充能");
		Rat rat = h.spawn(new Rat(), cell + width - 1);
		h.world("布置九宫格", () -> {
			Dungeon.hero.talents.get(3).put(Talent.DARK_MAGIC, 1);
			for (int point : new int[]{cell + 1, cell - width, cell + 2}) {
				Level.set(point, Terrain.SECRET_TRAP);
				Dungeon.level.setTrap(new AlarmTrap(), point);
			}
		});
		PulseWand kit = h.get(EngineerPulse::kit);
		h.useOn(kit, Wand.AC_ZAP, cell);
		h.check(h.get(() -> TrapHack.isHacked(Dungeon.level.traps.get(cell + 1))
				&& TrapHack.isHacked(Dungeon.level.traps.get(cell - width))
				&& !TrapHack.isHacked(Dungeon.level.traps.get(cell + 2))), "骇入九宫格内的隐形陷阱，不波及范围外");
		h.check(h.get(() -> rat.buff(Paralysis.class) != null && rat.buff(Hex.class) != null
				&& rat.buff(Weakness.class) != null && rat.buff(Vulnerable.class) != null
				&& rat.buff(EngineerTalents.Coordinated.class) != null), "边角敌人获得脉冲、幻惑、虚弱、易伤与协同标记");
		h.note(h.get(() -> "施法后充能 " + kit.curCharges + "+" + kit.partialCharge + "，护盾 " + Dungeon.hero.shielding()));
		h.check(h.get(() -> kit.curCharges == 1 && kit.partialCharge >= 0.15f && Dungeon.hero.shielding() > 0),
				"一次消耗一充能，命中返还部分充能并给予护盾");
		h.world("放置可修复陷阱", () -> {
			Level.set(cell, Terrain.INACTIVE_TRAP);
			Dungeon.level.setTrap(new AlarmTrap().reveal(), cell).active = false;
		});
		for (int option : new int[]{1, 0}) {
			h.world("补充脉冲法杖", () -> kit.curCharges = 2);
			h.useOn(kit, Wand.AC_ZAP, cell);
			h.checkFatal(h.findWindow(WndOptions.class) != null, "显示修复选项");
			h.chooseOption(option);
			h.waitReady();
			Trap trap = h.get(() -> Dungeon.level.traps.get(cell));
			if (option == 1) {
				h.check(h.get(() -> Dungeon.energy == 6 && !trap.active), "取消时不扣能量且陷阱仍失效");
			} else {
				h.check(h.get(() -> Dungeon.energy == 3 && TrapHack.isHacked(trap)
						&& Dungeon.level.map[cell] == Terrain.TRAP), "确定后仅支付一次并重新骇入");
			}
		}
		h.world("敌人踩中已骇入的陷阱", () -> {
			rat.pos = cell;
			rat.sprite.place(cell);
			rat.buff(EngineerTalents.Coordinated.class).detach();
			Dungeon.level.occupyCell(rat);
		});
		h.check(h.get(() -> !Dungeon.level.traps.get(cell).active
				&& rat.buff(EngineerTalents.Coordinated.class) != null), "敌人踩中仍触发并获协同标记");
	}
}
