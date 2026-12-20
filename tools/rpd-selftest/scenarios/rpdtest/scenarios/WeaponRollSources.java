package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Preparation;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Slime;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.damage.MixedDamage;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Jealousy;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gloves;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RoundShield;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class WeaponRollSources implements Scenario {
	public String describe() { return "特殊掷点、减伤重建与来源保留"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.ROGUE);
		Slime slime = h.spawn(new Slime(), Arena.c(10, 9));
		h.world("保留来源和暴击，已结算的伤害不再加成", () -> {
			Hero hero = Dungeon.hero;
			Gloves gloves = new Gloves();
			hero.belongings.setWeapon(gloves);
			hero.STR = 10;
			DamageInfo hit = new DamageInfo(5, DamageType.PHYSICAL, hero, gloves, hero)
					.addFlatModifier(1, "额外伤害").setCritical(true, 2).addFinalAddModifier(2, "固定加成");
			hit.weaponRollEdge = 1;
			int hp = slime.HP;
			slime.damage(hit);
			h.check(hp - slime.HP == 8 && hit.getDamage() == 14 && hit.copy().getDamage() == 14,
					"史莱姆将 14 点伤害减至 8 点，原攻击记录不变，实际扣血 " + (hp - slime.HP));
			DamageInfo fixed = hit.withResolvedDamage(8);
			h.check(fixed.getDamage() == 8 && fixed.getSourceItem() == gloves && fixed.weaponRollEdge == 1
					&& fixed.getFloatingTextIcon() == FloatingText.CRIT, "保留暴击提示和武器极值");
			hit.setMixedDamage(new MixedDamage().add(DamageType.PHYSICAL, 0.75f).add(DamageType.MAGICAL, 0.25f));
			DamageInfo mixed = hit.withResolvedDamage(8);
			h.check(mixed.getDamage() == 8 && mixed.getMixed() != hit.getMixed()
					&& mixed.getMixed().percentAt(0) == 0.75f && mixed.getFloatingTextIcons().length == 2,
					"保留混合伤害的独立成分和图标");
			checkPreparation(h, hero, gloves);
			checkSpecialRolls(h, hero, gloves);
		});
		checkKillSource(h, slime);
	}

	private void checkKillSource(H h, Slime slime) {
		Jealousy jealousy = new Jealousy();
		h.world("用嫉妒武器亲手击杀史莱姆", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.NONE;
			Gloves gloves = new Gloves();
			gloves.enchantment = jealousy;
			hero.belongings.setWeapon(gloves);
			slime.HP = 1;
			hero.attack(slime, 1, 0, Char.INFINITE_ACCURACY);
			h.require(!slime.isAlive(), "本武器造成击杀");
		});
		h.rest(1);
		h.check(h.get(() -> jealousy.jealousy() == 0f), "亲手击杀不增加嫉妒");
		Slime other = h.spawn(new Slime(), Arena.c(11, 10));
		h.world("持有同一武器改用魔法击杀", () -> {
			other.HP = 1;
			other.damage(DamageInfo.of(10, DamageType.MAGICAL, Dungeon.hero, Dungeon.hero));
			h.require(!other.isAlive(), "非武器造成击杀");
		});
		h.rest(1);
		h.check(h.get(() -> Math.abs(jealousy.jealousy() - 0.05f) < 0.0001f), "其他手段击杀仍增加一次嫉妒");
	}

	private void checkPreparation(H h, Hero hero, Gloves gloves) {
		int[] best = new int[100];
		int[] edge = new int[best.length];
		Random.pushGenerator(6501);
		try {
			for (int i = 0; i < best.length; i++) {
				for (int n = 0; n < 3; n++) {
					int damage = hero.damageRoll();
					int roll = gloves.takeRollEdge();
					if (damage > best[i]) {
						best[i] = damage;
						edge[i] = roll;
					}
				}
			}
		} finally {
			Random.popGenerator();
		}
		Random.pushGenerator(6501);
		try {
			for (int i = 0; i < best.length; i++) {
				int damage = Preparation.AttackLevel.LVL_4.damageRoll(hero);
				h.check(damage == Math.round(best[i] * 1.5f) && gloves.takeRollEdge() == edge[i],
						"准备保留最高一次的伤害与箭头 " + i);
			}
		} finally {
			Random.popGenerator();
		}
	}

	private void checkSpecialRolls(H h, Hero hero, Gloves gloves) {
		Random.pushGenerator(1047);
		try {
			hero.skin = HeroClasses.ROGUE_SKIN_GAMBLER;
			int flags = 0;
			for (int i = 0; i < 80; i++) {
				int damage = hero.damageRoll();
				int edge = gloves.takeRollEdge();
				h.check(edge == (damage == 1 ? -1 : damage == 5 ? 1 : 0)
						&& (damage == 1 || damage == 2 || damage == 5), "赌徒的三种结果 " + i);
				flags |= 1 << (edge + 1);
			}
			h.check(flags == 7, "赌徒的高、中、低全部出现");
			hero.skin = 0;
			hero.subClass = HeroSubClasses.LITTLE_KNIGHT;
			hero.talents.get(2).put(Talent.SHIELD_POKE, 1);
			RoundShield shield = new RoundShield();
			hero.belongings.setWeapon(shield);
			flags = 0;
			for (int i = 0; i < 150; i++) {
				int damage = hero.damageRoll();
				int edge = shield.takeRollEdge();
				h.check(damage >= 15 && damage <= 20 && edge == (damage == 15 ? -1 : damage == 20 ? 1 : 0),
						"盾戳按实际戳刺值显示 " + i);
				flags |= 1 << (edge + 1);
			}
			h.check(flags == 7 && shield.takeRollEdge() == 0, "盾戳箭头只对本次有效");
		} finally {
			Random.popGenerator();
		}
	}
}
