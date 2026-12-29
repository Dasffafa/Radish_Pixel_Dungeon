package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Sewage;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DemonEgg;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.TrollGod;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual.Cast;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual.Skill;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import java.util.HashSet;
import java.util.Set;

public class TrollBrood implements Scenario {
	public String describe() { return "身躯损血、额外产卵、孵化和污水"; }

	static void hit(TrollGod part, int n) {
		part.damage(DamageInfo.of(n, DamageType.TRUE, Dungeon.hero, Dungeon.hero));
	}

	static int count(boolean eggs) {
		int n = 0;
		for (Mob m : Dungeon.level.mobs) {
			if (eggs ? m instanceof DemonEgg : DemonEgg.hatchling(m)) n++;
		}
		return n;
	}

	@Override
	public void run(H h) {
		TrollArena.start(h);
		h.world("每损失四百生命额外施放一次", () -> {
			TrollArena.hold();
			TrollArena.clock().time = Actor.now();
			TrollGod body = TrollArena.arena().part(0);
			int[] timers = Reflect.get(TrollArena.clock(), "cooldown");
			Buff.affect(body, Barrier.class).setShield(50);
			// 真实伤害会穿盾，此处用可被护盾吸收的魔法伤害。
			body.damage(DamageInfo.of(449, DamageType.MAGICAL, Dungeon.hero, Dungeon.hero));
			h.check(body.HP == 801 && TrollArena.pending().isEmpty(), "护盾吸收不计作损血");
			hit(body, 401);
			h.require(TrollArena.pending().size() == 2, "一击跨过两条产卵线");
			Set<Integer> unique = new HashSet<>();
			for (Cast cast : TrollArena.pending()) {
				h.check(cast.skill == Skill.EGGS && cast.targets.length == 5, "初始每组五枚");
				for (int cell : cast.targets) h.check(unique.add(cell) && Actor.findChar(cell) == null
						&& Dungeon.level.passable[cell], "卵位空闲且不重复 " + cell);
			}
			h.check(timers[0] == 1000, "额外产卵不占常规冷却");
		});
		h.frames(6);
		h.screenshot("eggs-warn");
		h.rest(1);
		h.require(h.get(() -> count(true) == 10 && count(false) == 0), "十枚卵落地");
		h.frames(8);
		h.screenshot("eggs");
		h.world("打破其中一枚", () -> {
			for (Mob egg : Dungeon.level.mobs) if (egg instanceof DemonEgg) {
				h.check(egg.HT == 35 && egg.defenseSkill == 0 && Char.hasProp(egg, Char.Property.DEMONIC),
						"卵为恶魔，35 生命、零闪避");
				egg.die(Dungeon.hero);
				break;
			}
		});
		h.rest(1);
		h.check(h.get(() -> count(true) == 9 && count(false) == 0), "第一回合尚未孵化");
		h.saveAndReload();
		h.rest(1);
		h.world("破壳时机", () -> {
			h.check(count(true) == 0 && count(false) == 9, "第二回合孵化，已打破的卵不再孵化");
			Set<Integer> positions = new HashSet<>();
			for (Mob m : Dungeon.level.mobs) if (DemonEgg.hatchling(m)) {
				h.check(positions.add(m.pos) && Actor.findChar(m.pos) == m && m.maxLvl == -2,
						"孵化物不叠格、不刷经验 " + m.name());
			}
		});
		h.frames(8);
		h.screenshot("hatch");
		h.world("清空孵化物", () -> {
			for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) if (DemonEgg.hatchling(m)) m.banish();
		});
		sewage(h);
	}

	private void sewage(H h) {
		Rat rat = Arena.dummy(h, TrollArena.c(9,10));
		h.world("污水的扩散和治疗", () -> {
			TrollGodLevel a = TrollArena.arena();
			TrollGod body = a.part(0);
			int old = body.HP;
			int shield = TrollArena.c(10,10);
			h.require(a.placeShelf(shield), "隔开左右两侧的气体");
			Cast gas = new Cast();
			gas.skill = Skill.SEWAGE;
			gas.slot = 0;
			gas.targets = new int[]{body.pos, rat.pos, TrollArena.c(16,10)};
			TrollArena.release(gas);
			Sewage sewage = (Sewage)a.blobs.get(Sewage.class);
			h.require(sewage != null && sewage.volume == 1500, "三处各五百");
			Reflect.call(sewage, "act", new Class<?>[0]);
			h.check(body.HP == old + 3 && body.buff(Ooze.class) == null, "恶魔每回合只回复三点");
			h.check(rat.buff(Ooze.class) != null, "普通单位沾上淤泥");
			h.check(sewage.cur[shield] == 0 && sewage.cur[rat.pos+20] > 0, "书架阻气，空地扩散");
			sewage.fullyClear();
			hit(a.part(1), 600);
			TrollArena.release(gas);
			h.check(sewage.volume == 2250, "失一手后每处七百五十");
			sewage.fullyClear();
			TrollGod hand = a.part(2);
			hand.damage(DamageInfo.of(40, DamageType.MAGICAL, Dungeon.hero, Dungeon.hero));
			h.check(hand.HP >= 560 && hand.HP <= 575 && hand.drRoll() == 0, "右手只有魔防");
			hit(hand, hand.HP);
			h.check(!hand.isAlive() && !a.intact(2), "右手魔防不能抵挡真实伤害");
			TrollArena.release(gas);
			h.check(sewage.volume == 3000 && a.map[shield] == Terrain.BOOKSHELF, "失双手后每处一千，不拆书架");
			h.check(TrollArena.prepare(0, Skill.EGGS).targets.length == 15, "失双手后十五枚卵");
		});
		h.frames(6);
		h.screenshot("sewage");
	}
}
