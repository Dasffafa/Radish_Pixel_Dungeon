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
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class SurgeryAlly implements Scenario {
	public String describe() { return "手术复活的豺狼在读档后保留友方阵营"; }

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
		});
	}
}
