package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.Detonator;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.Detonator.DetonationMob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.events.ExplosionEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import java.util.ArrayList;
import java.util.Arrays;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerDevice implements Scenario {

	@Override
	public String describe() {
		return "定向爆破的点击拆除、实付退款、五轮范围和诱饵读档";
	}

	private static final ArrayList<Integer> blasts = new ArrayList<>();

	public static void onBlast(ExplosionEvent event) {
		blasts.add(event.getCell());
	}

	private static void select(H h, ClassArmor armor, int target) {
		h.use(armor, armor.defaultAction());
		h.input("选择目标", () -> GameScene.handleCell(target));
		h.waitReady();
	}

	private static void wave(H h, int step, Integer... cells) {
		h.world("记录第" + step + "轮", () -> {
			h.check(blasts.size() == cells.length && blasts.containsAll(Arrays.asList(cells)),
					"第" + step + "轮爆炸点 " + blasts);
			blasts.clear();
		});
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		KingsCrown crown = h.give(new KingsCrown());
		Hero hero = h.get(() -> Dungeon.hero);
		h.input("选择定向爆破", () -> crown.upgradeArmor(hero, hero.belongings.armor, new Detonator()));
		h.waitReady();
		ClassArmor armor = h.get(() -> (ClassArmor) hero.belongings.armor);
		int pos = h.heroPos(), p = pos + 1, w = h.get(() -> Dungeon.level.width());
		h.world("调整充能", () -> {
			blasts.clear();
			EventManager.registerSubscriber(ExplosionEvent.class, EngineerDevice.class, "onBlast", 0);
			armor.charge = 100;
			hero.HP = hero.HT = 5000;
		});
		select(h, armor, pos + 2);
		h.check(h.get(() -> armor.charge == 100 && Dungeon.level.findMob(pos + 2) == null), "远处空地不扣费");
		select(h, armor, p);
		h.check(h.get(() -> Dungeon.level.findMob(p) instanceof DetonationMob && armor.charge < 1),
				"第一次放置消耗 100 点能量");
		h.check(h.get(() -> Dungeon.level.findMob(p).HP == 1 && Dungeon.level.findMob(p).defenseSkill(new Rat()) == 0),
				"装置一点生命零闪避");
		h.check(h.get(blasts::isEmpty), "放置后退出选格不会误引爆");
		h.world("清空充能", () -> armor.charge = 0);
		h.input("直接点击尚未启动的装置", () -> GameScene.handleCell(p));
		h.waitReady();
		h.check(h.get(() -> Dungeon.level.findMob(p) == null && Math.abs(armor.charge - 50f) < 0.1f),
				"拆除退还一半实付消耗");
		h.checkFatal(h.get(() -> Dungeon.level.findMob(p) == null), "拆除后可重新布置");
		h.world("按英雄能量折扣放置", () -> {
			armor.charge = 100;
			hero.talents.get(3).put(Talent.HEROIC_ENERGY, 4);
		});
		float cost = h.get(() -> hero.armorAbility.chargeUse(hero));
		select(h, armor, p);
		h.check(h.get(() -> Math.abs(armor.charge - (100 - cost)) < 1), "英雄能量按实际折扣扣费");
		h.saveAndReload();
		ClassArmor after = h.get(() -> (ClassArmor) Dungeon.hero.belongings.armor);
		h.world("改变折扣后拆除", () -> {
			after.charge = 0;
			Dungeon.hero.talents.get(3).put(Talent.HEROIC_ENERGY, 0);
		});
		h.input("读档后点击装置", () -> GameScene.handleCell(p));
		h.waitReady();
		h.check(h.get(() -> Dungeon.level.findMob(p) == null && Math.abs(after.charge - cost / 2) < 0.1f),
				"拆除按存档中实付值退款，不随当前天赋变化");
		h.world("恢复能量", () -> after.charge = 100);
		select(h, after, p);
		h.checkFatal(h.get(() -> !Dungeon.hero.armorAbility.useTargeting()), "已有装置时再次使用无需选格");
		h.use(after, after.defaultAction());
		h.waitReady();
		wave(h, 1, p);
		h.rest(1);
		wave(h, 2, p - 1, p + 1, p - w, p + w);
		h.rest(1);
		wave(h, 3, p - 1 - w, p - 1 + w, p + 1 - w, p + 1 + w);
		h.rest(1);
		wave(h, 4, p - 2, p + 2, p - 2*w, p + 2*w);
		h.rest(1);
		wave(h, 5, p - 2 - 2*w, p - 2 + 2*w, p + 2 - 2*w, p + 2 + 2*w);
		h.check(h.get(() -> Dungeon.level.findMob(p) == null && Dungeon.hero.HP < 5000 && after.charge < 5),
				"五轮后装置销毁、伤害生效且不退款");
		h.world("手动引爆诱饵", () -> {
			after.charge = 100;
			Dungeon.hero.talents.get(3).put(Talent.DECOY, 1);
		});
		select(h, after, p);
		h.use(after, after.defaultAction());
		h.waitReady();
		h.rest(1);
		h.world("倒计时内重复受击", () -> Dungeon.level.findMob(p).damage(
				new DamageInfo(3, DamageType.PHYSICAL, new Rat())));
		h.input("点击已启动装置", () -> GameScene.handleCell(p));
		h.waitReady();
		h.check(h.get(() -> Dungeon.level.findMob(p) != null && after.charge < 3), "已启动装置不能拆除或退费");
		h.saveAndReload();
		h.rest(1);
		h.check(h.get(blasts::isEmpty), "一级诱饵经过两回合、重复受击与读档后仍未爆炸");
		h.rest(1);
		wave(h, 1, p);
		h.rest(4);
		h.check(h.get(() -> blasts.size() == 16 && Dungeon.level.findMob(p) == null), "剩余四轮按时结束");
	}
}
