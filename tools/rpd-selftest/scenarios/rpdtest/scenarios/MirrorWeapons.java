package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose.GhostHero;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolyDecree;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.KillBoatSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class MirrorWeapons implements Scenario {
	public String describe() { return "镜像和玫瑰幽灵按自身位置使用圣宣，借用斩舰刀也要举刀"; }

	private void equip(DriedRose rose, MeleeWeapon weapon) {
		Bundle b = new Bundle();
		rose.storeInBundle(b);
		b.put("weapon", weapon);
		rose.restoreFromBundle(b);
	}

	private void attack(H h, Mob ally, Rat rat, boolean raise) {
		ally.aggro(rat);
		ally.sprite.visible = rat.sprite.visible = false;
		int hp = rat.HP;
		float before = ally.time;
		float delay = raise ? 1f : ally.attackDelay();
		boolean done = Reflect.call(ally, "doAttack", new Class<?>[]{Char.class}, rat);
		h.check(done && Math.abs(ally.time - before - delay) < 0.001f, ally.name() + " 耗时 " + delay);
		h.check(raise ? rat.HP == hp : rat.HP < hp, ally.name() + (raise ? " 举刀不造成伤害" : " 第二次行动砍中"));
	}

	public void run(H h) {
		Arena.start(h);
		DriedRose rose = h.give(new DriedRose());
		h.world("准备两把圣宣", () -> {
			Dungeon.hero.STR = 24;
			Dungeon.hero.belongings.setWeapon(new HolyDecree());
			equip(rose, new HolyDecree());
		});
		int m = Arena.c(9, 10), g = Arena.c(9, 11), a = Arena.c(8, 10);
		MirrorImage mirror = h.spawn(new MirrorImage(), m);
		GhostHero ghost = h.spawn(new GhostHero(rose), g);
		Rat near = h.spawn(new Rat(), a);
		Rat mid = h.spawn(new Rat(), Arena.c(5, 10));
		Rat far = h.spawn(new Rat(), Arena.c(3, 10));
		h.world("距离以持枪者为准", () -> {
			mirror.duplicate(Dungeon.hero);
			near.HP = near.HT = 2000;
			Reflect.set(near, "defenseSkill", 0);
			for (Mob ally : new Mob[]{mirror, ghost}) {
				ally.state = ally.PASSIVE;
				for (Rat target : new Rat[]{near, mid, far}) {
					ally.aggro(target);
					float expected = target == near ? .25f : target == mid ? .5f : 1f;
					h.check(Math.abs(ally.attackDelay() - expected) < .001f,
							ally.name() + " 圣宣应耗时 " + expected + "，实际 " + ally.attackDelay());
				}
			}
			Dungeon.hero.belongings.setWeapon(new KillBoatSword());
			equip(rose, new KillBoatSword());
			attack(h, mirror, near, true);
			attack(h, ghost, near, true);
		});
		h.saveAndReload();
		h.world("存读后各挥一刀，换刀后重新蓄力", () -> {
			MirrorImage loaded = (MirrorImage) Actor.findChar(m);
			GhostHero saved = (GhostHero) Actor.findChar(g);
			Rat victim = (Rat) Actor.findChar(a);
			h.require(loaded != null && saved != null && victim != null, "两个盟友和目标均读回");
			Reflect.set(victim, "defenseSkill", 0);
			Reflect.call(saved, "updateRose", new Class<?>[0]);
			attack(h, loaded, victim, false);
			attack(h, saved, victim, false);
			attack(h, loaded, victim, true);
			attack(h, saved, victim, true);
			Dungeon.hero.belongings.setWeapon(new KillBoatSword());
			equip(Dungeon.hero.belongings.getItem(DriedRose.class), new KillBoatSword());
			attack(h, loaded, victim, true);
			attack(h, saved, victim, true);
			Dungeon.hero.subClass = HeroSubClasses.CHAMPION;
			Dungeon.hero.belongings.secondWep = new Sword();
			MeleeWeapon.Charger swap = Buff.affect(Dungeon.hero, MeleeWeapon.Charger.class);
			KillBoatSword original = (KillBoatSword) Dungeon.hero.belongings.weapon;
			swap.doAction();
			h.require(Dungeon.hero.belongings.weapon instanceof Sword, "切走主手");
			swap.doAction();
			h.require(Dungeon.hero.belongings.weapon == original, "切回同一把刀");
			attack(h, loaded, victim, true);
			attack(h, saved, victim, false);
			h.check(loaded.attackingWeapon() == null && saved.attackingWeapon() == null, "保留盟友各自的伤害与附魔结算");
		});
	}
}
