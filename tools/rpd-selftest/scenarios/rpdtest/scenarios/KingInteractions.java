package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MercuryBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.KingAltars;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfMight;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfTenacity;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.Artificer;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.KingRituals.*;
import static rpdtest.scenarios.RegionBossSupport.*;

// 只隔离结算路径，完整波次和实际调度仍由 KingWaves 验证。
public class KingInteractions implements Scenario {
	public String describe() { return "棱光镜像最终消散、皇家守卫持装、水银与真实智能戒指对王座屏障的影响"; }

	@Override public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "KINGEDGE");
		h.setHeroHP(4000, 4000);
		enter(h);
		advance(h, 1);
		h.world("棱光镜像在祭坛上受致命伤", () -> {
			PrismaticImage ally = new PrismaticImage();
			ally.duplicate(Dungeon.hero, 1);
			put(ally, free(true));
			hit(ally, 5000);
			int before = value("sacrifices"), pending = value("pendingBones");
			for (int i = 0; i < 4; i++) Reflect.call(ally, "act", new Class<?>[0]);
			h.check(before == 0 && pending == 0 && value("sacrifices") == 0 && value("pendingBones") == 0
					&& Dungeon.level.mobs.contains(ally), "仍能救回的镜像没有计入献祭");
			Reflect.call(ally, "act", new Class<?>[0]);
			h.check(!Dungeon.level.mobs.contains(ally) && value("sacrifices") == 1 && value("pendingBones") == 1,
					"第五拍后确认死亡，仅记一份祭品和一个骷髅名额");
		});
		h.world("放置一名受肉卫兵", () -> {
			put(new KingAltars.Guard(), free(false));
		});
		h.saveAndReload();
		Shortsword sword = h.give(new Shortsword());
		h.world("读档后把真武器交给友军卫兵", () -> {
			Dungeon.hero.subClass = HeroSubClasses.ARTIFICER;
			Dungeon.hero.talents.get(2).put(Talent.READY_MODIFICATION, 1);
			KingAltars.Guard guard = find(KingAltars.Guard.class);
			guard.alignment = Char.Alignment.ALLY;
			int before = items(Weapon.class);
			h.check(Artificer.readyModify(Dungeon.hero, guard, sword) && guard.equipment() == sword
					&& items(Weapon.class) == before, "改装换下的受肉武器不会掉落");
		});
		h.saveAndReload();
		h.world("改装武器可取回，装备不影响破盾", () -> {
			KingAltars.Guard guard = find(KingAltars.Guard.class);
			h.check(guard.takeWeapon() instanceof Shortsword && guard.takeWeapon() == null, "玩家交给卫兵的武器只取回一次");
			guard.banish();

			DwarfKing boss = king();
			// 手动重现 Mob.onAdd 对力量戒指的处理，不依赖真实智能随机选装。
			RingOfMight might = new RingOfMight();
			might.activate(boss);
			boss.HP = boss.HT = Math.round(boss.HT * RingOfMight.HTMultiplier(boss));
			hit(boss, 5000);
			int shield = boss.shielding();
			h.check(shield == 300, "普通二阶段按十二枚令牌建盾，实际 " + shield + "，国王生命上限 " + boss.HT);

			Buff.affect(Dungeon.hero, MercuryBuff.class);
			boss.buff(DwarfKing.DKBarrior.class).act();
			h.check(boss.shielding() == shield, "英雄的水银不会令国王的屏障自然增长");
			Buff.detach(Dungeon.hero, MercuryBuff.class);

			RingOfTenacity tenacity = new RingOfTenacity();
			tenacity.activate(boss);
			int previous = boss.shielding();
			for (int i = 0; i < 4; ++i) {
				DwarfKing.DKMonk subject = new DwarfKing.DKMonk();
				put(subject, free(false));
				Buff.affect(subject, DwarfKing.KingDamager.class);
				subject.die(Chasm.class);
			}
			h.check(previous - boss.shielding() == 100, "坚韧戒指不削减四名爪牙的破盾量，实际 " + (previous - boss.shielding()));
			h.check(boss.shielding() <= 200, "首波令牌全部结清后达到下一波阈值，残盾 " + boss.shielding());
		});
	}
}
