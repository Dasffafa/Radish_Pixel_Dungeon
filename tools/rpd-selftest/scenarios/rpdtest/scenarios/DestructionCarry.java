package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfDestruction;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfDestruction.Destruction;
import rpdtest.H;
import rpdtest.Scenario;

public class DestructionCarry implements Scenario {
	public String describe() { return "破灭的零头跨读档，双戒不重复结算"; }

	public void run(H h) {
		Arena.start(h);
		int pos = Arena.c(9, 10);
		Rat first = Arena.dummy(h, pos);
		h.world("保存前", () -> {
			Hero hero = Dungeon.hero;
			RingOfDestruction ring = new RingOfDestruction();
			hero.belongings.ring = ring;
			ring.activate(hero);
			Dungeon.observe();
			hero.HP = 100;
			first.HP = 366;
			hero.buff(Destruction.class).act();
			h.check(first.HP == 356 && hero.HP == 100, "首次灼烧 10，余 0.98，反伤余 0.5");
			ring.level(10);
			h.check(ring.statsInfo().contains("3%") && !ring.statsInfo().contains("13%"), "未鉴定只显示基础值");
			ring.identify();
			h.check(ring.statsInfo().contains("13%") && ring.upgradeStat2(11).equals("14%")
					&& ring.upgradeStat1(11).equals("5%"), "鉴定与升级预览");
			ring.level(0);
		});
		h.saveAndReload();
		h.world("读档与双戒", () -> {
			Hero hero = Dungeon.hero;
			Rat rat = (Rat) Actor.findChar(pos);
			Dungeon.observe();
			hero.buff(Destruction.class).act();
			h.check(rat.HP == 345 && hero.HP == 99, "读档后 10.68 加 0.98 结算 11，合计反伤 1");
			RingOfDestruction other = new RingOfDestruction();
			hero.belongings.misc = other;
			other.activate(hero);
			rat.HP = 100;
			for (Destruction tick : hero.buffs(Destruction.class)) tick.act();
			h.check(rat.HP == 96, "两枚零级每回合合计灼烧一次 4%");
			Buff.prolong(hero, MagicImmune.class, 5);
			for (Destruction tick : hero.buffs(Destruction.class)) tick.act();
			h.check(rat.HP == 96, "魔法免疫停用戒指");
			Buff.detach(hero, MagicImmune.class);
			rat.HP = 274;
			for (Destruction tick : hero.buffs(Destruction.class)) tick.act();
			h.check(rat.HP == 263 && hero.HP == 99, "双戒读档前两侧都有零头");
		});
		h.saveAndReload();
		h.world("双戒恢复顺序", () -> {
			Hero hero = Dungeon.hero;
			Rat rat = (Rat) Actor.findChar(pos);
			for (Destruction tick : hero.buffs(Destruction.class)) tick.act();
			h.check(rat.HP == 252 && hero.HP == 98, "双戒换加载顺序时仍保留两侧零头");
		});
	}
}
