package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Lamp;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import rpdtest.H;
import rpdtest.Scenario;

public class CrowdSight implements Scenario {
	public String describe() { return "隐没于人只统计当前视野内的敌人，逐级检查人数、隐身与冷却"; }

	private void reset(Hero hero, int rank) {
		Buff.detach(hero, Invisibility.class);
		Buff.detach(hero, Talent.HideInCrowdCooldown.class);
		hero.talents.get(3).put(Talent.HIDE_IN_CROWD, rank);
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.ROGUE);
		h.placeHero(Arena.c(4, 10));
		Hero hero = Dungeon.hero;
		Rat[] near = new Rat[5];
		for (int i = 0; i < 5; i++) near[i] = Arena.dummy(h, Arena.c(6, 8 + i));
		for (int rank = 1; rank <= 4; rank++) {
			int level = rank;
			int need = 6 - level;
			h.world("混合敌人、友军与中立生物", () -> {
				reset(hero, level);
				for (int i = 0; i < near.length; i++) {
					near[i].alignment = i < need-1 ? Char.Alignment.ENEMY :
							(i == need-1 ? Char.Alignment.ALLY : Char.Alignment.NEUTRAL);
				}
				Dungeon.observe();
			});
			h.rest(1);
			h.check(h.get(() -> hero.visibleEnemies() == need-1 && hero.buff(Invisibility.class) == null
					&& hero.buff(Talent.HideInCrowdCooldown.class) == null), "友军和中立生物不凑数 +" + level);
			h.world("再出现一个敌人", () -> {
				reset(hero, level);
				near[need-1].alignment = Char.Alignment.ENEMY;
			});
			h.rest(1);
			h.require(h.get(() -> hero.visibleEnemies() == need && hero.buff(Invisibility.class) != null
					&& hero.buff(Talent.HideInCrowdCooldown.class) != null), "达到" + need + "名敌人触发 +" + level);
			float turns = h.get(() -> hero.buff(Invisibility.class).cooldown());
			float cooldown = h.get(() -> hero.buff(Talent.HideInCrowdCooldown.class).cooldown());
			h.check(turns == 7f && cooldown == 50f, "隐身和冷却回合数 " + turns + "/" + cooldown);
			h.world("测试冷却期间", () -> Buff.detach(hero, Invisibility.class));
			h.rest(1);
			h.check(h.get(() -> hero.buff(Invisibility.class) == null), "冷却期间不会重复触发 +" + level);
		}
		Arena.dummy(h, Arena.c(17, 10));
		Dagger lamp = h.give(new Dagger());
		h.world("只剩一近一远两个敌人", () -> {
			lamp.level(6);
			lamp.enchant(new Lamp());
			lamp.identify();
			reset(hero, 4);
			for (int i = 1; i < near.length; i++) near[i].destroy();
			Dungeon.observe();
		});
		h.use(lamp, Weapon.AC_EQUIP);
		h.waitReady();
		h.check(h.get(() -> hero.visibleEnemies() == 2 && hero.buff(Invisibility.class) != null), "装备明灯后及时触发");
		h.world("重置冷却", () -> reset(hero, 4));
		h.use(lamp, Weapon.AC_UNEQUIP);
		h.waitReady();
		h.check(h.get(() -> hero.visibleEnemies() == 1 && hero.buff(Invisibility.class) == null
				&& hero.buff(Talent.HideInCrowdCooldown.class) == null), "卸下明灯后不沿用旧视野");
	}
}
