package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.FollowupStrikeTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfConcentration;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoBuff;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class FollowupText implements Scenario {
	public String describe() { return "女猎手真实射击后查看追加打击状态，切换语言与读取本地化文本"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		Rat rat = Arena.dummy(h, Arena.c(12,10));
		h.world("追加打击", () -> {
			Messages.setup(Languages.CHINESE);
			Hero hero = Dungeon.hero;
			hero.talents.get(0).put(Talent.FOLLOWUP_STRIKE, 1);
			Reflect.set(hero, "attackSkill", Char.INFINITE_ACCURACY);
			SpiritBow bow = hero.belongings.getItem(SpiritBow.class);
			h.check(hero.shoot(rat, bow.knockArrow()), "女猎手命中");
			FollowupStrikeTracker buff = hero.buff(FollowupStrikeTracker.class);
			h.require(buff != null && buff.object == rat.id(), "记录实际命中目标");
			h.check("追加打击".equals(buff.name()) && buff.desc().contains("近战")
					&& buff.desc().contains(buff.iconTextDisplay() + "回合") && !buff.desc().contains("%"), "中文显示状态与回合数");
			GameScene.show(new WndInfoBuff(buff));
		});
		h.frames(40);
		h.screenshot("followup");
		h.closeWindows();
		h.world("中英文切换", () -> {
			FollowupStrikeTracker buff = Dungeon.hero.buff(FollowupStrikeTracker.class);
			Messages.setup(Languages.ENGLISH);
			h.check(buff.desc().contains(buff.iconTextDisplay()) && !buff.name().contains("追加"), "英文说明保持可用");
			Messages.setup(Languages.CHINESE);
			h.check("追加打击".equals(buff.name()), "切回中文后不使用英文缓存");
			h.check("精准加成".equals(Messages.get(RingOfConcentration.class, "upgrade_stat_name_1")), "精准加成预览中文");
			h.check(Messages.get(Hero.class, "fear_no_melee").contains("恐惧"), "恐惧提示按英雄类查找");
			h.check(Messages.get("actors.hero.definition.subclasses.artificer$readymod.desc").contains("生命上限")
					&& !Messages.get("actors.hero.definition.subclasses.artificer$readymod.desc").contains("闪避"),
					"即用改装与实际增益一致");
		});
	}
}
