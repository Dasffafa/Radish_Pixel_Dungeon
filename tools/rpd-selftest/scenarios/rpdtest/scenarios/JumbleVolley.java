package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PinCushion;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;

import rpdtest.H;
import rpdtest.Scenario;

public class JumbleVolley implements Scenario {
	@Override
	public String describe() {
		return "小骑士的左弓连射按出手前已中矢的投掷物总数生效，杂散双转职与月华一致";
	}

	public static class Target extends Rat {
		@Override public int defenseSkill(Char enemy) { return 0; }
		@Override protected boolean act() {
			spend(TICK);
			return true;
		}
	}

	private static void fire(H h, ThrowingKnife knife, Target target) {
		h.use(knife, Item.AC_THROW);
		h.input("左弓连射选格", () -> GameScene.handleCell(target.pos));
		h.waitReady();
	}

	private static int stuck(Target target) {
		PinCushion pins = target.buff(PinCushion.class);
		return pins == null ? 0 : pins.getStuckItems().stream().mapToInt(i -> i.quantity()).sum();
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.JUMBLE, "RPDTEST");
		Hero hero = h.get(() -> Dungeon.hero);
		Target target = h.spawn(new Target(), h.heroPos() + 3);
		h.world("杂散持有小骑士转职与一级左弓连射", () -> {
			target.HP = target.HT = 1000;
			hero.subClass = HeroSubClasses.JUMBLE;
			hero.jumbleFirst = HeroSubClasses.LITTLE_KNIGHT;
			hero.jumbleSecond = HeroSubClasses.HACKER;
			hero.talents.get(2).put(Talent.LEFT_BOW_RAPID, 1);
		});
		ThrowingKnife stack = new ThrowingKnife();
		stack.level(1);
		stack.quantity(9);
		ThrowingKnife knife = h.give(stack);
		for (int i = 0; i < 4; i++) {
			int before = h.get(() -> stuck(target));
			float time = h.now();
			fire(h, knife, target);
			h.checkFatal(h.get(() -> stuck(target) == before + 1), "本次命中新增一件中矢物品");
			h.check(before < 3 ? h.now() > time : h.now() == time, "一级连射出手前已有 " + before + " 件中矢物品时的耗时");
		}
		h.world("保留天赋但移除小骑士转职", () -> hero.jumbleFirst = HeroSubClasses.CRAFTSMAN);
		float normal = h.now();
		fire(h, knife, target);
		h.check(h.get(() -> stuck(target) == 5) && h.now() > normal, "不持有小骑士转职时不能免费投掷");
		Target fresh = h.spawn(new Target(), h.heroPos() - 3);
		h.world("换月华小骑士与三级左弓连射", () -> {
			fresh.HP = fresh.HT = 1000;
			hero.heroClass = HeroClasses.MOONLIGHT;
			hero.subClass = HeroSubClasses.LITTLE_KNIGHT;
			hero.talents.get(2).put(Talent.LEFT_BOW_RAPID, 3);
		});
		float time = h.now();
		fire(h, knife, fresh);
		h.checkFatal(h.get(() -> stuck(fresh) == 1), "首次投掷命中且投掷物没有损坏");
		h.check(h.now() > time, "目标原本未中矢，首次投掷照常耗时");
		time = h.now();
		fire(h, knife, fresh);
		h.check(h.get(() -> stuck(fresh) == 2) && h.now() == time, "目标已有一件中矢物品，三级连射不耗时");
		h.world("改为二级左弓连射", () -> hero.talents.get(2).put(Talent.LEFT_BOW_RAPID, 2));
		h.checkFatal(h.get(() -> fresh.buff(PinCushion.class).getStuckItems().size() == 1),
				"两把同类飞刀在中矢状态内合并为一叠");
		time = h.now();
		fire(h, knife, fresh);
		h.check(h.get(() -> stuck(fresh) == 3) && h.now() == time, "已有同一叠中的两把飞刀，二级连射不耗时");
	}
}
