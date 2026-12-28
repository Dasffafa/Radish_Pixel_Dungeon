package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon.LimitedDrops;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.*;
import com.shatteredpixel.shatteredpixeldungeon.items.AlchemyMaterial;
import com.shatteredpixel.shatteredpixeldungeon.items.AlchemyMaterial.*;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class MaterialDrops implements Scenario {
	public String describe() { return "六种材料仅限自然怪物，逐只掉落、分身、死亡与读档"; }

	private boolean pending(Mob mob) {
		return Reflect.get(mob, "materialDropPending");
	}

	private int count(Class<?> itemType) {
		int total = 0;
		for (Heap heap : Dungeon.level.heaps.valueList()) {
			for (Item item : heap.items) if (itemType.isInstance(item)) total += item.quantity();
		}
		return total;
	}

	// 固定随机流，既测命中也测未命中，避免用概率性断言判定掉落。
	private void roll(Mob mob, int odds, boolean success) {
		long stream = 0;
		while ((new java.util.Random(stream).nextInt(odds) == 0) != success) stream += 7919;
		Dungeon.seed = stream ^ (0x9E3779B97F4A7C15L * mob.id());
	}

	private void checkGroup(H h, Class<?> type, int odds, Mob... mobs) {
		for (Mob mob : mobs) {
			int before = count(type);
			mob.pos = Arena.c(7, 7);
			mob.alignment = Char.Alignment.ENEMY;
			h.require(AlchemyMaterial.hasSource(mob), mob.getClass().getSimpleName());
			roll(mob, odds, false);
			AlchemyMaterial.drop(mob);
			h.check(count(type) == before, "未命中不掉落 " + mob.getClass().getSimpleName());
			roll(mob, odds, true);
			AlchemyMaterial.drop(mob);
			h.check(count(type) == before + 1, "同组每只怪物命中各掉一份 " + type.getSimpleName());
		}
	}

	public void run(H h) {
		Arena.start(h);
		long seed = Dungeon.seed;
		for (boolean natural : new boolean[]{false, true}) {
			for (Mob mob : new Mob[]{new Grudge(), new HellFiend()}) {
				h.spawn(mob, Arena.c(5, 5));
				h.world("缚魂丝击杀 " + mob.getClass().getSimpleName(), () -> {
					int before = count(SoulThread.class);
					if (natural) mob.markNaturalSpawn();
					h.require(pending(mob) == natural, "只有自然怪可掉落");
					roll(mob, 10, true);
					for (int i = 0; i < 5 && mob.isAlive(); i++) mob.damage(DamageInfo.trueDamage(500));
					h.check(!mob.isAlive() && !pending(mob) && count(SoulThread.class) == before + (natural ? 1 : 0),
							"同为命中时区分自然和手动生成，死亡只结算一次");
					Dungeon.seed = seed;
				});
			}
		}
		h.world("旧档已有掉落记录也可再次获得", () -> {
			Bundle old = new Bundle();
			LimitedDrops.store(old);
			old.put("MATERIAL_LIFE_DEW", 1);
			old.put("MATERIAL_DRAGON_BLOOD", 1);
			int orbs = LimitedDrops.DRAGON_ORB.count;
			old.put("DRAGON_ORB", 1);
			LimitedDrops.restore(old);
			h.check(LimitedDrops.DRAGON_ORB.dropped(), "不清除其他限定掉落的记录");
			LimitedDrops.DRAGON_ORB.count = orbs;
			h.check(!AlchemyMaterial.hasSource(new Rat()), "非来源怪物照旧");
			checkGroup(h, LifeDew.class, 16,
					new GiantWorm(), new Mayfly(), new WoodSpirit());
			checkGroup(h, SoulThread.class, 10,
					new Grudge(), new HellFiend());
			checkGroup(h, ChargedCoil.class, 10,
					new DM175(), new MD100());
			checkGroup(h, StoneMarrow.class, 12,
					new StoneSpirit(), new Gorgon());
			checkGroup(h, DragonBlood.class, 8,
					new Drake(), new Wyvern());
			checkGroup(h, EmberHeart.class, 12,
					new Phoenix(), new Deviloon(), new FireCrystalFlower());
			Drake drake = new Drake();
			int blood = count(DragonBlood.class);
			drake.pos = Arena.c(7, 7);
			roll(drake, 8, true);
			AlchemyMaterial.drop(drake);
			h.check(count(DragonBlood.class) == blood, "中立亚龙不掉龙血");
			Dungeon.seed = seed;
		});
		GiantWorm summon = h.spawn(new GiantWorm(), Arena.c(8, 9));
		GiantWorm worm = h.spawn(new GiantWorm(), Arena.c(9, 9));
		int before = h.get(() -> count(LifeDew.class));
		h.world("独立召唤与复制怪物", () -> {
			roll(summon, 16, true);
			summon.die(Dungeon.hero);
			h.check(count(LifeDew.class) == before, "召唤物不掉落");
			worm.markNaturalSpawn();
			Bundle state = new Bundle();
			worm.storeInBundle(state);
			GiantWorm clone = new GiantWorm();
			clone.restoreFromBundle(state);
			h.check(!pending(clone) && pending(worm), "分身诅咒不能复制本体资格");
			roll(worm, 16, true);
		});
		h.saveAndReload();
		h.world("读档击杀", () -> {
			Mob original = Dungeon.level.mobs.stream().filter(GiantWorm.class::isInstance).findFirst().get();
			h.require(pending(original), "未击杀时保存资格");
			original.die(Dungeon.hero);
			h.check(!pending(original)
					&& count(LifeDew.class) == before + 1, "原有掉落以外只加一份，死亡后不再有资格");
			Dungeon.seed = seed;
		});
		h.saveAndReload();
		h.check(h.get(() -> count(LifeDew.class) == before + 1), "掉落物重载后仍在");
		GiantWorm next = h.spawn(new GiantWorm(), Arena.c(9, 9));
		h.world("再次击杀同种自然怪物", () -> {
			next.markNaturalSpawn();
			roll(next, 16, true);
			next.die(Dungeon.hero);
			h.check(!pending(next) && count(LifeDew.class) == before + 2, "同种怪物在同一局也可多次掉落");
			Dungeon.seed = seed;
		});
		int checked = 0;
		for (int depth = 2; depth <= 5; depth++) {
			h.gotoLevel(depth, SewerLevel.class);
			checked += h.get(() -> {
				int sources = 0;
				for (Mob mob : Dungeon.level.mobs) {
					if (AlchemyMaterial.hasSource(mob)) {
						h.check(pending(mob), "自然生成已获得掉落资格");
						sources++;
					}
				}
				return sources;
			});
			if (checked > 0) break;
		}
		h.check(checked > 0, "真实建图包含来源怪物");
	}
}
