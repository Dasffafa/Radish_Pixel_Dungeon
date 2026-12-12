package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.Detonator.DetonationMob;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.Detonator;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerDevice implements Scenario {
	@Override
	public String describe() {
		return "定向爆破的落点、拆除退款、重新布置、手动启动和分轮结算";
	}

	private static void select(H h, ClassArmor armor, int target) {
		h.use(armor, armor.defaultAction());
		h.input("选择目标", () -> GameScene.handleCell(target));
		h.waitReady();
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		KingsCrown crown = h.give(new KingsCrown());
		Hero hero = h.get(() -> Dungeon.hero);
		h.input("选择定向爆破", () -> crown.upgradeArmor(hero, hero.belongings.armor, new Detonator()));
		h.waitReady();
		ClassArmor armor = h.get(() -> (ClassArmor) hero.belongings.armor);
		int pos = h.heroPos();
		h.world("调整充能", () -> {
			armor.charge = 100;
			hero.HP = hero.HT = 500;
		});
		select(h, armor, pos + 1);
		h.checkFatal(h.get(() -> Dungeon.level.findMob(pos + 1) instanceof DetonationMob && armor.charge < 36),
				"第一次放置消耗 65 点能量");
		h.world("能量不足以重新部署", () -> armor.charge = 0);
		select(h, armor, pos - 1);
		h.checkFatal(h.get(() -> Dungeon.level.findMob(pos + 1) instanceof DetonationMob
				&& Dungeon.level.findMob(pos - 1) == null && armor.charge == 0),
				"重新部署失败保留原装置且不变更能量");
		select(h, armor, pos + 1);
		h.check(h.get(() -> Dungeon.level.findMob(pos + 1) == null && Math.abs(armor.charge - 32.5f) < 0.1f),
				"点击未启动的装置拆除并退还一半实际费用");
		h.world("恢复能量", () -> armor.charge = 100);
		select(h, armor, pos + 1);
		h.saveAndReload();
		ClassArmor after = h.get(() -> (ClassArmor) Dungeon.hero.belongings.armor);
		float charge = h.get(() -> after.charge);
		h.checkFatal(h.get(() -> Dungeon.level.findMob(pos + 1) instanceof DetonationMob), "未启动装置读档保留");
		select(h, after, pos);
		h.check(h.get(() -> after.charge <= charge + 1 && Dungeon.level.findMob(pos + 1) instanceof DetonationMob),
				"选择自己只启动，不误拆或退款");
		h.rest(3);
		h.check(h.get(() -> Dungeon.level.findMob(pos + 1) == null && Dungeon.hero.HP < 500),
				"按回合结算后销毁，近处目标受到效果");
		h.world("为装置装配诱饵与叠层装药", () -> {
			after.charge = 100;
			Dungeon.hero.talents.get(3).put(Talent.DECOY, 1);
			Dungeon.hero.talents.get(3).put(Talent.STACKED_CHARGE, 4);
		});
		select(h, after, pos + 1);
		DetonationMob device = h.get(() -> (DetonationMob) Dungeon.level.findMob(pos + 1));
		h.world("装置受击", () -> device.damage(new DamageInfo(3, DamageType.PHYSICAL, new Rat())));
		h.check(h.get(() -> device.cooldown() >= 7 && device.cooldown() <= 8), "一级诱饵受到攻击后延迟八回合");
		select(h, after, pos + 1);
		h.check(h.get(() -> Dungeon.level.findMob(pos + 1) == device && after.charge < 36), "不能拆除已启动的装置套取充能");
		h.rest(5);
		h.saveAndReload();
		h.rest(6);
		h.check(h.get(() -> Dungeon.level.findMob(pos + 1) instanceof DetonationMob),
				"倒计时读档后继续，满级叠层装药延续到第三轮之后");
		h.rest(4);
		h.check(h.get(() -> Dungeon.level.findMob(pos + 1) == null), "满级装置六轮后正常移除");
	}
}
