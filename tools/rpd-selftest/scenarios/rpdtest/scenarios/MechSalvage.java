package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb.Payload;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.MetalPart;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Firebomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Flashbang;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.FrostBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.RegrowthBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.plants.Blindweed;
import com.shatteredpixel.shatteredpixeldungeon.plants.Firebloom;
import com.shatteredpixel.shatteredpixeldungeon.plants.Icecap;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.watabou.utils.Random;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import static rpdtest.scenarios.RegionBossSupport.*;

public class MechSalvage implements Scenario {
	public String describe() { return "机甲单弹选位、校准刷新、冰杖拆弹与同场回收上限"; }

	private static Item draw(DwarfMech mech, Payload payload, boolean engineer, int roll) {
		return Reflect.call(mech, "salvage", new Class[]{Payload.class, boolean.class, int.class},
				payload, engineer, roll);
	}

	private void rewards(H h) {
		Class<?>[][] materials = {
				{Firebomb.class, PotionOfLiquidFlame.class, Firebloom.Seed.class},
				{FrostBomb.class, PotionOfFrost.class, Icecap.Seed.class},
				{Flashbang.class, PotionOfInvisibility.class, Blindweed.Seed.class},
				{RegrowthBomb.class, PotionOfHealing.class, Sungrass.Seed.class}
		};
		for (Payload type : Payload.values()) {
			for (boolean engineer : new boolean[]{false, true}) {
				DwarfMech sample = new DwarfMech();
				Class<?>[] row = materials[type.ordinal()];
				for (int roll = 0; roll < 10; roll++) {
					Item item = draw(sample, type, engineer, roll);
					Class<?> expected = roll == 0 ? row[0] : roll == 1 ? Bomb.class : roll == 2 ? row[1]
							: roll == 3 ? row[2] : engineer && roll < 9 ? MetalPart.class : null;
					h.check((item == null ? null : item.getClass()) == expected && (item == null || item.quantity() == 1),
							"回收对应 " + type + " 工程师=" + engineer + " 抽签=" + roll);
				}
			}
		}
	}

	public void run(H h) {
		h.newGame(HeroClasses.ENGINEER, "MECHARENA");
		h.setHeroHP(2000, 2000);
		MechBattle.reenter(h);
		h.world("同场多次拆弹与校准", () -> {
			DwarfMech mech = find(DwarfMech.class);
			int center = Dungeon.hero.pos;
			Random.pushGenerator(9402L);
			try {
				boolean allClose = true, outer = false;
				for (int n = 0; n < 40; n++) {
					List<Integer> cells = Reflect.call(mech, "bombTargets", new Class[]{int.class}, center);
					allClose &= cells.size() == 1 && Dungeon.level.distance(center, cells.get(0)) <= 2;
				}
				h.check(allClose, "单弹阶段限在周围五格见方");
				int ally = center - 6 * Dungeon.level.width();
				List<Integer> first = Reflect.call(mech, "bombTargets", new Class[]{int.class}, ally);
				h.check(first.size() == 1 && Dungeon.level.distance(center, first.get(0)) <= 2,
						"锁定远处的友军时，单弹和退路仍以英雄为中心");
				Reflect.set(mech, "phase", 1);
				for (int n = 0; n < 20; n++) {
					List<Integer> cells = Reflect.call(mech, "bombTargets", new Class[]{int.class}, center);
					for (int cell : cells) outer |= Dungeon.level.distance(center, cell) == 3;
				}
				h.check(outer, "双弹仍能投到第三格");
				List<Integer> pair = Reflect.call(mech, "bombTargets", new Class[]{int.class}, ally);
				h.check(pair.size() == 2 && pair.stream().allMatch(c -> Dungeon.level.distance(ally, c) <= 3),
						"双弹阶段仍围绕攻击目标");
				Reflect.set(mech, "phase", 0);
			} finally {
				Random.popGenerator();
			}
			rewards(h);
			for (int kind = 0; kind <= 4; kind++) {
				for (int n = 0; n < (kind == 4 ? 5 : 3); n++) {
					h.require(draw(mech, Payload.values()[n%4], true, kind) != null, "未超限时可回收 " + kind);
				}
			}
			Buff.append(mech, DwarfMech.Calibration.class, 1);
			Buff.prolong(mech, DwarfMech.LockOn.class, 1);
			mech.attackProc(Dungeon.hero, 0);
			h.check(mech.buffs(DwarfMech.Calibration.class).size() == 2 && mech.baseCritDamage() == 1.9f
					&& mech.buffs(DwarfMech.Calibration.class).stream().allMatch(b -> b.cooldown() == 3f)
					&& mech.buff(DwarfMech.LockOn.class).desc().contains("40%"), "命中后旧层、新层都刷新为三回合");
			mech.time = Actor.now() + 100;
		});
		h.saveAndReload();
		h.world("读取回收上限", () -> {
			DwarfMech mech = find(DwarfMech.class);
			for (int roll = 0; roll <= 9; roll++) h.check(draw(mech, Payload.REGROWTH, true, roll) == null,
					"满额后不补抽且重载不重置 " + roll);
		});
		h.rest(2);
		h.check(h.get(() -> find(DwarfMech.class).baseCritDamage() == 1.9f), "两回合后最先命中的一层仍在");
		h.rest(1);
		h.world("三回合清空并结算", () -> {
			DwarfMech mech = find(DwarfMech.class);
			h.check(mech.buff(DwarfMech.LockOn.class) == null && mech.buffs(DwarfMech.Calibration.class).isEmpty(),
					"三回合后图标和效果同时消失");
			int count = items(MetalPart.class);
			MechBattle.strikeTo(0);
			h.check(items(KingsCrown.class) == 1 && items(MetalPart.class) == count+5,
					"工程师另获五个零件，不占拆弹掉落");
		});
		h.saveAndReload();
		h.check(h.get(() -> items(KingsCrown.class) == 1 && items(MetalPart.class) == 5), "重载不重复结算");
	}
}
