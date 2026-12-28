package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HolyLowBurinng;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Brimstone;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;

import rpdtest.H;
import rpdtest.Scenario;

public class BrimstonePower implements Scenario {
	public String describe() { return "狱火刻印抵御点燃时的奥术护盾"; }

	public void run(H h) {
		Arena.start(h);
		h.world("逐次点燃并比较实际屏障", () -> {
			Hero hero = Dungeon.hero;
			hero.belongings.armor().inscribe(new Brimstone());
			h.require(hero.isImmune(Burning.class), "狱火免疫燃烧");
			Buff.affect(hero, Burning.class).reignite(hero);
			h.check(hero.buff(Barrier.class) == null, "无加成不产生屏障");
			RingOfArcana ring = new RingOfArcana();
			ring.level(4);
			hero.belongings.ring = ring;
			ring.activate(hero);
			Buff.affect(hero, Burning.class).reignite(hero);
			Barrier barrier = hero.buff(Barrier.class);
			h.require(barrier != null, "奥术之戒产生屏障");
			int first = barrier.shielding();
			new HolyLowBurinng().reignite(hero);
			int second = barrier.shielding() - first;
			h.check(first == 2 || first == 3, "+4 奥术下正常点燃增加 2~3 点");
			h.check(second == 2 || second == 3, "另一种点燃遵守同一规则");
			barrier.setShield(9);
			Buff.affect(hero, Burning.class).reignite(hero);
			h.check(barrier.shielding() == 10, "仅补到上限");
			barrier.setShield(17);
			new HolyLowBurinng().reignite(hero);
			h.check(barrier.shielding() == 17, "不削减其他来源已给的更高屏障");
			barrier.detach();
			ring.level(0);
			ring.cursed = true;
			Buff.affect(hero, Burning.class).reignite(hero);
			h.check(hero.buff(Barrier.class) == null, "诅咒奥术不产生屏障");
			ring.cursed = false;
			ring.level(4);
			Buff.affect(hero, MagicImmune.class, 5f);
			new Burning().reignite(hero);
			h.check(hero.buff(Barrier.class) == null, "魔免不触发刻印");
		});
	}
}
