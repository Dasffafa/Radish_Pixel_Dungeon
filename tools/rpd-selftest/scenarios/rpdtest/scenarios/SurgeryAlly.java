package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicPoint;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.dicemage.spells.SurgerySpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower.CrystalPower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RipperDemon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Scorpio;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class SurgeryAlly implements Scenario {
	public String describe() { return "手术复活保留友方阵营，读档不误挂火晶之力"; }

	public void run(H h) {
		Arena.start(h);
		h.world("复活豺狼", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.DICE_MAGE;
			MagicPoint mp = Buff.affect(hero, MagicPoint.class);
			mp.setInfiniteMana(true);
			mp.recordKill(Gnoll.class);
			Reflect.call(new SurgerySpell(), "onCast", new Class[]{Hero.class}, hero);
			h.require(Actor.findById(mp.activeSurgerySummon()) instanceof Gnoll, "手术施放成功");
		});
		h.waitReady();
		h.saveAndReload();
		h.world("复活后读档", () -> {
			MagicPoint mp = Dungeon.hero.buff(MagicPoint.class);
			Gnoll mob = (Gnoll) Actor.findById(mp.activeSurgerySummon());
			h.check(mob.alignment == Char.Alignment.ALLY, "读档后仍是友军");
			mob.banish();
		});
		FireCrystalFlower flower = h.spawn(new FireCrystalFlower(), Arena.c(5, 5));
		h.world("旁边有敌对的花", () -> flower.state = flower.PASSIVE);
		restoreAlly(h, Scorpio.class);
		h.world("手术复活恶魔", () -> {
			Mob scorpio = ally();
			h.check(scorpio.buff(CrystalPower.class) == null, "我方恶魔不接受敌方花的增幅");
			scorpio.banish();
			((Mob) Actor.findChar(flower.pos)).banish();
		});
		RipperDemon demon = h.spawn(new RipperDemon(), Arena.c(16, 15));
		h.world("旁边有敌对的恶魔", () -> demon.state = demon.PASSIVE);
		restoreAlly(h, FireCrystalFlower.class);
		h.check(h.get(() -> Actor.findChar(demon.pos).buff(CrystalPower.class) == null),
				"我方的花不会给敌方恶魔挂增幅");
	}

	private Mob ally() {
		return (Mob) Actor.findById(Dungeon.hero.buff(MagicPoint.class).activeSurgerySummon());
	}

	private void restoreAlly(H h, Class<? extends Mob> type) {
		h.world("手术", () -> {
			Dungeon.hero.buff(MagicPoint.class).recordKill(type);
			Reflect.call(new SurgerySpell(), "onCast", new Class[]{Hero.class}, Dungeon.hero);
			h.require(type.isInstance(ally()), "召唤成功 " + type.getSimpleName());
		});
		h.waitReady();
		h.saveAndReload();
		h.require(h.get(() -> type.isInstance(ally()) && ally().alignment == Char.Alignment.ALLY),
				"读档后仍为友军 " + type.getSimpleName());
	}
}
