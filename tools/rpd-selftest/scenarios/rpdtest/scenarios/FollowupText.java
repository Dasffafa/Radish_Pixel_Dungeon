package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.FollowupStrikeTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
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
	public String describe() { return "女猎手追加打击、悲伤幽灵闪避与中英文战斗提示"; }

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
		DriedRose.GhostHero ghost = h.spawn(new DriedRose.GhostHero(new DriedRose()), Arena.c(11,9));
		h.world("中英文切换", () -> {
			FollowupStrikeTracker buff = Dungeon.hero.buff(FollowupStrikeTracker.class);
			Messages.setup(Languages.ENGLISH);
			h.check("evaded".equals(ghost.defenseVerb()), "保留悲伤幽灵专用的英文闪避提示");
			h.check(buff.desc().contains(buff.iconTextDisplay()) && !buff.name().contains("追加"), "英文说明保持可用");
			Messages.setup(Languages.CHINESE);
			h.check("追加打击".equals(buff.name()), "切回中文后不使用英文缓存");
			h.check("精准加成".equals(Messages.get(RingOfConcentration.class, "upgrade_stat_name_1")), "精准加成预览中文");
			h.check(Messages.get(Hero.class, "fear_no_melee").contains("恐惧"), "恐惧提示按英雄类查找");
			h.check(Messages.get("actors.hero.definition.subclasses.artificer$readymod.desc").contains("生命上限")
					&& !Messages.get("actors.hero.definition.subclasses.artificer$readymod.desc").contains("闪避"),
					"即用改装与实际增益一致");
			h.check("闪避".equals(ghost.defenseVerb()) && ghost.defenseVerb().equals(rat.defenseVerb()),
					"悲伤幽灵的闪避提示与普通角色一致");
			for (String key : new String[]{"actors.buffs.championenemy$blessed.desc", "actors.buffs.championenemy$growing.desc",
					"actors.buffs.championhero$blessed.desc", "actors.buffs.championhero$blessed.descforshow",
					"actors.buffs.championhero$growing.desc", "actors.buffs.championhero$growing.descforshow",
					"challenges.champion_enemies_desc"}) {
				String desc = Messages.get(key);
				h.check(desc.contains("闪避") && !desc.contains("躲避"), "精英属性统一使用闪避 " + key);
			}
			ghost.defenseSkill = Char.INFINITE_EVASION;
			h.check(!rat.attack(ghost), "悲伤幽灵闪避近战攻击");
		});
		h.frames(5);
		h.screenshot("ghost-evasion");
	}
}
