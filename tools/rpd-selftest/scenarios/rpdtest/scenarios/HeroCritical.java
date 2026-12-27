package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfExperience;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfConcentration;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfTenacity;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Radish;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CircleSword;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;

import java.io.IOException;

import rpdtest.H;
import rpdtest.Scenario;

public class HeroCritical implements Scenario {
	@Override
	public String describe() {
		return "英雄暴击随等级和集中之戒实时变化，魔免、穿脱和旧档不残留加成";
	}

	private static void stats(H h, String step, int level, float chance, float multiplier) {
		h.world(step, () -> {
			Hero hero = Dungeon.hero;
			h.require(hero.lvl == level, "英雄等级为 " + level);
			h.check(hero.critSkill() == chance && hero.baseCritSkill() == chance,
					step + " 暴击率预期 " + chance + "%，实际 " + hero.critSkill() + "%");
			h.check(hero.critDamage() == multiplier && hero.baseCritDamage() == multiplier,
					step + " 暴击倍率预期 " + multiplier + "，实际 " + hero.critDamage());
		});
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		stats(h, "开局", 1, 5f, 1.5f);
		h.drink(h.give(new PotionOfExperience()));
		stats(h, "未戴戒指升级", 2, 5.5f, 1.5f);

		RingOfConcentration ring = h.give(new RingOfConcentration());
		h.world("强化集中之戒", () -> ring.level(4));
		h.use(ring, RingOfConcentration.AC_EQUIP);
		h.waitReady();
		h.require(h.get(() -> ring.isEquipped(Dungeon.hero)), "已装备 +4 集中之戒");
		stats(h, "戴上戒指", 2, 30.5f, 2f);
		h.use(ring, RingOfConcentration.AC_UNEQUIP);
		h.waitReady();
		stats(h, "同级卸下戒指", 2, 5.5f, 1.5f);
		h.use(ring, RingOfConcentration.AC_EQUIP);
		h.waitReady();
		h.drink(h.give(new PotionOfExperience()));
		stats(h, "戴戒指升级", 3, 31f, 2f);
		h.world("获得魔法免疫", () -> Buff.prolong(Dungeon.hero, MagicImmune.class, 5f));
		stats(h, "魔免期间", 3, 6f, 1.5f);
		h.world("解除魔法免疫", () -> Buff.detach(Dungeon.hero, MagicImmune.class));
		stats(h, "魔免结束", 3, 31f, 2f);
		RingOfTenacity constant = h.give(new RingOfTenacity());
		h.use(constant, RingOfTenacity.AC_EQUIP);
		h.waitReady();
		stats(h, "恒定之戒压制随机暴击", 3, 0f, 2f);
		h.world("双戒同时魔免", () -> Buff.prolong(Dungeon.hero, MagicImmune.class, 5f));
		stats(h, "双戒失效", 3, 6f, 1.5f);
		h.world("魔免也解除恒定对实战暴击的限制", () -> {
			KindOfWeapon weapon = Dungeon.hero.belongings.weapon;
			Dungeon.hero.belongings.weapon = new CircleSword();
			h.check(RingOfTenacity.attackMultiplier(Dungeon.hero) == 1f, "轮刃的恒定加成也在魔免期间暂停");
			Dungeon.hero.belongings.weapon = weapon;
			Radish.GlobalCritChance bonus = Buff.affect(Dungeon.hero, Radish.GlobalCritChance.class);
			bonus.critChance = 100;
			h.check(AttackBundle.rollCritical(Dungeon.hero, new Rat(), 10).critical, "实战能正常随机暴击");
			Buff.detach(Dungeon.hero, MagicImmune.class);
			h.check(!AttackBundle.rollCritical(Dungeon.hero, new Rat(), 10).critical, "魔免结束，压制再次生效");
			bonus.detach();
		});
		h.use(constant, RingOfTenacity.AC_UNEQUIP);
		h.waitReady();

		h.world("模拟升到三级后仍保存二级暴击率的旧档", () -> {
			try {
				Dungeon.saveAll();
				String file = GamesInProgress.gameFile(GamesInProgress.curSlot);
				Bundle game = FileUtils.bundleFromFile(file);
				game.getBundle("hero").put("crit", 30.5f);
				FileUtils.bundleToFile(file, game);
			} catch (IOException e) {
				throw new AssertionError(e);
			}
			InterlevelScene.mode = InterlevelScene.Mode.CONTINUE;
			Game.switchScene(InterlevelScene.class);
		});
		h.waitReady();
		h.closeWindows();
		stats(h, "读入旧档", 3, 31f, 2f);
		RingOfConcentration restored = h.get(() -> Dungeon.hero.belongings.getItem(RingOfConcentration.class));
		h.require(restored != null && h.get(() -> restored.isEquipped(Dungeon.hero)), "读档后仍装备集中之戒");
		h.use(restored, RingOfConcentration.AC_UNEQUIP);
		h.waitReady();
		stats(h, "卸下戒指", 3, 6f, 1.5f);
		h.saveAndReload();
		stats(h, "卸下后再次读档", 3, 6f, 1.5f);
	}
}
