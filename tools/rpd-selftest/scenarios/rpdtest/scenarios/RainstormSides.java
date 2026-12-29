package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Rainstorm;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import rpdtest.H;
import rpdtest.Scenario;

public class RainstormSides implements Scenario {
	public String describe() { return "暴雨溅射跟随持有者阵营，石像、召唤物与中立单位"; }

	public void run(H h) {
		h.newGameInArena(HeroClasses.HUNTRESS, "RAINTEST");
		h.setHeroHP(1000, 1000);
		Hero hero = h.get(() -> Dungeon.hero);
		int p = h.heroPos(), w = h.get(() -> Dungeon.level.width());
		Statue statue = h.spawn(new Statue(), p - 1);
		Rat friend = h.spawn(new Rat(), p + w);
		Rat foe = h.spawn(new Rat(), p + 1);
		Rat neutral = h.spawn(new Rat(), p - w);

		h.world("石像持有暴雨剑，英雄旁各有一个友军、敌人和中立单位", () -> {
			statue.createWeapon(false, new Sword());
			statue.weapon().enchant(new Rainstorm());
			friend.alignment = Char.Alignment.ALLY;
			neutral.alignment = Char.Alignment.NEUTRAL;
			Random.pushGenerator(781431);
			try {
				for (boolean fullAttack : new boolean[]{false, true}) {
					for (int off : PathFinder.NEIGHBOURS9) Level.set(p + off, Terrain.EMPTY);
					for (Char ch : new Char[]{friend, foe, neutral, statue}) ch.HP = ch.HT = 100;
					int before = hero.HP;
					for (int attempt = 0; attempt < 64 && !Dungeon.level.water[p]; attempt++) {
						if (fullAttack) statue.attack(hero, 1, 20, Char.INFINITE_ACCURACY);
						else statue.attackProc(hero, 20);
					}
					h.check(Dungeon.level.water[p], "新水格 " + fullAttack);
					h.note((fullAttack ? "完整攻击" : "仅附魔") + "，英雄损血 " + (before - hero.HP)
							+ "，友军 " + friend.HP + "，敌人 " + foe.HP + "，中立 " + neutral.HP);
					h.check(fullAttack ? hero.HP < before : before - hero.HP == 3, "英雄承受石像暴雨 " + fullAttack);
					h.check(friend.HP < 100 && foe.HP == 100, "击中英雄阵营，石像一方无伤 " + fullAttack);
					h.check(statue.HP == 100 && neutral.HP == 100, "施加者与中立单位无伤 " + fullAttack);
				}
				// 同一把武器由友方持有时，溅射也应随之换边。
				statue.alignment = Char.Alignment.ALLY;
				for (int off : PathFinder.NEIGHBOURS9) Level.set(foe.pos + off, Terrain.EMPTY);
				int hp = hero.HP, allyHP = friend.HP;
				for (int attempt = 0; attempt < 64 && !Dungeon.level.water[foe.pos]; attempt++) {
					statue.attackProc(foe, 20);
				}
				h.check(foe.HP == 97 && Dungeon.level.water[foe.pos], "友方石像触发暴雨并击中敌人");
				h.check(hero.HP == hp && friend.HP == allyHP && neutral.HP == 100, "英雄、同伴与中立单位无伤");
			} finally {
				Random.popGenerator();
			}
		});
	}
}
