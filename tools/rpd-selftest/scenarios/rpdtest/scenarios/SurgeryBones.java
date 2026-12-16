package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicPoint;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.dicemage.spells.SurgerySpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer.NecroSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.ClusteredSkeleton;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class SurgeryBones implements Scenario {
	public String describe() { return "手术复活的聚合骷髅在分裂前后都保留友方阵营"; }

	private void checkChildren(H h) {
		int count = 0;
		for (Mob mob : Dungeon.level.mobs) {
			if (mob instanceof NecroSkeleton) {
				h.check(mob.alignment == Char.Alignment.ALLY, "手术召唤物的后代为友军");
				count++;
			}
		}
		h.check(count > 0, "生成小骷髅");
	}

	public void run(H h) {
		Arena.start(h);
		h.world("复活聚合骷髅", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.DICE_MAGE;
			MagicPoint mp = Buff.affect(hero, MagicPoint.class);
			mp.setInfiniteMana(true);
			mp.recordKill(ClusteredSkeleton.class);
			Reflect.call(new SurgerySpell(), "onCast", new Class[]{Hero.class}, hero);
			h.require(Actor.findById(mp.activeSurgerySummon()) instanceof ClusteredSkeleton, "手术施放成功");
		});
		h.waitReady();
		h.saveAndReload();
		h.world("复活后读档", () -> {
			MagicPoint mp = Dungeon.hero.buff(MagicPoint.class);
			ClusteredSkeleton mob = (ClusteredSkeleton) Actor.findById(mp.activeSurgerySummon());
			h.check(mob.alignment == Char.Alignment.ALLY, "读档后仍是友军");
			Random.pushGenerator(108);
			try {
				mob.die(null);
			} finally {
				Random.popGenerator();
			}
			checkChildren(h);
		});
		h.saveAndReload();
		h.world("分裂后读档", () -> checkChildren(h));
	}
}
