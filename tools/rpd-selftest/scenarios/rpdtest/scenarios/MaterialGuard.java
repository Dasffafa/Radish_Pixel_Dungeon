package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.AlchemyMaterial.*;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoBuff;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static com.shatteredpixel.shatteredpixeldungeon.items.AlchemyMaterial.AC_USE;

public class MaterialGuard implements Scenario {
	public String describe() { return "蓄能线圈的独立破盾、时限、读档，岩髓推拉、主动移动和浮空"; }

	@Override public void run(H h) {
		Arena.start(h);
		int center = h.heroPos();
		int east = center + 1;
		Arena.dummy(h, east);
		Rat ally = Arena.dummy(h, center-1);
		ChargedCoil coil = h.give(new ChargedCoil());
		h.world("线圈与普通护盾", () -> {
			coil.quantity(2);
			ally.alignment = Char.Alignment.ALLY;
			Buff.affect(Dungeon.hero, Barrier.class).setShield(4);
		});
		h.useAndWait(coil, AC_USE);
		h.world("检查单独的护盾", () -> {
			Hero hero = Dungeon.hero;
			CoilShield shield = hero.buff(CoilShield.class);
			h.require(shield != null && shield.shielding() == 12 && coil.quantity() == 1, "初始12点，扣一个线圈");
			Barrier regular = hero.buff(Barrier.class);
			regular.absorbDamage(regular.shielding());
			h.check(shield.shielding() == 12 && !shield.desc().contains("!!!"), "别的护盾被破坏不干扰线圈");
			GameScene.show(new WndInfoBuff(shield));
		});
		h.frames(5);
		h.screenshot("charge");
		h.closeWindows();
		h.saveAndReload();
		h.world("破盾", () -> {
			Hero hero = Dungeon.hero;
			h.require(Actor.findChar(east) != null, "破坏普通盾未震退");
			h.require(hero.buff(CoilShield.class) != null, "线圈盾读档");
			int hp = hero.HP;
			hero.damage(DamageInfo.physicalNoArmor(12, Actor.findChar(east)));
			h.check(hero.buff(CoilShield.class) == null && hero.HP == hp, "精确击穿线圈，无溢出");
		});
		h.rest(1);
		h.check(h.get(() -> Actor.findChar(east+1) instanceof Rat && Actor.findChar(center-1) instanceof Rat),
				"三回合内破盾仅击退相邻敌人一格");
		Arena.dummy(h, center-Arena.W);
		h.useAndWait(Dungeon.hero.belongings.getItem(ChargedCoil.class), AC_USE);
		h.rest(2);
		h.saveAndReload();
		h.world("超时后仍有护盾", () -> {
			Hero hero = Dungeon.hero;
			CoilShield shield = hero.buff(CoilShield.class);
			h.require(shield != null && shield.shielding() > 0, "超过三回合不清盾");
			hero.damage(DamageInfo.physicalNoArmor(shield.shielding(), Actor.findChar(center-Arena.W)));
		});
		h.rest(1);
		h.check(h.get(() -> Actor.findChar(center-Arena.W) instanceof Rat), "读档不重置三回合时限");

		h.useAndWait(h.give(new ChargedCoil()), AC_USE);
		h.world("将护盾转作消耗", () -> {
			CoilShield shield = Dungeon.hero.buff(CoilShield.class);
			shield.absorbDamage(shield.shielding());
		});
		h.rest(1);
		h.check(h.get(() -> Actor.findChar(center-Arena.W) instanceof Rat), "转化和自耗护盾不触发破盾震退");

		StoneMarrow stone = h.give(new StoneMarrow());
		h.world("岩髓", () -> stone.quantity(4));
		h.useAndWait(stone, AC_USE);
		h.saveAndReload();
		Hero hero = Dungeon.hero;
		h.world("站稳防推拉", () -> {
			Ballistica path = new Ballistica(center, center+2*Arena.W, Ballistica.PROJECTILE);
			WandOfBlastWave.throwChar(hero, path, 2, false, true, null);
			WandOfBlastWave.throwFixed(hero, path, 2);
			Guard guard = new Guard();
			guard.pos = center + 3*Arena.W;
			Reflect.set(guard, "enemy", hero);
			boolean pulled = Reflect.call(guard, "chain", new Class<?>[]{int.class}, hero.pos);
			h.check(!pulled && FirmFooting.braced(hero) && !hero.rooted, "守卫无法出钩，岩髓不扎根");
			h.check(!ScrollOfTeleportation.blocksExternalTeleport(hero), "不提供传送免疫");
		});
		h.rest(1);
		h.check(hero.pos == center, "两类冲击波均被阻挡");
		h.tap(center+Arena.W);
		h.check(hero.pos == center+Arena.W && hero.buff(FirmFooting.class) == null, "主动走动立即解除");
		StoneMarrow next = hero.belongings.getItem(StoneMarrow.class);
		h.useAndWait(next, AC_USE);
		h.affect(hero, Levitation.class, 5);
		h.check(hero.buff(FirmFooting.class) == null, "浮空立即解除");
		float now = h.now();
		h.use(next, AC_USE);
		h.check(h.now() == now && next.quantity() == 2, "浮空不浪费岩髓");
		h.world("落地", () -> Buff.detach(hero, Levitation.class));
		h.useAndWait(next, AC_USE);
		h.rest(6);
		h.check(!FirmFooting.braced(hero), "站稳自然结束");
	}
}
