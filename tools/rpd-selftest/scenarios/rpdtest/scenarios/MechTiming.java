package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.YetWand.HolyLand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HeadCleaver;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class MechTiming implements Scenario {
	public String describe() { return "同刻机甲技能、预热引信与普通行动的顺序，开舱斩首与奖励"; }

	private static DwarfMech mech() { return find(DwarfMech.class); }

	private static void arm() {
		mech().aggro(Dungeon.hero);
		Reflect.set(Dungeon.hero, "defenseSkill", 0);
		Buff.prolong(mech(), DwarfMech.BombCooldown.class, 20);
		Buff.prolong(mech(), DwarfMech.GunCooldown.class, 20);
		Buff.prolong(mech(), DwarfMech.ShellCooldown.class, 20);
	}

	private static PrimedBomb due(int cell, int count) {
		PrimedBomb bomb = new PrimedBomb();
		bomb.pos = cell;
		Reflect.set(bomb, "payload", PrimedBomb.Payload.FLASH);
		Reflect.set(bomb, "fuse", count);
		GameScene.add(bomb, 1);
		bomb.buff(PrimedBomb.Fuse.class).time = mech().time;
		return bomb;
	}

	// 两次取相同种子的第一个随机数，预先选定 1% 阈值两侧的攻击。
	private static void cleave(DwarfMech boss, float min, float max) {
		HeadCleaver sword = new HeadCleaver();
		for (long seed = 0; seed < 10000; seed++) {
			Random.pushGenerator(seed);
			float roll = Random.Float();
			Random.popGenerator();
			if (roll < min || roll >= max) continue;
			Random.pushGenerator(seed);
			try {
				sword.proc(Dungeon.hero, boss, 15);
			} finally {
				Random.popGenerator();
			}
			return;
		}
		throw new AssertionError("未找到指定斩首概率区间");
	}

	@Override
	public void run(H h) {
		MechBattle.enter(h);
		int start = h.get(() -> mech().pos);
		int w = h.get(() -> Dungeon.level.width());
		move(h, start+5*w);
		h.world("同刻勾爪与闪光弹", () -> {
			arm();
			Buff.detach(mech(), DwarfMech.HookCooldown.class);
			due(start+w+1, 2);
		});
		advance(h, 1);
		h.require(h.get(() -> pending(mech()).equals("HOOK") && find(PrimedBomb.class).remaining() == 1
				&& mech().time == find(PrimedBomb.class).buff(PrimedBomb.Fuse.class).time), "勾爪出手与引爆同时到期");
		h.saveAndReload();
		advance(h, 1);
		h.check(h.get(() -> Dungeon.hero.pos == start+w && Dungeon.hero.buff(Blindness.class) != null),
				"先拉入三格内，再被闪光弹致盲");
		h.screenshot("flash");

		for (int distance : new int[]{1,3}) {
			h.world("恢复视野", () -> Buff.detach(Dungeon.hero, Blindness.class));
			MechBattle.reenter(h);
			move(h, start + distance*w);
			h.setHeroHP(2000, 2000);
			int before = h.get(() -> Dungeon.hero.HP);
			h.world("背后炸弹先于普通行动", () -> {
				arm();
				// 隔离击杀后的升级和最大生命重算，避免把升级回血算成有无普攻。
				mech().EXP = 0;
				mech().HP = 1;
				due(start-w, 1);
			});
			advance(h, 1);
			h.check(h.get(() -> Dungeon.hero.HP == before && Actor.findChar(start) == null
					&& !Dungeon.level.locked && items(KingsCrown.class) == 1),
					distance == 1 ? "先炸毁机甲，不额外普攻" : "先炸毁机甲，不能先移动躲开");
		}

		h.world("清除闪光影响", () -> Buff.detach(Dungeon.hero, Blindness.class));
		MechBattle.reenter(h);
		h.world("多枚引信同刻到期", () -> {
			arm();
			due(start-2*w, 3);
			due(start+2*w+2, 3);
			// 在引信与机甲同刻时改变地形，查出普通行动恢复时重复触发的回合开始效果。
			Actor.addDelayed(new Actor() {
				{ actPriority = MOB_PRIO - 1; }
				@Override protected boolean act() {
					Level.set(start, Terrain.HOLY_LAND);
					remove(this);
					return true;
				}
			}, mech().cooldown());
		});
		advance(h, 1);
		h.check(h.get(() -> mech().pos != start && mech().cooldown() == 0
				&& Dungeon.level.mobs.stream().filter(PrimedBomb.class::isInstance)
				.map(PrimedBomb.class::cast).filter(b -> b.remaining() == 2).count() == 2),
				"引信各减一次，机甲仍在同一刻移动一次");
		h.check(h.get(() -> Dungeon.level.map[start] == Terrain.HOLY_LAND
				&& mech().buff(HolyLand.MobSlowSpeed.class) == null), "等待引信后不重复判断脚下圣地");
		h.world("斩首者命中机甲", () -> {
			DwarfMech m = mech();
			cleave(m, 0f, 0.01f);
			h.check(m.HP == m.HT && Char.hasProp(m, Char.Property.HEADLESS), "机舱闭合时斩首无效");
			// 550点经机甲递减后实扣250点，恰好开舱。
			hit(m, 550);
			cleave(m, 0.01f, 0.02f);
			h.check(m.exposed() && m.HP == 750 && !Char.hasProp(m, Char.Property.HEADLESS),
					"机舱打开后仍适用首领的1%判定");
		});
		h.saveAndReload();
		h.world("读档后斩首", () -> {
			DwarfMech m = mech();
			cleave(m, 0f, 0.01f);
			h.check(!m.isAlive() && !Dungeon.level.locked && items(KingsCrown.class) == 1
					&& Dungeon.level.mobs.stream().noneMatch(PrimedBomb.class::isInstance),
					"斩首击杀正常开门、发放王冠并清场");
		});
	}
}
