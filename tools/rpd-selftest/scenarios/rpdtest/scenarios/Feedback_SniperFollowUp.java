package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SnipersMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.watabou.noosa.Game;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class Feedback_SniperFollowUp implements Scenario {
	public static class Dummy extends Rat {
		@Override
		public int defenseSkill(Char enemy) { return 0; }
	}

	public String describe() { return "狙击手投掷命中后点击追击，验证三种强化状态的追击与标记回收"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		Hero hero = Dungeon.hero;
		SpiritBow bow = h.get(() -> hero.belongings.getItem(SpiritBow.class));
		Dummy target = new Dummy();
		target.HP = target.HT = 500;
		target.state = target.PASSIVE;
		h.spawn(target, Arena.c(13, 10));
		h.world("转职狙击手", () -> hero.subClass = HeroSubClasses.SNIPER);
		for (Weapon.Augment augment : Weapon.Augment.values()) {
			ThrowingStone stone = h.give(new ThrowingStone());
			h.world("设置弓强化", () -> bow.augment = augment);
			h.input("投石命中", () -> stone.cast(hero, target.pos));
			h.waitReady();
			h.frames(5);
			h.require(h.get(() -> ActionIndicator.action instanceof SnipersMark
					&& hero.buff(SnipersMark.class).object == target.id()), "投掷产生追击标记 " + augment);
			int hp = target.HP;
			h.input("点击追击按钮", () -> Reflect.call(Reflect.get(Game.scene(), "action"), "onClick", new Class<?>[0]));
			h.waitReady();
			h.frames(5);
			h.check(h.get(() -> target.HP < hp), "追击造成伤害 " + augment);
			h.check(h.get(() -> !bow.sniperSpecial && hero.buff(SnipersMark.class) == null
					&& ActionIndicator.action == null && hero.ready), "追击后回收标记并恢复操作 " + augment);
		}
	}
}
