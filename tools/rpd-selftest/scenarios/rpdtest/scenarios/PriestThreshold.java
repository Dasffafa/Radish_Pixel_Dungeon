package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Stamina;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.VitaeBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.Belief;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.RectorSkills;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Bulk;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.YetWand.WandOfCorret;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Annoying;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Stubbornness;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import rpdtest.H;
import rpdtest.Scenario;

public class PriestThreshold implements Scenario {
	public String describe() { return "绝望祷言在四分之一生命的边界生效，技能预览与授予的临时生命和时长一致"; }

	private void cast(H h, int hp, int max, int points, boolean battle, boolean boosted) {
		Hero hero = Dungeon.hero;
		hero.HT = max;
		hero.HP = hp;
		hero.subClass = battle ? HeroSubClasses.BATTLEPREIST : HeroSubClasses.NONE;
		hero.talents.get(1).put(Talent.NOHOPE_LANG, points);
		hero.talents.get(3).put(Talent.VITAE_BOOST, battle ? 1 : 0);
		Buff.detach(hero, Stamina.class);
		Buff.detach(hero, Adrenaline.class);
		Buff.detach(hero, VitaeBuff.class);
		Belief faith = hero.buff(Belief.class);
		faith.credibility = 12;
		String label = hp + "/" + max + " +" + points + (battle ? " 战斗牧师" : " 牧师");
		int smite = boosted ? 30 : 20;
		int health = battle ? (boosted ? 31 : 13) : (boosted ? 24 : 8);
		int stamina = boosted ? 27 : 18;
		h.check(new WandOfCorret().min(0) == smite && new RectorSkills.CORRECT().desc().equals(
				Messages.get(RectorSkills.CORRECT.class, battle ? "desc_plus" : "desc", smite)), label + " 惩戒的面板与实际基础伤害");
		h.check(new RectorSkills.LIGHTIMUEE().desc().equals(Messages.get(RectorSkills.LIGHTIMUEE.class,
				battle ? "desc_plus" : "desc", health, stamina, 4)), label + " 施法前光能面板");
		faith.useSkills(Belief.SkillList.LIGHTIMUEE);
		h.check(faith.credibility == 0 && hero.getVitae() == health, label + " 临时生命实际获得 " + hero.getVitae());
		Stamina buff = hero.buff(Stamina.class);
		h.check(buff != null && buff.visualcooldown() == stamina, label + " 体力充沛应有 " + stamina + " 回合，实际 " + (buff == null ? 0 : buff.visualcooldown()));
		Adrenaline adrenaline = hero.buff(Adrenaline.class);
		h.check(battle ? adrenaline != null && adrenaline.visualcooldown() == 4 : adrenaline == null, label + " 激素涌动");
	}

	public void run(H h) {
		h.newGame(HeroClasses.RECTOR, "RPDTEST");
		h.gotoLevel(9, null);
		h.closeWindows();
		h.world("在原第 8 层核对施放时效果", () -> {
			Dungeon.hero.lvl = 25;
			h.require(Dungeon.floorScalingDepth() == 8, "测试强度为原第八层");
			for (boolean battle : new boolean[]{false, true}) {
				cast(h, 8, 40, 0, battle, false);
				cast(h, 11, 40, 2, battle, false);
				cast(h, 10, 40, 1, battle, true);
				cast(h, 10, 41, 2, battle, true);
				cast(h, 8, 40, 1, battle, true);
			}
			Hero hero = Dungeon.hero;
			hero.HT = 40;
			hero.HP = 10;
			hero.talents.get(1).put(Talent.NOHOPE_LANG, 2);
			hero.buff(Belief.class).credibility = 12;
			hero.buff(Belief.class).useSkills(Belief.SkillList.LIGHTIMUEE);
			h.check(hero.buff(Stamina.class).visualcooldown() == 54 && hero.buff(Adrenaline.class).visualcooldown() == 8,
					"已有正面状态时补足完整持续时间");
			Shortsword weapon = new Shortsword();
			weapon.enchant(new Annoying());
			weapon.cursed = true;
			hero.belongings.weapon = weapon;
			ClothArmor armor = new ClothArmor();
			armor.inscribe(new Bulk());
			hero.belongings.armor = armor;
			Shortsword stubborn = new Shortsword();
			stubborn.enchant(new Stubbornness());
			h.require(stubborn.collect(), "背包有一件顽疾武器");
			Buff.affect(hero, Degrade.class, 10);
			h.require(weapon.hasCurseEnchant() && armor.hasCurseGlyph() && hero.buff(Degrade.class) != null,
					"同时存在武器诅咒、护甲诅咒刻印和降级");
			h.check(new RectorSkills.CLEAN().desc().contains("200"), "净化在施放前显示强化效果");
			hero.buff(Belief.class).credibility = 15;
			hero.buff(Belief.class).useSkills(Belief.SkillList.CLEAN);
			h.check(hero.buff(Light.class) != null && hero.buff(Light.class).cooldown() == 200
					&& hero.buff(Bless.class) != null && hero.buff(Bless.class).cooldown() == 40,
					"恰好四分之一生命时强化净化生效");
			h.check(!weapon.cursed && !weapon.hasCurseEnchant() && !armor.hasCurseGlyph() && hero.buff(Degrade.class) == null,
					"净化解除绑定、诅咒附魔、诅咒刻印和降级");
			h.check(stubborn.enchantment instanceof Stubbornness && ((Stubbornness) stubborn.enchantment).isRemoveOnce(),
					"顽疾按一次驱邪结算");
		});
	}
}
