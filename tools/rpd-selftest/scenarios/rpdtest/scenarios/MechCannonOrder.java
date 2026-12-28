package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.ArrayList;
import java.util.Arrays;

import static rpdtest.scenarios.RegionBossSupport.*;

public class MechCannonOrder implements Scenario {

	public String describe() { return "击退弹锁向与六格上限、无弹先行动、有弹时引信与击退顺序"; }

	private static DwarfMech mech() { return find(DwarfMech.class); }

	private static void place(int pos) {
		mech().pos = pos;
		mech().sprite.place(pos);
		mech().aggro(Dungeon.hero);
	}

	private void aim(H h, int from, int at) {
		move(h, at);
		h.world("只让击退弹可用", () -> {
			place(from);
			Buff.prolong(mech(), DwarfMech.BombCooldown.class, 20);
			Buff.prolong(mech(), DwarfMech.GunCooldown.class, 20);
			Buff.prolong(mech(), DwarfMech.HookCooldown.class, 20);
			Buff.detach(mech(), DwarfMech.ShellCooldown.class);
		});
		advance(h, 1);
		h.require(h.get(() -> pending(mech()).equals("SHELL")), "自然选出击退弹");
		h.world("固定炮弹落点", () -> {
			MechWeapons.shellAt(at);
			Actor cannon = Reflect.get(mech(), "cannon");
			h.check(cannon.time == mech().time && cannon.cooldown() == 0, "预警一回合后，炮弹、英雄与机甲同刻");
		});
	}

	private final ArrayList<String> order = new ArrayList<>();

	public class Probe extends PrimedBomb {
		private final String label;
		Probe(String label, int cell, int count) {
			this.label = label;
			pos = cell;
			Reflect.set(this, "payload", Payload.FIRE);
			Reflect.set(this, "fuse", count);
			GameScene.add(this, 1);
			buff(Fuse.class).time = mech().time;
		}

		@Override public void detonate() {
			order.add(label + ":" + remaining() + ":" + Dungeon.hero.pos + ":" + mech().pos);
			super.detonate();
		}
	}

	@Override
	public void run(H h) {
		MechBattle.enter(h);
		int start = CityBossLevel.throne;
		int w = h.get(() -> Dungeon.level.width());
		int center = start - w;
		int end = start + 5*w;
		aim(h, start - 3*w, center);
		h.world("瞄准左右两边后锁定原点", () -> {
			MechWeapons.shellAt(center-1);
			h.check(mech().sprite.flipHorizontal, "瞄左侧时转向左");
			MechWeapons.shellAt(center+1);
			h.check(!mech().sprite.flipHorizontal, "瞄右侧时转向右");
			MechWeapons.shellAt(center);
			place(start - 3*w + 2);
		});
		h.saveAndReload();
		h.check(h.get(() -> {
			int[] points = Reflect.get(mech(), "points");
			int[] cells = Reflect.get(mech(), "area");
			return points[0] == start - 3*w && cells.length == 9 && (int) Reflect.get(mech(), "aim") == center;
		}), "机甲横移后读档，来向、中心和范围仍锁定");
		h.frames(25);
		h.screenshot("locked");
		int[] beforeImpact = new int[2];
		h.world("记录机甲行动后、击退弹落地前的位置", () -> Actor.add(new Actor() {
			{ actPriority = MOB_PRIO - 1; }
			@Override protected boolean act() {
				beforeImpact[0] = mech().pos;
				beforeImpact[1] = Dungeon.hero.pos;
				remove(this);
				return true;
			}
		}));
		advance(h, 1);
		h.check(h.heroPos() == end && h.get(() -> Dungeon.hero.HP < 2000 && Dungeon.hero.buff(Paralysis.class) == null),
				"从瞄准时的方向正中击退六格，无撞墙麻痹");
		h.check(beforeImpact[0] == start - 2*w + 1 && beforeImpact[1] == center
				&& h.get(() -> mech().pos == start - 3*w + 2 && pending(mech()).equals("null")
				&& Reflect.get(mech(), "cannon") == null), "没有预热炸弹，机甲先斜走到爆区边缘，随后被推回原地");
		h.screenshot("six");

		MechBattle.reenter(h);
		aim(h, start, start + 5*w);
		h.world("炮弹尚未落地时冷却转好", () -> {
			Buff.detach(mech(), DwarfMech.BombCooldown.class);
			Buff.detach(mech(), DwarfMech.GunCooldown.class);
		});
		int hp = h.get(() -> Dungeon.hero.HP);
		advance(h, 1);
		h.check(h.get(() -> pending(mech()).equals("GUN")
				&& Dungeon.level.mobs.stream().noneMatch(PrimedBomb.class::isInstance)
				&& mech().buff(DwarfMech.BombCooldown.class) == null),
				"炮弹落地前不能投预热炸弹，可以先瞄准机枪");
		h.check(h.heroPos() == end && h.get(() -> Dungeon.hero.buff(Paralysis.class) == null
				&& hp - Dungeon.hero.HP <= 36 && Dungeon.hero.HP < hp), "贴墙只受炮弹伤害，不额外受伤或麻痹");
		h.screenshot("gun");

		MechBattle.reenter(h);
		aim(h, start, start + 2*w);
		h.world("一枚自然爆炸，一枚同刻倒数再被炮弹引爆", () -> {
			new Probe("due", start - 4*w, 1);
			new Probe("hit", start + 3*w + 1, 2);
		});
		advance(h, 1);
		h.log("引爆时的倒数、英雄及机甲位置 " + order + " 最终位置 " + h.heroPos() + " " + h.get(() -> mech().pos));
		h.check(order.equals(Arrays.asList("due:0:" + end + ":" + start, "hit:1:" + end + ":" + start)),
				"英雄先退至场边，自然爆炸和计时在前，炮弹后引爆，两次爆炸时机甲尚未移动");
		h.check(h.get(() -> mech().pos == start && mech().HP < mech().HT && mech().time == Dungeon.hero.time
				&& Reflect.get(mech(), "cannon") == null), "机甲前进一步才吃边缘伤害并退回一格，不多耗回合");
		h.screenshot("after-bombs");
	}
}
