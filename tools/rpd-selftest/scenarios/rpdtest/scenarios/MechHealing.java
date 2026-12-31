package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.RegrowthBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfHoneyedHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.HealingDart;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class MechHealing implements Scenario {
	@Override public String describe() { return "机甲开盾耗时，驾驶舱内外三种治疗，两种再生炸弹与伤痛难愈"; }

	private int remaining(Char ch) {
		return ch.buff(Healing.class) == null ? 0 : Reflect.get(ch.buff(Healing.class), "healingLeft");
	}

	private void detonate(boolean primed) {
		int cell = Arena.c(11, 10);
		if (primed) {
			PrimedBomb bomb = new PrimedBomb();
			bomb.pos = cell;
			Reflect.set(bomb, "payload", PrimedBomb.Payload.REGROWTH);
			GameScene.add(bomb, 1);
			bomb.detonate();
		} else {
			new RegrowthBomb().explode(cell);
		}
	}

	private void rain(H h, DwarfMech boss, boolean open) {
		Rat rat = Arena.dummy(h, Arena.c(11, 9));
		h.world("恩惠之雨", () -> {
			// 绿弹立即长草，单独清出恩惠之雨所需的视线。
			Level.set(Arena.c(11, 10), Terrain.GRASS);
			Dungeon.observe();
			int hp = boss.HP;
			Hero hero = Dungeon.hero;
			hero.talents.get(0).put(Talent.RAIN_GRACE, 2);
			Buff.detach(hero, Talent.Rain_Grace_Cooldown.class);
			rat.EXP = 0;
			h.require(Dungeon.level.heroFOV[boss.pos], "机甲在视野内");
			rat.die(hero);
			h.check(hero.buff(Talent.Rain_Grace_Cooldown.class) != null && boss.HP == hp + (open ? 2 : 0),
					"恩惠之雨触发，开舱 " + open + "，实回 " + (boss.HP - hp));
		});
	}

	@Override public void run(H h) {
		Arena.start(h);
		DwarfMech mech = h.spawn(new DwarfMech(), Arena.c(12, 10));
		Rat ally = Arena.dummy(h, Arena.c(10, 11));
		h.world("关闭驾驶舱", () -> {
			mech.state = mech.PASSIVE;
			mech.HP = 900;
			ally.alignment = Char.Alignment.ALLY;
			h.check(Char.hasProp(mech, Char.Property.LARGE), "机甲属于巨大单位");
			new HealingDart().proc(Dungeon.hero, mech, 1);
			h.check(remaining(mech) == 0, "治疗飞镖无法治疗铁甲");
			new ElixirOfHoneyedHealing().shatter(mech.pos);
			h.check(remaining(mech) == 0, "圣愈蜜药无法治疗铁甲");
			detonate(false);
			detonate(true);
			h.check(mech.HP == 900 && remaining(mech) == 0, "两种再生弹均不能治疗铁甲");
		});
		rain(h, mech, false);
		h.world("开盾只推迟机甲本体", () -> {
			float when = mech.time;
			float hook = mech.buff(DwarfMech.HookCooldown.class).time;
			mech.damage(DamageInfo.of(10, DamageType.BURNING_STATUS, Dungeon.hero, new Burning()));
			h.check(mech.time == when + 1 && mech.shielding() == 50 && mech.buff(DwarfMech.HookCooldown.class).time == hook,
					"开盾只占用一回合，不延长勾爪冷却");
			hit(mech, 250);
			h.require(mech.exposed(), "破甲进入检修");
			new HealingDart().proc(Dungeon.hero, mech, 1);
			h.check(remaining(mech) == 530, "开舱允许治疗飞镖");
			new ElixirOfHoneyedHealing().shatter(mech.pos);
			h.check(remaining(mech) == 814, "开舱允许圣愈蜜药");
			Buff.detach(mech, Healing.class);
		});
		rain(h, mech, true);
		h.world("比较实际回复总量及每回合回复", () -> {
			Hero hero = Dungeon.hero;
			hero.HT = ally.HT = 100;
			for (boolean challenge : new boolean[]{false, true}) {
				if (challenge) Dungeon.challenges |= Challenges.DAMAGE_NO;
				else Dungeon.challenges &= ~Challenges.DAMAGE_NO;
				for (boolean primed : new boolean[]{false, true}) {
					hero.HP = ally.HP = 10;
					mech.HP = 600;
					DwarfMech.Shredded pressure = Buff.affect(hero, DwarfMech.Shredded.class);
					Buff.affect(hero, Poison.class).set(5);
					Buff.affect(mech, Poison.class).set(5);
					Buff.affect(mech, Weakness.class, 5f);
					Buff.affect(mech, Blindness.class, 5f);
					h.require(mech.buff(Poison.class) != null && mech.buff(Weakness.class) != null, "确实挂有负面效果");
					detonate(primed);
					h.check(hero.buff(DwarfMech.Shredded.class) == pressure && pressure != null
							&& hero.buff(Poison.class) == null, "再生炸弹解毒但保留巨兽威压，预热 " + primed);
					int expected = (challenge ? 18 : 94) / (primed ? 2 : 1);
					h.check(remaining(hero) == expected && remaining(ally) == (primed ? 47 : 94),
							"伤痛难愈 " + challenge + " 预热 " + primed + "，英雄 " + remaining(hero) + "，盟友 " + remaining(ally));
					h.check(remaining(mech) == 80 && mech.HP == 600 && mech.buff(Poison.class) == null
							&& mech.buff(Weakness.class) == null && mech.buff(Blindness.class) == null,
							"机甲缺 400 血时获得 80 点持续治疗并立即净化");
					hero.buff(Healing.class).act();
					mech.buff(Healing.class).act();
					h.check(hero.HP == 10 + (challenge ? 1 : Math.round(0.25f * expected))
							&& mech.HP == 620 && remaining(mech) == 60, "按药剂节奏回复，机甲没有瞬回");
				}
			}
		});
		h.saveAndReload();
		h.check(h.get(() -> remaining(find(DwarfMech.class)) == 60 && find(DwarfMech.class).exposed()),
				"读档保留检修和剩余的持续治疗");
	}
}
