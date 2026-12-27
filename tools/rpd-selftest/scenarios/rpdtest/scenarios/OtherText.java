package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.VaultFlameTraps;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Fury;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.moonlight.FatedDraw;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deminion;
import com.shatteredpixel.shatteredpixeldungeon.custom.messages.M;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.LevelTeleporter;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Turtleir;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfKing;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MossExitRoomInMain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoBuff;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.EnchantmentText.readable;

public class OtherText implements Scenario {

	public String describe() { return "按实际调用检查状态、充能、单向门、饰品和选层提示"; }

	private void check(H h, Languages language) {
		Messages.setup(language);
		boolean zh = language == Languages.CHINESE;
		Deminion.Sigil sigil = new Deminion.Sigil();
		sigil.extendDuration(6);
		String mark = sigil.journalDesc();
		h.check(readable(mark, zh) && mark.contains(zh ? "脖子背后" : "back of your neck")
				&& !mark.matches("(?s).*[0-9%].*") && !mark.contains(zh ? "火晶花" : "fire crystal"),
				language + " 烙印保留原稿，不列出联动");
		h.check(sigil.desc().startsWith(mark + "\n\n") && sigil.desc().contains(sigil.iconTextDisplay())
				&& !sigil.desc().contains("%"), language + " 战斗中烙印另起一段显示倒计时");
		h.check(readable(new Fury().desc(), zh) && new Fury().desc().contains("50%"), language + " 愤怒");
		h.check(readable(Talent.GATHER.desc(), zh) && Talent.GATHER.desc().contains("75%"), language + " 聚集");
		h.check(readable(new Talent.HIGHGRSS_SPEED().desc(), zh), language + " 高草加速");
		h.check(readable(Combo.ComboMove.CRUSH.desc(3, false), zh)
				&& readable(Combo.ComboMove.FURY.desc(3, false), zh), language + " 连击保留必要的百分号转义");
		String swap = Messages.get(Talent.class, "weapon_master_activated", 4, 3);
		h.check(readable(swap, zh) && swap.contains("4") && swap.contains("3")
				&& swap.contains(zh ? "极速" : "haste"), language + " 换武器显示连击数和极速时长");
		FatedDraw.FatedDrawTracker draw = new FatedDraw.FatedDrawTracker();
		draw.remainingChecks = 3;
		h.check(readable(draw.desc(), zh) && draw.desc().contains("3"), language + " 注定一抽次数");
		CloakOfShadows.cloakStealth cloak = new CloakOfShadows().new cloakStealth();
		Reflect.set(cloak, "turnsToCost", 3);
		h.check(readable(cloak.desc(), zh) && cloak.desc().contains("3"), language + " 斗篷充能");
		TimekeepersHourglass.timeFreeze freeze = new TimekeepersHourglass().new timeFreeze();
		Reflect.set(freeze, "turnsToCost", 1.5f);
		h.check(readable(freeze.desc(), zh) && freeze.desc().contains("1.5"), language + " 沙漏充能");
		Turtleir.Mass_Energy pressure = new Turtleir().new Mass_Energy();
		pressure.add(12);
		h.check(readable(pressure.desc(), zh) && pressure.desc().contains(pressure.iconTextDisplay())
				&& pressure.desc().contains("15%"), language + " 重压上限与图标一致");
		String stats = new RingOfKing().statsInfo();
		h.check(readable(stats, zh) && !stats.contains("%"), language + " 国王之戒以等级和力量点数计");
		MossExitRoomInMain.OneWayPortalVisual gate = new MossExitRoomInMain.OneWayPortalVisual();
		h.check(readable(gate.name(0, 0), zh) && readable(gate.desc(0, 0), zh), language + " 单向门可调查");
		h.check(readable(new VaultFlameTraps().tileDesc(), zh), language + " 宝库地火");
		String range = M.L(LevelTeleporter.class, "interlevel_teleport_input_body", 1, 26);
		h.check(readable(range, zh) && range.contains("1") && range.contains("26"), language + " 传送器上限");
		for (Trinket trinket : new Trinket[]{new DimensionalSundial(), new ExoticCrystals(), new EyeOfNewt(),
				new MimicTooth(), new MossyClump(), new ParchmentScrap(), new PetrifiedSeed(), new RatSkull(),
				new ThirteenLeafClover(), new TrapMechanism(), new WondrousResin()}) {
			for (int i = 0; i < 2; i++) {
				trinket.levelKnown = trinket.cursedKnown = i == 1;
				String info = trinket.info();
				String numbers = trinket.statsDesc();
				h.check(readable(info, zh) && !info.matches("(?s).*%[0-9]+\\$[dfs].*") && !numbers.isEmpty()
						&& info.contains(numbers) && info.indexOf(numbers) == info.lastIndexOf(numbers),
						language + " " + trinket.getClass().getSimpleName() + (i == 0 ? " 鉴定前" : " 鉴定后"));
			}
		}
		if (zh) GameScene.show(new WndInfoBuff(sigil));
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.WARRIOR);
		h.world("核查实际渲染内容", () -> {
			check(h, Languages.ENGLISH);
			check(h, Languages.CHINESE);
		});
		h.frames(24);
		h.screenshot("sigil");
		h.closeInfoWindows();
	}
}
