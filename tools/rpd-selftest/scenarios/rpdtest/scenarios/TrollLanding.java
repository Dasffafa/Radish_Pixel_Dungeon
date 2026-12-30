package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rector.LastPrayer;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.HeroicLeap;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DemonWind;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.WarriorArmor;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoMob;
import rpdtest.H;
import rpdtest.Scenario;

/** 真实护甲技、检视与长墙后的妖风，专查不止一格的目标。 */
public class TrollLanding implements Scenario {
	public String describe() { return "大跳与祷告不钻进部件，妖风不会提前穿墙命中"; }

	@Override
	public void run(H h) {
		TrollArena.start(h);
		h.world("暂停常规施法", TrollArena::hold);
		h.examine(TrollArena.arena().anchor(1)-3);
		h.check(h.findWindow(WndInfoMob.class) != null, "放大镜点部件左下角仍能查看左手");
		h.closeWindows();
		jump(h, new HeroicLeap());
		jump(h, new LastPrayer());
		h.placeHero(TrollArena.c(10,13));
		Rat behind = Arena.dummy(h, TrollArena.c(9,10));
		Rat edge = Arena.dummy(h, TrollArena.c(17,10));
		h.world("八格厚书架和折返点", () -> {
			TrollGodLevel a = TrollArena.arena();
			for (int x = 1; x <= 8; x++) h.require(a.placeShelf(TrollArena.c(x,10)), "长墙 " + x);
			h.require(a.placeShelf(TrollArena.c(18,10)), "折返点的书架");
			DemonWind.summon(TrollArena.c(1,10), 1);
			h.check(behind.HP == 500 && edge.HP == 500, "召唤瞬间不穿越八格偷打");
		});
		h.rest(2);
		h.check(h.get(() -> behind.HP == 500 && edge.HP == 500), "前两回合尚未穿完八格书架");
		h.saveAndReload();
		h.rest(1);
		h.check(h.get(() -> Actor.findChar(TrollArena.c(9,10)).HP == 250), "第三回合穿过目标一次，落点不重叠");
		h.rest(3);
		h.check(h.get(() -> Actor.findChar(TrollArena.c(17,10)) != null
				&& Actor.findChar(TrollArena.c(17,10)).HP == 250), "折返前只有一次坠落");
		h.rest(1);
		h.check(h.get(() -> Actor.findChar(TrollArena.c(17,10)) == null), "回程再次经过时才结算第二次");
	}

	private void jump(H h, ArmorAbility ability) {
		h.placeHero(TrollArena.c(7,5));
		WarriorArmor armor = new WarriorArmor();
		armor.charge = 100;
		h.world("设置护甲技", () -> {
			Dungeon.hero.armorAbility = ability;
			Dungeon.hero.talents.get(3).put(Talent.BODY_SLAM, 4);
		});
		h.input("使用 " + ability.name(), () -> ability.use(armor, Dungeon.hero));
		h.selectCell(TrollArena.arena().anchor(0));
		h.check(h.heroPos() == TrollArena.c(9,1) && h.get(() -> Dungeon.level.passable[Dungeon.hero.pos]),
				ability.name() + " 回退到部件外最近的空地 " + h.heroPos());
	}
}
