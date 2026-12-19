package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Headcrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Goblin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.GoblinRider;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.events.HitCheckEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Rlyeh;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class RlyehProjectiles implements Scenario {

	public String describe() { return "猎头蟹射箭、哥布林投石和骑手投矛的命中、闪避与反弹"; }

	private static boolean hit;
	private static int rolls;

	public static void aim(HitCheckEvent event) {
		if (event.getDefender() != Dungeon.hero) return;
		rolls++;
		if (hit) event.forceHit();
		else event.forceMiss();
	}

	public void run(H h) {
		Arena.start(h);
		Headcrab crab = h.spawn(new Headcrab() {
			@Override public int drRoll() { return 0; }
		}, Arena.c(10, 7));
		Goblin goblin = h.spawn(new Goblin() {
			@Override public int drRoll() { return 0; }
		}, Arena.c(6, 10));
		GoblinRider rider = h.spawn(new GoblinRider() {
			@Override public int drRoll() { return 0; }
		}, Arena.c(14, 10));
		h.world("使敌人远程命中必反弹", () -> {
			Rlyeh book = new Rlyeh();
			book.level(29);
			Dungeon.hero.belongings.setWeapon(book);
			Dungeon.hero.belongings.armor = null;
			EventManager.registerSubscriber(HitCheckEvent.class, RlyehProjectiles.class, "aim", 0);
		});
		try {
			for (Mob mob : new Mob[]{crab, goblin, rider}) {
				String attack = mob == crab ? "箭" : mob == rider ? "矛" : "石块";
				for (boolean shouldHit : new boolean[]{false, true}) {
					h.world("出手 " + attack, () -> {
						hit = shouldHit;
						rolls = 0;
						Dungeon.hero.HP = 300;
						mob.HP = mob == rider ? 1 : 10;
						mob.aggro(Dungeon.hero);
						mob.sprite.visible = true;
						if (mob == crab) mob.attack(Dungeon.hero);
						else Reflect.call(mob, "doAttack", new Class<?>[]{Char.class}, Dungeon.hero);
					});
					h.require(h.waitUntil(() -> rolls > 0, 180), attack + " 已结算");
					h.frames(40);
					h.world("检查 " + attack, () -> {
						h.check(rolls == 1 && Dungeon.hero.HP == 300, attack + " 单次命中判定，英雄生命 " + Dungeon.hero.HP);
						if (shouldHit) {
							h.check(mob.HP < 10 && mob.lastAttacker == Dungeon.hero, attack + " 伤害返还攻击者 " + mob.HP);
							if (mob == rider) h.check(!mob.isAlive(), "投矛被反弹后骑手正常死亡");
						} else {
							h.check(mob.HP == (mob == rider ? 1 : 10), attack + " 落空不反弹");
						}
					});
				}
			}
		} finally {
			h.world("移除强制命中", () -> EventManager.unregister(RlyehProjectiles.class));
		}
	}
}
