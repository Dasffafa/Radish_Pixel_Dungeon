package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.DesperateAdventurer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.AlchemyMaterial.*;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static com.shatteredpixel.shatteredpixeldungeon.items.AlchemyMaterial.AC_USE;

public class MaterialUse implements Scenario {
	@Override public String describe() { return "凝露止血、缚魂死亡与净化、火晶蕊燃烧和材料消耗"; }

	public static class Target extends Rat {
		int hits;
		@Override public void damage(DamageInfo info) {
			hits++;
			super.damage(info);
		}
	}

	@Override public void run(H h) {
		Arena.start(h);
		Hero hero = Dungeon.hero;
		int flags = Dungeon.challenges;
		h.world("普通图鉴", () -> Dungeon.challenges &= ~Challenges.TEST_MODE);
		int uses = h.get(() -> Catalog.useCount(LifeDew.class));
		DesperateAdventurer witness = h.spawn(new DesperateAdventurer(), Arena.c(5, 10));
		LifeDew dew = h.give(new LifeDew());
		h.world("三滴凝露", () -> {
			witness.state = witness.PASSIVE;
			dew.quantity(3);
			Buff.detach(hero, Regeneration.class);
		});
		float before = h.now();
		h.use(dew, AC_USE);
		h.check(dew.quantity() == 3 && h.now() == before && witness.buff(Adrenaline.class) == null, "满血无流血不浪费");
		h.check(h.get(() -> Catalog.useCount(LifeDew.class)) == uses, "未生效不记使用");
		h.setHeroHP(100, 300);
		h.useAndWait(dew, AC_USE);
		h.check(dew.quantity() == 2 && hero.HP == 102 && h.now() == before+1
				&& witness.buff(Adrenaline.class) != null, "一回合、回两点并触发消耗联动");
		h.world("流血", () -> Buff.affect(hero, Bleeding.class).set(3));
		h.useAndWait(dew, AC_USE);
		h.check(hero.HP == 108 && hero.buff(Bleeding.class) == null && dew.quantity() == 1, "止血时共回六点");
		h.check(h.get(() -> Catalog.useCount(LifeDew.class)) == uses + 2, "连续两次生效记两次使用");
		h.world("测试模式", () -> Dungeon.challenges |= Challenges.TEST_MODE);
		h.world("禁疗", () -> HealingBlocked.block(hero, 8f));
		before = h.now();
		h.use(dew, AC_USE);
		h.check(h.now() == before && hero.belongings.contains(dew), "禁疗无流血不消耗");
		h.world("禁疗中流血", () -> Buff.affect(hero, Bleeding.class).set(2));
		h.useAndWait(dew, AC_USE);
		h.check(hero.HP == 108 && hero.buff(Bleeding.class) == null && !hero.belongings.contains(dew), "禁疗仍可止血");
		h.world("退出测试模式", () -> Dungeon.challenges &= ~Challenges.TEST_MODE);
		h.check(h.get(() -> Catalog.useCount(LifeDew.class)) == uses + 2, "测试模式不用普通图鉴记次");
		int marks = h.get(() -> Catalog.useCount(SoulThread.class));

		SoulThread thread = h.give(new SoulThread());
		EmberHeart ember = h.give(new EmberHeart());
		Rat victim = Arena.dummy(h, Arena.c(13, 10));
		Rat nearby = Arena.dummy(h, Arena.c(14, 10));
		Rat ally = Arena.dummy(h, Arena.c(14, 9));
		h.world("选目标", () -> {
			thread.quantity(3);
			ember.quantity(3);
			ally.alignment = Char.Alignment.ALLY;
		});
		before = h.now();
		h.use(thread, AC_USE);
		h.input("取消缚魂", GameScene::cancelCellSelector);
		h.use(ember, AC_USE);
		h.input("取消点火", GameScene::cancelCellSelector);
		h.use(thread, AC_USE);
		h.check(!h.tryTap(hero.pos), "不能缚魂自己");
		h.use(ember, AC_USE);
		h.check(!h.tryTap(ally.pos), "不能对友军点火");
		h.setTerrain(Arena.c(11, 10), Terrain.WALL);
		h.use(thread, AC_USE);
		h.check(!h.tryTap(victim.pos), "不能隔墙缚魂");
		h.setTerrain(Arena.c(11, 10), Terrain.EMPTY);
		h.use(ember, AC_USE);
		h.check(!h.tryTap(nearby.pos), "不能隔着敌人点火");
		h.check(before == h.now() && thread.quantity() == 3 && ember.quantity() == 3, "取消与选错目标均不消耗");
		h.check(h.get(() -> Catalog.useCount(SoulThread.class)) == marks, "取消或无目标不记次");
		h.useOn(thread, AC_USE, victim.pos);
		h.check(h.get(() -> Catalog.useCount(SoulThread.class)) == marks + 1, "指定目标生效只记一次");
		h.world("恢复开局模式", () -> Dungeon.challenges = flags);
		h.check(victim.buff(BoundSoul.class) != null && thread.quantity() == 2 && h.now() == before+1, "命中后扣一件");
		h.world("净化", () -> Buff.detach(victim, BoundSoul.class));
		h.check(nearby.buff(Terror.class) == null, "净化不是死亡");
		h.useOn(thread, AC_USE, victim.pos);
		h.saveAndReload();
		h.world("存读后杀死目标", () -> {
			Char bound = Dungeon.level.findMob(Arena.c(13, 10));
			Char next = Dungeon.level.findMob(Arena.c(14, 10));
			h.require(bound != null && bound.buff(BoundSoul.class) != null, "读档保留缚魂");
			bound.damage(DamageInfo.trueDamage(999, Dungeon.hero));
			Terror terror = next.buff(Terror.class);
			h.check(terror != null && terror.object == Dungeon.hero.id() && terror.cooldown() == 3, "相邻敌人恐惧三回合");
			h.check(Dungeon.level.findMob(Arena.c(14, 9)).buff(Terror.class) == null, "不惊吓友军");
		});
		Target target = h.spawn(new Target(), Arena.c(10, 7));
		h.world("燃烧目标", () -> {
			target.HP = target.HT = 300;
			target.state = target.PASSIVE;
		});
		EmberHeart fire = Dungeon.hero.belongings.getItem(EmberHeart.class);
		h.useOn(fire, AC_USE, target.pos);
		Burning burning = target.buff(Burning.class);
		h.require(burning != null && fire.quantity() == 2, "首次使用点燃");
		float left = Reflect.get(burning, "left");
		int hits = target.hits;
		h.useOn(fire, AC_USE, target.pos);
		h.check(fire.quantity() == 1 && target.hits-hits == 3 && Reflect.<Float>get(burning, "left") == left-1,
				"额外两次灼烧加正常一跳，只过一回合");
		h.world("第一跳致死", () -> target.HP = 1);
		hits = target.hits;
		h.useOn(fire, AC_USE, target.pos);
		h.check(target.hits == hits+1 && !target.isAlive() && !Dungeon.hero.belongings.contains(fire), "目标死后停止");
	}
}
