package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.DualDuelDaggers;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Seeking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Seeking.SeekingBuff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoBuff;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class SeekingBow implements Scenario {
	public String describe() { return "追寻短弓锁定命中时的主手，跨回合、存读档、切换同名武器与近战追击"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		int cell = Arena.c(15, 10);
		Rat rat = Arena.dummy(h, cell);
		Rat other = Arena.dummy(h, Arena.c(10, 14));
		h.world("命中与标记", () -> {
			Hero hero = Dungeon.hero;
			SpiritBow bow = hero.belongings.getItem(SpiritBow.class);
			bow.enchant(new Seeking());
			Sword sword = new Sword();
			hero.belongings.weapon = sword;
			Reflect.set(hero, "attackSkill", Char.INFINITE_ACCURACY);
			h.check(!hero.canAttack(rat), "射击前不能用短兵器隔空攻击");
			Buff.affect(hero, MagicImmune.class, 5f);
			h.check(hero.shoot(rat, bow.knockArrow()) && rat.buff(SeekingBuff.class) == null, "魔免时射中不施加标记");
			Buff.detach(hero, MagicImmune.class);
			hero.belongings.weapon = null;
			h.check(hero.shoot(rat, bow.knockArrow()) && rat.buff(SeekingBuff.class) == null, "空手射箭不留下可转移的标记");
			hero.belongings.weapon = sword;
			h.check(hero.shoot(rat, bow.knockArrow()) && hero.canAttack(rat), "箭命中后主手立刻可追击");
			SeekingBuff mark = rat.buff(SeekingBuff.class);
			h.check(mark != null && mark.isBoundWeapon(sword) && mark.left == 20, "标记绑定主手且初始为20回合");
			h.check(!hero.canAttack(other), "未标记目标仍受攻击距离限制");
			hero.belongings.abilityWeapon = new Sword();
			h.check(!hero.canAttack(rat), "不能借另一把同名武器的技能去追击");
			hero.belongings.abilityWeapon = null;
			h.check(hero.shoot(other, bow.altknockArrow()) && hero.canAttack(other) && hero.canAttack(rat),
					"另一种箭也能标记，多个目标互不覆盖");
			hero.talents.get(2).put(Talent.SHARED_ENCHANTMENT, 3);
			mark.left = 2;
			h.check(hero.shoot(rat, new ThrowingKnife()) && hero.canAttack(rat) && mark.isBoundWeapon(sword) && mark.left == 20,
					"联动附魔借用追寻弓时刷新同一把剑的标记");
			Buff.detach(other, SeekingBuff.class);
			h.check(hero.shoot(other, new ThrowingKnife()) && hero.canAttack(other), "联动附魔单独命中也能追击");
			hero.talents.get(2).remove(Talent.SHARED_ENCHANTMENT);
			GameScene.show(new WndInfoItem(bow));
		});
		h.frames(24);
		h.screenshot("seeking-bow");
		h.closeWindows();
		h.rest(1);
		h.check(h.get(() -> Dungeon.hero.canAttack(rat)), "弹药离手后标记仍在");
		h.saveAndReload();
		h.world("读档后同一把武器可继续追击", () -> {
			Hero hero = Dungeon.hero;
			Char target = Actor.findChar(cell);
			h.require(target != null && hero.canAttack(target), "读档后主手仍可攻击标记目标");
			SeekingBuff mark = target.buff(SeekingBuff.class);
			h.check(mark != null && mark.left > 0 && mark.left < 20, "读档不重置计时");
			GameScene.show(new WndInfoBuff(mark));
		});
		h.frames(24);
		h.screenshot("seeking-mark");
		h.closeWindows();
		int hp = h.get(() -> Actor.findChar(cell).HP);
		h.world("确保命中", () -> Reflect.set(Dungeon.hero, "attackSkill", Char.INFINITE_ACCURACY));
		h.tap(cell);
		h.check(h.get(() -> Dungeon.hero.pos == Arena.c(10, 10) && Actor.findChar(cell).HP < hp), "点击五格外的敌人原地挥剑并造成伤害");
		h.world("换下武器", () -> {
			Hero hero = Dungeon.hero;
			Char target = Actor.findChar(cell);
			hero.belongings.weapon = new Sword();
			h.check(!hero.canAttack(target), "换成另一把同名剑不能继承标记");
		});
		h.saveAndReload();
		h.rest(1);
		h.world("换武器后立刻存档不能转移标记", () -> {
			Hero hero = Dungeon.hero;
			Char target = Actor.findChar(cell);
			h.check(target.buff(SeekingBuff.class) == null && !hero.canAttack(target), "存档后不按同名武器错绑");
			Sword melee = (Sword)hero.belongings.weapon;
			melee.enchant(new Seeking());
			melee.proc(hero, target, 1);
			h.check(hero.canAttack(target), "追寻近战武器仍标记自身");
			SeekingBuff mark = target.buff(SeekingBuff.class);
			KindOfWeapon held = hero.belongings.weapon;
			hero.belongings.weapon = null;
			h.check(!hero.canAttack(target), "空手不能追击");
			hero.belongings.weapon = held;
			mark.left = 1;
			mark.act();
			h.check(target.buff(SeekingBuff.class) == null && !hero.canAttack(target), "标记到期恢复原射程");
			hero.belongings.weapon = new DualDuelDaggers();
			SpiritBow bow = hero.belongings.getItem(SpiritBow.class);
			bow.proc(hero, target, 1);
			h.check(hero.canAttack(target), "旧档的近战遗物也能追击");
		});
	}
}
