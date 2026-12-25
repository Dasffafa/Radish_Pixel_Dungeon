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
	public String describe() { return "六种材料仅限自然怪物，分组限量、分身、死亡与读档"; }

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

	private void checkGroup(H h, Class<?> type, LimitedDrops limit, int odds, Mob... mobs) {
		int before = count(type);
		for (Mob mob : mobs) {
			mob.pos = Arena.c(7, 7);
			mob.alignment = Char.Alignment.ENEMY;
			h.require(AlchemyMaterial.hasSource(mob), mob.getClass().getSimpleName());
			roll(mob, odds, false);
			AlchemyMaterial.drop(mob);
			h.check(!limit.dropped() && count(type) == before, "未命中不占用上限");
			roll(mob, odds, true);
			AlchemyMaterial.drop(mob);
			before++;
			h.check(limit.dropped() && count(type) == before, "命中掉落一份 " + type.getSimpleName());
			for (Mob other : mobs) {
				roll(other, odds, true);
				AlchemyMaterial.drop(other);
			}
			h.check(count(type) == before, "同组怪物不重复掉落");
			limit.count = 0;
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
					h.check(!mob.isAlive() && count(SoulThread.class) == before + (natural ? 1 : 0)
							&& LimitedDrops.MATERIAL_SOUL_THREAD.dropped() == natural, "同为命中时区分自然和手动生成");
					LimitedDrops.MATERIAL_SOUL_THREAD.count = 0;
					Dungeon.seed = seed;
				});
			}
		}
		h.world("全部来源与共享上限", () -> {
			h.check(!AlchemyMaterial.hasSource(new Rat()), "非来源怪物照旧");
			checkGroup(h, LifeDew.class, LimitedDrops.MATERIAL_LIFE_DEW, 16,
					new GiantWorm(), new Mayfly(), new WoodSpirit());
			checkGroup(h, SoulThread.class, LimitedDrops.MATERIAL_SOUL_THREAD, 10,
					new Grudge(), new HellFiend());
			checkGroup(h, ChargedCoil.class, LimitedDrops.MATERIAL_CHARGED_COIL, 10,
					new DM175(), new MD100());
			checkGroup(h, StoneMarrow.class, LimitedDrops.MATERIAL_STONE_MARROW, 12,
					new StoneSpirit(), new Gorgon());
			checkGroup(h, DragonBlood.class, LimitedDrops.MATERIAL_DRAGON_BLOOD, 8,
					new Drake(), new Wyvern());
			checkGroup(h, EmberHeart.class, LimitedDrops.MATERIAL_EMBER_HEART, 12,
					new Phoenix(), new Deviloon(), new FireCrystalFlower());
			Drake drake = new Drake();
			drake.pos = Arena.c(7, 7);
			roll(drake, 8, true);
			AlchemyMaterial.drop(drake);
			h.check(!LimitedDrops.MATERIAL_DRAGON_BLOOD.dropped(), "中立亚龙不掉龙血");
			Dungeon.seed = seed;
		});
		GiantWorm summon = h.spawn(new GiantWorm(), Arena.c(8, 9));
		GiantWorm worm = h.spawn(new GiantWorm(), Arena.c(9, 9));
		int before = h.get(() -> count(LifeDew.class));
		h.world("独立召唤与复制怪物", () -> {
			roll(summon, 16, true);
			summon.die(Dungeon.hero);
			h.check(count(LifeDew.class) == before && !LimitedDrops.MATERIAL_LIFE_DEW.dropped(), "召唤物不掉落");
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
			h.check(!pending(original) && LimitedDrops.MATERIAL_LIFE_DEW.dropped()
					&& count(LifeDew.class) == before + 1, "原有掉落以外只加一份，死亡后不再有资格");
			Dungeon.seed = seed;
		});
		h.saveAndReload();
		h.check(LimitedDrops.MATERIAL_LIFE_DEW.dropped() && h.get(() -> count(LifeDew.class) == before + 1),
				"已用次数和地面材料均能保存");
		h.world("旧档缺少进度", () -> {
			LimitedDrops.restore(new Bundle());
			h.check(!LimitedDrops.MATERIAL_LIFE_DEW.dropped(), "旧档默认未掉落");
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
