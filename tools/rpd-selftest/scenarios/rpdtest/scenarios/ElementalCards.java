package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultBossElemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultBossElemental.ElementalForm;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.SoulRend;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import java.util.ArrayList;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ElementalCards implements Scenario {
	public String describe() { return "巨型元素区分投掷卡牌与近战，保留电光近战反击"; }

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.CARDTRICKSTER, "RPDTEST");
		h.world("清除普通敌人", () -> {
			for (Mob mob : new ArrayList<>(Dungeon.level.mobs)) {
				mob.destroy();
				if (mob.sprite != null) mob.sprite.killAndErase();
			}
		});
		int x = Dungeon.level.width()/2, y = Dungeon.level.height()/2;
		h.fillTerrain(x-4, y-4, x+4, y+4, Terrain.EMPTY);
		int center = y * Dungeon.level.width() + x;
		h.placeHero(center);
		h.setHeroHP(300, 300);
		VaultBossElemental boss = h.spawn(new VaultBossElemental(), center + 3);
		Hero hero = Dungeon.hero;
		h.world("电光形态，固定命中", () -> {
			boss.setElementalForm(ElementalForm.SHOCK);
			boss.state = boss.PASSIVE;
			Reflect.set(boss, "defenseSkill", 0);
		});
		for (CardType type : new CardType[]{CardType.BLANK, CardType.ATTACK}) {
			Card card = new Card(type, 12);
			h.world("抽到 " + type, () -> hero.cardDeck.held = card);
			int hp = hero.HP;
			h.input("远处投掷 " + type, () -> CardEffects.play(hero, card, boss.pos));
			h.waitReady();
			h.check(hero.HP == hp, type + " 投掷不触发电光近战反击，实际扣血 " + (hp - hero.HP));
			h.check(hero.cardDeck.held != card && !hero.belongings.attackingWithCard, "消耗一次并还原攻击状态");
		}
		h.world("对照三形态受击结果", () -> {
			Card card = new Card(CardType.BLANK);
			for (ElementalForm form : new ElementalForm[]{ElementalForm.FIRE, ElementalForm.FROST, ElementalForm.SHOCK}) {
				boss.setElementalForm(form);
				boss.HP = boss.HT;
				DamageInfo hit = new DamageInfo(20, DamageType.PHYSICAL, hero, null, card);
				boss.damage(hit);
				int expected = form == ElementalForm.FIRE ? 30 : form == ElementalForm.FROST ? 5 : 20;
				h.check(hit.getBaseDamage() == expected, form + " 投掷基础结算 " + hit.getBaseDamage() + "/" + expected);
			}
			int hp = hero.HP;
			boss.defenseProc(hero, 4);
			h.check(hero.HP < hp, "近战仍会被电击");
		});
		h.world("夺灵附伤不重复计算形态抗性或弱点", () -> {
			SoulRend rend = new SoulRend();
			Sword sword = new Sword();
			for (ElementalForm form : new ElementalForm[]{ElementalForm.FIRE, ElementalForm.FROST, ElementalForm.SHOCK}) {
				boss.setElementalForm(form);
				boss.HP = boss.HT = 500;
				boss.damage(new DamageInfo(20, DamageType.MAGICAL, hero, null, new Object()));
				int expected = form == ElementalForm.FIRE ? 5 : form == ElementalForm.SHOCK ? 30 : 20;
				h.check(500 - boss.HP == expected, form + " 其他魔法伤害仍受形态影响");
				boss.HP = 500;
				rend.proc(sword, Dungeon.hero, boss, 100);
				h.check(boss.HP == 490, form + " 近战夺灵应追加10，实际 " + (500-boss.HP));
				boss.HP = 500;
				rend.proc(new ThrowingKnife(), Dungeon.hero, boss, 100);
				h.check(boss.HP == 490, form + " 投掷夺灵应追加10，实际 " + (500-boss.HP));
			}
		});
	}
}
