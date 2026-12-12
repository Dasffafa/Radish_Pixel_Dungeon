package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StormAttackArrow;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

import rpdtest.H;
import rpdtest.Scenario;

public class HuntressHits implements Scenario {
	@Override
	public String describe() {
		return "疾风骤雨的伤害、三连射与击杀弹回收";
	}

	public static class Target extends Rat {
		int main, extra, loss, bonus, procs, armor, evasion;
		@Override public int defenseSkill(Char enemy) { return evasion; }
		@Override public int drRoll() { return armor; }
		@Override public int defenseProc(Char enemy, int damage) {
			procs++;
			return super.defenseProc(enemy, damage);
		}
		@Override public void damage(DamageInfo info) {
			int before = HP;
			super.damage(info);
			if (info instanceof StormAttackArrow) {
				extra++;
				bonus = before - HP;
			} else {
				main++;
				loss = before - HP;
			}
		}
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.HUNTRESS, "RPDTEST");
		SpiritBow bow = h.get(() -> Dungeon.hero.belongings.getItem(SpiritBow.class));
		h.world("验证弹道学教授的弓与两种箭", () -> {
			int skin = Dungeon.hero.skin;
			try {
				Dungeon.hero.skin = HeroClasses.HUNTRESS_SKIN_PROFESSOR;
				h.check(ItemSpriteSheet.BOXED_CHALK.equals(bow.image())
						&& ItemSpriteSheet.CHALK_TIP.equals(bow.knockArrow().image())
						&& ItemSpriteSheet.CHALK_TIP.equals(bow.altknockArrow().image()),
						"教授使用粉笔盒，普通箭和特殊箭均为粉笔头");
				Dungeon.hero.skin = 0;
				h.check(!ItemSpriteSheet.BOXED_CHALK.equals(bow.image())
						&& !ItemSpriteSheet.CHALK_TIP.equals(bow.knockArrow().image())
						&& !ItemSpriteSheet.CHALK_TIP.equals(bow.altknockArrow().image()),
						"切回初始皮肤不会残留粉笔图标");
			} finally {
				Dungeon.hero.skin = skin;
			}
		});
		Target rat = h.spawn(new Target(), h.heroPos() + 3);
		h.world("设置靶子", () -> rat.HP = rat.HT = 1000);
		float start = h.now();
		for (int n = 1; n <= 4; n++) {
			int rank = n;
			h.world("灵能弓命中", () -> {
				Dungeon.hero.talents.get(0).put(Talent.STORM_ATTACK, rank);
				rat.main = rat.extra = rat.procs = 0;
				Dungeon.hero.shoot(rat, bow.knockArrow());
			});
			h.check(h.get(() -> rat.main == 1 && rat.extra == (rank >= 3 ? 2 : 1)
					&& rat.procs == 1 + rat.extra && rat.bonus == (rank % 2 == 1 ? 1 : Math.round(rat.loss * 0.25f))),
					"疾风骤雨 +" + rank + " 段数、逐段特效和实伤");
		}
		h.check(h.now() == start, "追加箭不推进回合");
		h.world("固定伤害与高护甲", () -> {
			Dungeon.hero.talents.get(0).put(Talent.STORM_ATTACK, 1);
			rat.extra = 0;
			rat.armor = 999;
			Dungeon.hero.shoot(rat, bow.knockArrow());
		});
		h.check(h.get(() -> rat.loss == 0 && rat.extra == 1 && rat.bonus == 1), "主箭被完全格挡，固定伤害仍然生效");
		h.world("主箭未命中", () -> {
			Dungeon.hero.talents.get(0).put(Talent.STORM_ATTACK, 4);
			rat.main = rat.extra = rat.armor = 0;
			rat.evasion = Char.INFINITE_EVASION;
			Dungeon.hero.shoot(rat, bow.knockArrow());
			rat.evasion = 0;
		});
		h.check(h.get(() -> rat.main == 0 && rat.extra == 0), "主箭未命中不追加");
		h.input("狙击轻弓三连射", () -> {
			rat.main = rat.extra = 0;
			bow.augment = Weapon.Augment.SPEED;
			bow.sniperSpecial = true;
			bow.knockArrow().cast(Dungeon.hero, rat.pos);
		});
		h.waitReady();
		h.check(h.get(() -> rat.main == 3 && rat.extra == 2), "三连射只在第一箭触发");
		ThrowingKnife stack = new ThrowingKnife();
		stack.quantity(3);
		ThrowingKnife knife = h.give(stack);
		int count = h.get(knife::quantity);
		h.world("设置相位填充", () -> {
			Dungeon.hero.talents.get(0).put(Talent.PHASE_FILLING, 2);
			rat.extra = 0;
		});
		h.throwAt(knife, h.get(() -> rat.pos));
		h.check(h.get(() -> rat.extra == 0 && knife.quantity() == count - 1), "普通投掷不追加，未击杀时留在目标身上");
		h.world("准备击杀", () -> rat.HP = 1);
		h.throwAt(knife, h.get(() -> rat.pos));
		h.check(h.get(() -> !rat.isAlive() && knife.quantity() == count), "中矢和击杀弹均回收");
		Target fragile = h.spawn(new Target(), h.heroPos() + 3);
		h.world("主箭击杀", () -> {
			fragile.HP = 1;
			bow.augment = Weapon.Augment.NONE;
			Dungeon.hero.shoot(fragile, bow.knockArrow());
		});
		h.check(h.get(() -> !fragile.isAlive() && fragile.procs == 1 && fragile.extra == 0), "主箭击杀后停止追加");
	}
}
