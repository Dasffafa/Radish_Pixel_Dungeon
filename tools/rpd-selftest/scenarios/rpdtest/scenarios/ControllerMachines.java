package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Speed;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM201;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.DM175;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.TestArenaLevel;
import com.shatteredpixel.shatteredpixeldungeon.items.SimpleController;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong.Enthralled;
import com.shatteredpixel.shatteredpixeldungeon.levels.WardenBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUseItem;
import rpdtest.H;
import rpdtest.Scenario;

public class ControllerMachines implements Scenario {
	public String describe() { return "战后控制器的目标限制、固定耗时、转化奖励、跨层和冷却读档"; }

	private void reject(H h, SimpleController device, Mob mob, int cell, String reason) {
		if (mob != null) h.spawn(mob, cell);
		float start = h.now();
		float ready = h.get(() -> Statistics.controllerReadyAt);
		h.use(device, SimpleController.AC_CONTROL);
		h.tryTap(cell);
		h.check(h.now() == start && h.get(() -> Statistics.controllerReadyAt == ready
				&& (mob == null || mob.buff(Enthralled.class) == null)), reason + " 不耗时也不充能");
		if (mob != null) h.world("撤去靶子", () -> WardenLab.remove(mob));
	}

	public void run(H h) {
		WardenLab.enter(h);
		h.setHeroHP(2000, 2000);
		SimpleController before = h.give(new SimpleController());
		h.check(h.get(() -> Statistics.controllerReadyAt < 0), "新局未解锁");
		reject(h, before, new DM100(), WardenLab.c(6, 14), "战前普通机械");
		WardenLab.startFight(h);
		h.world("击败典狱长", () -> WardenLab.warden().die(Dungeon.hero));
		h.check(h.get(() -> ((WardenBossLevel) Dungeon.level).bossDead()
				&& Statistics.controllerReadyAt == 0), "战斗获胜才解锁");
		h.saveAndReload();
		h.gotoLevel(13, TestArenaLevel.class);
		SimpleController d = h.get(() -> Dungeon.hero.belongings.getItem(SimpleController.class));
		h.require(d != null && h.get(() -> d.desc().contains("500")), "带出监狱可查看新用途");
		int cell = Arena.c(13, 10);
		reject(h, d, null, cell, "空地");
		reject(h, d, new Skeleton(), cell, "无机骷髅");
		reject(h, d, new DwarfKing.DKGolem(), cell, "首领随从");
		reject(h, d, new DM100(), Arena.c(14, 10), "距离四格");
		DM100 hidden = new DM100();
		hidden.invisible = 1;
		reject(h, d, hidden, cell, "格子可见，机械隐形");
		DM100 friendly = new DM100();
		friendly.alignment = Char.Alignment.ALLY;
		reject(h, d, friendly, cell, "已有盟友");
		float start = h.now();
		h.use(d, SimpleController.AC_CONTROL);
		h.input("取消", GameScene::cancelCellSelector);
		h.check(h.now() == start && h.get(() -> Statistics.controllerReadyAt == 0), "取消不扣时");
		DM175 machine = h.spawn(new DM175(), cell);
		h.world("机械正准备攻击加速英雄", () -> {
			machine.aggro(Dungeon.hero);
			Buff.affect(Dungeon.hero, Speed.class, 10);
		});
		int id = h.get(machine::id);
		int kills = h.get(() -> Statistics.enemiesSlain);
		h.useOn(d, SimpleController.AC_CONTROL, cell);
		h.check(h.now() - start == 1, "加速时仍消耗一回合");
		h.check(h.get(() -> machine.alignment == Char.Alignment.ALLY && !machine.isTargeting(Dungeon.hero)
				&& machine.buff(Enthralled.class) != null && Statistics.enemiesSlain == kills + 1), "转为友军并结算一次");
		for (Languages language : new Languages[]{Languages.ENGLISH, Languages.CHINESE}) {
			h.world("检查控制器说明", () -> {
				Messages.setup(language);
				h.check(d.desc().contains("499") && !d.desc().contains("!!!") && !d.desc().contains("%"),
						"显示剩余回合 " + language);
				GameScene.show(new WndUseItem(null, d));
			});
			h.frames(6);
			h.screenshot("control-" + language);
			h.closeWindows();
		}
		h.saveAndReload();
		SimpleController loaded = h.get(() -> Dungeon.hero.belongings.getItem(SimpleController.class));
		h.world("重载友军", () -> {
			Mob ally = (Mob) Actor.findById(id);
			h.require(ally != null && ally.alignment == Char.Alignment.ALLY, "重载后仍为盟友");
			h.check(loaded.desc().contains("499"), "冷却重载不重置");
			ally.die(Dungeon.hero);
			h.check(Statistics.enemiesSlain == kills + 1, "盟友死亡不再结算击杀");
		});
		SimpleController spare = h.give(new SimpleController());
		h.use(spare, SimpleController.AC_CONTROL);
		h.check(h.get(() -> spare.desc().contains("499") && !spare.usesTargeting && !GameScene.cancelCellSelector()),
				"换一台不会绕过冷却，也不会进入快捷栏瞄准");
		h.world("推进至冷却还剩一回合", () -> Statistics.duration += 498);
		h.check(h.get(() -> loaded.desc().contains(Messages.get(loaded, "cooling", 1))), "最后一回合仍在冷却");
		h.rest(1);
		DM201 turret = h.spawn(new DM201(), Arena.c(12, 10));
		h.useOn(loaded, SimpleController.AC_CONTROL, turret.pos);
		h.check(h.get(() -> turret.alignment == Char.Alignment.ALLY && loaded.desc().contains("499")),
				"满五百回合时可再次接管固定炮台");
	}
}
