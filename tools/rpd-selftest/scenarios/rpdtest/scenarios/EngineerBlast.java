package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.GrenadierBombs;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.ShockBomb;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerBlast implements Scenario {
	@Override
	public String describe() {
		return "点燃状态隔离、伤害来源、半径、冲击波、近身推开和普通投掷不误触";
	}

	private static void use(H h, Bomb bomb, String action, int cell) {
		h.use(bomb, action);
		h.input("投掷到所选格", () -> GameScene.handleCell(cell));
		h.waitReady();
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		Hero hero = h.get(() -> Dungeon.hero);
		int pos = h.heroPos(), width = h.get(() -> Dungeon.level.width());
		h.world("爆破手", () -> {
			hero.HP = hero.HT = 500;
			hero.subClass = HeroSubClasses.GRENADIER;
			Talent.initSubclassTalents(hero);
			hero.talents.get(2).put(Talent.EXPLOSION_PROOF, 1);
		});
		Bomb stack = h.give(new Bomb());
		h.world("三枚普通炸弹", () -> stack.quantity(3));
		Rat rat = h.spawn(new Rat(), pos + 3);
		h.affect(rat, Paralysis.class, 100);
		h.world("固定目标", () -> rat.HP = rat.HT = 500);
		h.check(h.get(() -> GrenadierBombs.explosionDamage(hero, rat, 40, false, false, 0) == 40
				&& GrenadierBombs.explosionDamage(hero, rat, 40, true, true, 0) == 60
				&& GrenadierBombs.explosionDamage(hero, rat, 40, true, true, 2) == 90),
				"保留全职业基数，强化与直接投掷倍数独立");
		h.check(h.get(() -> GrenadierBombs.explosionDamage(hero, hero, 40, false, false, 0) == 40
				&& GrenadierBombs.explosionDamage(hero, hero, 40, true, true, 0) == 30),
				"防爆一级只减免自己的爆炸");
		h.world("满级防爆与临危操作", () -> {
			hero.talents.get(2).put(Talent.EXPLOSION_PROOF, 3);
			hero.talents.get(3).put(Talent.CRITICAL_OPERATION, 2);
		});
		h.check(h.get(() -> GrenadierBombs.explosionDamage(hero, hero, 40, false, false, 0) == 10),
				"两种全局爆炸减免相乘");
		h.use(stack, Bomb.AC_LIGHTTHROW);
		h.input("取消选格", () -> GameScene.cancel());
		h.waitReady();
		use(h, stack, Item.AC_THROW, pos - 2);
		h.check(h.get(() -> stack.quantity() == 2 && Dungeon.level.heaps.get(pos - 2) != null
				&& ((Bomb) Dungeon.level.heaps.get(pos - 2).peek()).fuse == null), "取消点燃后普通投掷仍为未点燃");
		use(h, stack, Bomb.AC_LIGHTTHROW, rat.pos);
		h.check(h.get(() -> stack.quantity() == 1 && rat.HP < 500 && stack.fuse == null
				&& Dungeon.level.heaps.get(pos + 3) == null), "只消耗拆分的一枚，落地即触发");
		Rat edge = h.spawn(new Rat(), pos + 3 + width * 2);
		h.affect(edge, Paralysis.class, 100);
		h.world("一级强化和冲击波", () -> {
			stack.level(1);
			edge.HP = edge.HT = 100;
			hero.talents.get(2).put(Talent.SHOCKWAVE, 1);
		});
		use(h, stack, Bomb.AC_LIGHTTHROW, rat.pos);
		h.check(h.get(() -> edge.HP < 100 && edge.pos == pos + 3 + width * 2), "强化扩大伤害区，不扩大冲击波");
		h.check(h.get(() -> rat.pos == pos + 7), "直击目标被推开四格");
		Rat near = h.spawn(new Rat(), pos - width);
		h.affect(near, Paralysis.class, 100);
		h.world("近身保护", () -> {
			hero.talents.get(2).put(Talent.SHOCKWAVE, 0);
			hero.talents.get(3).put(Talent.CRITICAL_OPERATION, 3);
			near.HT = near.HP = 500;
		});
		ShockBomb special = h.give(new ShockBomb());
		use(h, special, Bomb.AC_LIGHTTHROW, near.pos);
		h.check(h.get(() -> near.pos == pos - width * 3 && near.HP < 500
				&& hero.buff(GrenadierBombs.PushCooldown.class) != null && special.fuse == null),
				"贴身先推两格再结算特殊道具，并进入冷却");
	}
}
