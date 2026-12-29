package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.BlazingFury;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Seeking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class ArcanaReach implements Scenario {
	public String describe() { return "炽炎火径、追寻时限与结晶易伤的增幅和存读档"; }

	private static int fire(int x, int y) { return Blob.volumeAt(Arena.c(x, y), Fire.class); }

	private static Rat target() { return (Rat) Actor.findChar(Arena.c(11, 10)); }

	@Override
	public void run(H h) {
		Arena.start(h);
		Arena.dummy(h, Arena.c(11, 10));
		Rat north = Arena.dummy(h, Arena.c(10, 9));
		Rat west = Arena.dummy(h, Arena.c(9, 10));
		Rat south = Arena.dummy(h, Arena.c(10, 11));
		h.fillTerrain(10, 14, 10, 14, Terrain.WALL);
		h.world("不戴、四级、高等级、撞墙", () -> {
			Hero hero = Dungeon.hero;
			Sword sword = new Sword();
			sword.identify();
			hero.belongings.setWeapon(sword);
			sword.enchant(new BlazingFury());
			sword.proc(hero, target(), 10);
			h.check(fire(14, 10) > 0 && fire(15, 10) == 0, "无戒指最远三格");
			RingOfArcana ring = new RingOfArcana();
			ring.level(4);
			hero.belongings.ring = ring;
			ring.activate(hero);
			sword.proc(hero, north, 10);
			h.check(fire(10, 5) > 0 && fire(10, 4) == 0, "四级戒指火径延至四格");
			h.check(sword.enchantment.weaponDesc().contains("3"), "未鉴定时只显示基础长度");
			sword.enchant(new Crystal());
			for (int i = 0; i < 64 && west.buff(Crystal.Crystallized.class) == null; i++) sword.proc(hero, west, 10);
			Crystal.Crystallized hidden = west.buff(Crystal.Crystallized.class);
			h.check(hidden != null && !hidden.desc().contains("%") && hidden.finalMultiply(100, new DamageInfo(100)) > 1.3f,
					"未鉴定时已生效，状态不显示具体易伤比例");
			sword.enchant(new BlazingFury());
			ring.identify();
			ring.level(12);
			sword.proc(hero, west, 10);
			sword.proc(hero, south, 10);
			h.check(fire(4, 10) > 0 && fire(3, 10) == 0 && sword.enchantment.weaponDesc().contains("5"), "高等级至多五格");
			h.check(fire(10, 13) > 0 && fire(10, 14) == 0 && fire(10, 15) == 0, "遇墙停止");
			sword.enchant(new Seeking());
			sword.proc(hero, target(), 10);
			h.check(target().buff(Seeking.SeekingBuff.class).left == 30, "高等级追寻上限三十回合");
			ring.level(4);
			sword.proc(hero, target(), 10);
			h.check(target().buff(Seeking.SeekingBuff.class).left == 26 && sword.enchantment.weaponDesc().contains("26"),
					"重新命中按当时强度刷新");
			sword.enchant(new Crystal());
			Random.pushGenerator(1);
			try {
				for (int i = 0; i < 32 && target().buff(Crystal.Crystallized.class) == null; i++) sword.proc(hero, target(), 10);
			} finally {
				Random.popGenerator();
			}
			Crystal.Crystallized c = target().buff(Crystal.Crystallized.class);
			h.require(c != null, "结晶已触发");
			float p = RingOfArcana.enchantPowerMultiplier(hero);
			h.check(Math.abs(c.finalMultiply(100, new DamageInfo(100)) - (1f + 0.15f * p)) < 0.0001f
					&& c.desc().contains("33.6%") && sword.enchantment.weaponDesc().contains("33.6%"), "结晶期间的易伤按施加时强度计算");
			ring.level(0);
		});
		h.saveAndReload();
		h.world("读档再延长标记", () -> {
			Seeking.SeekingBuff mark = target().buff(Seeking.SeekingBuff.class);
			h.check(mark != null && mark.left == 26 && mark.isBoundWeapon(Dungeon.hero.belongings.equippedWeapon()),
					"追寻时限与绑定武器均保存");
			Rat westRat = (Rat) Actor.findChar(Arena.c(9, 10));
			h.check(!westRat.buff(Crystal.Crystallized.class).desc().contains("%"), "重载不会泄露施加时未知的增幅");
			mark.left -= 2;
			mark.extendDuration(10);
			h.check(mark.left == 26, "延长不突破施加时长");
			Crystal.Crystallized c = target().buff(Crystal.Crystallized.class);
			h.check(c != null && Math.abs(c.finalMultiply(100, new DamageInfo(100)) - 1.33595f) < 0.0001f,
					"改戒指等级后读档不追溯改写结晶强度");
			h.check(new Crystal.Crystallized().finalMultiply(100, new DamageInfo(100)) == 1.15f, "旧状态默认仍加一成半");
		});
	}
}
