package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Chilling;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Crossbow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.ParalyticDart;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.PoisonDart;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class EnchantedDartSources implements Scenario {
	public String describe() { return "玩家装备附魔弩时，陷阱、敌方飞镖不能继承弩的拖尾"; }

	public void run(H h) {
		Arena.start(h);
		Rat enemy = Arena.dummy(h, Arena.c(13, 10));
		int[] hits = {0};
		h.world("同一把弩，不同发射者", () -> {
			Crossbow bow = new Crossbow();
			bow.enchant(new Chilling());
			Dungeon.hero.belongings.weapon = bow;
			Dart dart = new Dart();
			dart.throwPos(Dungeon.hero, enemy.pos);
			MissileSprite[] m = new MissileSprite[5];
			for (int i = 0; i < m.length; i++) {
				m[i] = new MissileSprite();
				Dungeon.hero.sprite.parent.add(m[i]);
			}
			m[0].reset(Dungeon.hero.sprite, enemy.sprite, dart, () -> hits[0]++);
			m[1].reset(Dungeon.hero.sprite, enemy.pos, dart, () -> hits[0]++);
			m[2].reset(Arena.c(8, 9), Dungeon.hero.sprite, new Dart(), () -> hits[0]++);
			m[3].reset(Arena.c(9, 9), Dungeon.hero.sprite, new PoisonDart(), () -> hits[0]++);
			m[4].reset(enemy.sprite, Dungeon.hero.pos, new ParalyticDart(), () -> hits[0]++);
			h.check(Reflect.get(m[0], "trail") != null && Reflect.get(m[1], "trail") != null, "玩家向敌人或地格发射时有附魔拖尾");
			h.check(Reflect.get(m[2], "trail") == null && Reflect.get(m[3], "trail") == null, "飞镖陷阱不借用玩家的弩");
			h.check(Reflect.get(m[4], "trail") == null, "敌人麻痹镖不借用玩家的弩");
		});
		h.frames(30);
		h.check(hits[0] == 5, "全部飞镖各回调一次");
	}
}
