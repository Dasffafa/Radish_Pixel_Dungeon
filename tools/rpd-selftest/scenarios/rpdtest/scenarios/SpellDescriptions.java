package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicPoint;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.NonDecayingPoison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.dicemage.spells.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class SpellDescriptions implements Scenario {
	public String describe() { return "骰子法师的消耗、毒芹伤害与半血边界"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.MOONLIGHT);
		Hero hero = Dungeon.hero;
		Rat rat = Arena.dummy(h, Arena.c(12, 10));
		Rat poisoned = Arena.dummy(h, Arena.c(11, 11));
		h.world("准备法术及毒芹", () -> {
			hero.subClass = HeroSubClasses.DICE_MAGE;
			Talent.initSubclassTalents(hero);
			MagicPoint mp = Buff.affect(hero, MagicPoint.class);
			mp.learnSpell(AbyssSpell.class);
			mp.learnSpell(GatherSpell.class);
			mp.addPoints(60);
			Reflect.set(mp, "turnsToClear", 25f);
			Reflect.set(mp, "turnsToRegen", 20f);
			NonDecayingPoison poison = Buff.affect(poisoned, NonDecayingPoison.class).set(7);
			rat.HT = 10;
			rat.HP = 5;
			for (Languages l : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
				Messages.setup(l);
				h.check(new GatherSpell().desc().contains(new GatherSpell().mpCost()
						+ (l == Languages.CHINESE ? "魔力点" : " MP")), l + " 收集消耗");
				h.check(new ProphecySpell().desc().contains("20"), l + " 预知持续时间");
				h.check(poison.desc().contains("3") && !poison.desc().contains("0"), l + " 毒芹每回合3点，未虚构倒计时");
			}
			Messages.setup(Languages.CHINESE);
		});
		MagicPoint mp = hero.buff(MagicPoint.class);
		int before = mp.getIntPoints();
		h.input("收集", () -> new GatherSpell().cast());
		h.waitReady();
		h.check(mp.getIntPoints() == before - 1, "收集实际只消耗1点");
		before = mp.getIntPoints();
		float time = h.now();
		h.input("刚好半血", () -> {
			new AbyssSpell().cast();
			GameScene.handleCell(rat.pos);
		});
		h.waitReady();
		h.check(rat.isAlive() && mp.getIntPoints() == before && h.now() == time, "恰好一半不能处决，不扣费");
		h.world("奇数生命上限，剩余5/11", () -> rat.HT = 11);
		h.input("不足一半", () -> {
			new AbyssSpell().cast();
			GameScene.handleCell(rat.pos);
		});
		h.waitReady();
		h.check(!rat.isAlive() && !mp.offCooldown(AbyssSpell.class), "5/11的敌人可被深渊处决");
		int hp = poisoned.HP;
		h.rest(3);
		h.check(hp - poisoned.HP == 9, "连续三回合中毒伤害相同，实际共 " + (hp - poisoned.HP));
	}
}
