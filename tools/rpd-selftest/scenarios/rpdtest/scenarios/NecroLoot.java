package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer.NecroSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.BonePile;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class NecroLoot implements Scenario {

	public String describe() { return "死灵法师的召唤骷髅没有额外残骨堆，保留骨爆和无主骷髅掉落"; }

	private float chance(Skeleton skeleton) {
		return Reflect.call(skeleton, "bonePileChance", new Class<?>[0]);
	}

	private int bonePiles(int cell) {
		int piles = 0;
		Heap heap = Dungeon.level.heaps.get(cell);
		if (heap != null) for (Item it : heap.items) if (it instanceof BonePile) piles += it.quantity();
		return piles;
	}

	private NecroSkeleton summon(Necromancer mage, int cell) {
		mage.summoning = true;
		mage.summoningPos = cell;
		mage.summonMinion();
		return (NecroSkeleton) Actor.findChar(cell);
	}

	public void run(H h) {
		Arena.start(h);
		int cell = Arena.c(5, 5);
		Necromancer mage = h.spawn(new Necromancer(), Arena.c(5, 7));
		h.world("实际召唤与其他骷髅对照", () -> {
			mage.state = mage.PASSIVE;
			NecroSkeleton slave = summon(mage, cell);
			slave.state = slave.PASSIVE;
			h.check(chance(slave) == 0, "召唤骷髅没有独立残骨堆判定");
			h.check(chance(new Skeleton()) == 0.2f, "普通骷髅保留原概率");
			h.check(chance(new NecroSkeleton()) == 0.2f, "无主的分裂骷髅保留原概率");
		});
		h.saveAndReload();
		Rat witness = Arena.dummy(h, cell + 1);
		h.world("读档后与召唤者关联，反复击杀", () -> {
			Necromancer owner = (Necromancer) Actor.findChar(mage.pos);
			NecroSkeleton minion = (NecroSkeleton) Actor.findChar(cell);
			h.require(minion != null && owner != null, "读档保留双方");
			h.check(chance(minion) == 0, "尚未行动也能从旧档编号识别主人");
			minion.die(null);
			h.check(witness.HP < witness.HT, "仍然有骨片爆炸");
			Random.pushGenerator(15055);
			try {
				for (int n = 0; n < 24; n++) summon(owner, cell).die(null);
				summon(owner, cell);
				owner.die(null);
			} finally {
				Random.popGenerator();
			}
			h.check(Actor.findChar(cell) == null, "法师死亡时召唤物离场");
			int piles = bonePiles(cell);
			h.check(piles == 0, "连续击杀与法师死亡共掉落 " + piles + " 堆");
		});
		h.world("执行模式的连锁闪电在骷髅死亡流程中击杀法师", () -> {
			int target = Arena.c(13, 10);
			boolean chain = true;
			Dungeon.hero.rectorDeadKngithDeadMode = true;
			Random.pushGenerator(5055);
			try {
				for (int n = 0; n < 16; n++) {
					Necromancer summoner = new Necromancer();
					summoner.pos = Arena.c(13, 12);
					summoner.HP = 1;
					GameScene.add(summoner);
					NecroSkeleton minion = summon(summoner, target);
					minion.damage(DamageInfo.trueDamage(100, Dungeon.hero));
					chain &= !summoner.isAlive() && !Dungeon.level.mobs.contains(summoner);
					if (!chain) break;
				}
			} finally {
				Random.popGenerator();
				Dungeon.hero.rectorDeadKngithDeadMode = false;
			}
			h.check(chain, "闪电同时击杀视野内法师");
			h.check(bonePiles(target) == 0, "召唤者在结算中离场仍不掉残骨堆");
		});
	}
}
