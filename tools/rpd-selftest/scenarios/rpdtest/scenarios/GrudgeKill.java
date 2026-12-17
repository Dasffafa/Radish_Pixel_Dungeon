package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Grudge;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;

import rpdtest.H;
import rpdtest.Scenario;

public class GrudgeKill implements Scenario {

	public String describe() {
		return "缠怨灵只缠上仍然存活的击杀者";
	}

	public void run(H h) {
		Arena.start(h);
		Grudge nearby = h.spawn(new Grudge(), Arena.c(12, 10));
		Skeleton bones = h.spawn(new Skeleton(), Arena.c(13, 10));
		h.world("骷髅的临终爆炸", () -> {
			nearby.aggro(Dungeon.hero);
			nearby.HP = 1;
			bones.damage(DamageInfo.of(100, DamageType.PHYSICAL, Dungeon.hero, Dungeon.hero));
			h.require(!bones.isAlive() && !nearby.isAlive() && nearby.lastAttacker == bones, "骷髅实际炸死缠怨灵");
			h.check(Dungeon.hero.buff(Grudge.Haunted.class) == null && bones.buff(Grudge.Haunted.class) == null,
					"不转嫁给英雄或已经死亡的骷髅");
			Buff.detach(Dungeon.hero, Grudge.Haunted.class);
		});

		Rat rat = Arena.dummy(h, Arena.c(8, 10));
		Grudge other = h.spawn(new Grudge(), Arena.c(8, 9));
		h.world("仍活着的其他击杀者", () -> {
			other.aggro(Dungeon.hero);
			other.damage(DamageInfo.of(100, DamageType.PHYSICAL, rat, rat));
			h.check(rat.buff(Grudge.Haunted.class) != null && Dungeon.hero.buff(Grudge.Haunted.class) == null,
					"击杀者和仇恨目标不同，效果跟随击杀者");
			Buff.detach(Dungeon.hero, Grudge.Haunted.class);
			Buff.detach(rat, Grudge.Haunted.class);
		});
		Grudge wand = h.spawn(new Grudge(), Arena.c(10, 8));
		h.world("法杖伤害", () -> {
			wand.aggro(rat);
			wand.damage(DamageInfo.of(100, DamageType.PHYSICAL, Dungeon.hero, new WandOfBlastWave()));
			Grudge.Haunted status = Dungeon.hero.buff(Grudge.Haunted.class);
			h.check(status != null && status.evasionAndAccuracyFactor() == 0.7f && rat.buff(Grudge.Haunted.class) == null,
					"间接伤害也能找到施法者，命中和闪避惩罚不变");
			h.check(status != null && status.desc().contains("_30%_") && !status.desc().contains("%s"),
					"怨灵缠身说明显示百分比及实际持续时间");
			Buff.detach(Dungeon.hero, Grudge.Haunted.class);
		});
		Grudge trap = h.spawn(new Grudge(), Arena.c(10, 12));
		h.world("无主伤害", () -> {
			trap.aggro(Dungeon.hero);
			trap.damage(DamageInfo.of(1, DamageType.PHYSICAL, Dungeon.hero, Dungeon.hero));
			trap.damage(DamageInfo.of(100, DamageType.PHYSICAL, new Object()));
			h.check(!trap.isAlive() && Dungeon.hero.buff(Grudge.Haunted.class) == null,
					"环境补刀不追溯上一次攻击或仇恨目标");
		});
	}
}
