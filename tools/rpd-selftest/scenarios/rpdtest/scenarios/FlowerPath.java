package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RipperDemon;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.events.HitCheckEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRetribution;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfPsionicBlast;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import rpdtest.H;
import rpdtest.Scenario;

public class FlowerPath implements Scenario {
	@Override public String describe() { return "女猎瞄准雕像射中火晶花，回程由撕裂者拦截。两种卷轴均不引发反击"; }

	private static int shots;

	private static void aim(HitCheckEvent event) {
		if (event.getAttacker() instanceof FireCrystalFlower) shots++;
		event.forceHit();
	}

	@Override public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		FireCrystalFlower flower = h.spawn(new FireCrystalFlower(), Arena.c(12, 13));
		RipperDemon ripper = h.spawn(new RipperDemon(), Arena.c(11, 12));
		h.world("去程与回程经过的格子不同", () -> {
			flower.state = flower.PASSIVE;
			ripper.state = ripper.PASSIVE;
			Hero hero = Dungeon.hero;
			SpiritBow.SpiritArrow arrow = hero.belongings.getItem(SpiritBow.class).knockArrow();
			int statue = Arena.c(13, 14);
			Level.set(statue, Terrain.STATUE);
			h.require(arrow.throwPos(hero, statue) == flower.pos
					&& new Ballistica(flower.pos, hero.pos, Ballistica.PROJECTILE).collisionPos == ripper.pos,
					"去程先中花，回程先碰撕裂者");
			shots = 0;
			EventManager.registerSubscriber(HitCheckEvent.class, FlowerPath.class, "aim", 0);
			try {
				for (Scroll scroll : new Scroll[]{new ScrollOfRetribution(), new ScrollOfPsionicBlast()}) {
					flower.damage(new DamageInfo(1, DamageType.MAGICAL, hero, scroll, scroll));
					h.check(shots == 0 && ripper.HP == ripper.HT && hero.HP == hero.HT, scroll.name() + " 不反击");
				}
				h.require(hero.shoot(flower, arrow), "命中火晶花");
				int lost = ripper.HT - ripper.HP;
				h.check(shots == 1 && lost >= 4 && lost <= 8 && ripper.buff(Burning.class) != null,
						"撕裂者实际截下火球并燃烧，损血 " + lost + "，反击次数 " + shots);
				h.check(hero.HP == hero.HT && hero.buff(Burning.class) == null, "不穿过撕裂者伤害女猎");
				ripper.banish();
				shots = 0;
				for (Scroll scroll : new Scroll[]{new ScrollOfRetribution(), new ScrollOfPsionicBlast()}) {
					flower.damage(new DamageInfo(1, DamageType.MAGICAL, hero, scroll, scroll));
				}
				h.check(shots == 0 && hero.HP == hero.HT, "无遮挡也不反击这两种卷轴");
			} finally {
				EventManager.unregister(FlowerPath.class);
			}
		});
		int hp = h.get(() -> flower.HP);
		h.read(h.give(new ScrollOfRetribution()));
		h.check(h.get(() -> flower.isAlive() && flower.HP < hp && Dungeon.hero.HP == Dungeon.hero.HT
				&& Dungeon.hero.buff(Burning.class) == null), "实际阅读复仇，花正常受伤但不反击");
		h.world("恢复视野", () -> Buff.detach(Dungeon.hero, Blindness.class));
		h.read(h.give(new ScrollOfPsionicBlast()));
		// 击杀火晶花会先升级，灵爆用升级后的最大生命计算自伤。
		h.check(h.get(() -> !flower.isAlive() && Dungeon.hero.HT == 305 && Dungeon.hero.HP == 168
				&& Dungeon.hero.buff(Burning.class) == null), "灵爆只承受单目标的 137 点自伤，没有反击");
	}
}
