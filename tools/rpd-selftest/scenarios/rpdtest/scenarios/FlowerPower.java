package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower.CrystalPower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RipperDemon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Scorpio;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.watabou.noosa.particles.Emitter;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class FlowerPower implements Scenario {
	@Override public String describe() { return "火晶之力随入场、读档、腐化、放逐和最后一朵花消失而更新"; }

	private void check(H h, Char ch, boolean expected, String label) {
		Emitter embers = Reflect.get(ch.sprite, "crystalPower");
		h.check(ch.buffs(CrystalPower.class).size() == (expected ? 1 : 0)
				&& (embers != null && embers.on) == expected, label + "，增益和粒子一致");
	}

	@Override public void run(H h) {
		Arena.start(h);
		RipperDemon first = h.spawn(new RipperDemon(), Arena.c(11, 10));
		Char rat = Arena.dummy(h, Arena.c(12, 11));
		h.world("增幅前", () -> {
			first.state = first.PASSIVE;
			check(h, first, false, "无花");
		});
		FireCrystalFlower far = h.spawn(new FireCrystalFlower(), Arena.c(1, 1));
		Scorpio later = h.spawn(new Scorpio(), Arena.c(13, 10));
		h.world("跨视野和后入场", () -> {
			far.state = far.PASSIVE;
			later.state = later.PASSIVE;
			check(h, far, false, "花本身");
			check(h, rat, false, "非恶魔");
			check(h, first, true, "已有的恶魔");
			check(h, later, true, "后来的恶魔");
			Buff.detach(first, CrystalPower.class);
			check(h, first, true, "普通驱散无效");
		});
		Mimic chest = new Mimic();
		chest.setLevel(5);
		h.spawn(chest, Arena.c(14, 11));
		h.world("拟态怪露馅", () -> {
			h.require(chest.alignment == Char.Alignment.NEUTRAL, "仍在伪装");
			check(h, chest, false, "增幅不泄露宝箱伪装");
			chest.damage(DamageInfo.trueDamage(1));
			h.require(chest.alignment == Char.Alignment.ENEMY, "受击现身");
			check(h, chest, true, "现身当回合获得增幅");
		});
		h.frames(32);
		h.screenshot("crystal-power");
		h.saveAndReload();
		FireCrystalFlower near = h.spawn(new FireCrystalFlower(), Arena.c(8, 11));
		h.world("多朵与阵营", () -> {
			Char demon = Actor.findChar(first.pos);
			Char scorpio = Actor.findChar(later.pos);
			check(h, demon, true, "读档后再加一朵不叠层");
			Buff.affect(scorpio, Corruption.class);
			check(h, scorpio, false, "恶魔转为友军");
			((FireCrystalFlower) Actor.findChar(far.pos)).banish();
			check(h, demon, true, "一朵放逐后还有一朵");
			Buff.affect(near, Corruption.class);
			check(h, demon, false, "最后一朵转为友军");
			check(h, scorpio, true, "友方花只为友方恶魔提供增幅");
			check(h, Actor.findChar(chest.pos), false, "拟态怪的增幅也一并移除");
		});
		h.saveAndReload();
		FireCrystalFlower last = h.spawn(new FireCrystalFlower(), Arena.c(9, 12));
		h.world("最后一朵凋零", () -> {
			Char demon = Actor.findChar(first.pos);
			Char scorpio = Actor.findChar(later.pos);
			check(h, demon, true, "新花重新生效");
			Buff.detach(scorpio, CrystalPower.class);
			check(h, scorpio, true, "读档后双方光环共存且仍无法驱散");
			last.die(Dungeon.hero);
			check(h, demon, false, "最后一朵死亡");
			check(h, scorpio, true, "敌方花消失不影响友方");
			((FireCrystalFlower) Actor.findChar(near.pos)).banish();
			check(h, scorpio, false, "友方最后一朵放逐后失效");
		});
	}
}
