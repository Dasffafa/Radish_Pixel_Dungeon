package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Swamp;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wayward;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.watabou.utils.Reflection;
import rpdtest.H;
import rpdtest.Scenario;

public class EnchantmentText implements Scenario {

	public String describe() { return "附魔、刻印与诅咒的物品名、图鉴名、效果和元素打击说明"; }

	static boolean readable(String text, boolean chinese) {
		return text != null && !text.trim().isEmpty() && !text.contains(Messages.NO_TEXT_FOUND)
				&& !text.contains("%s") && !text.contains("%d") && !text.contains("%%")
				&& (!chinese || text.matches("(?s).*[一-龥].*"));
	}

	private static void checkLanguage(H h, Languages language) {
		Messages.setup(language);
		boolean chinese = language == Languages.CHINESE;
		for (Class<?>[] group : new Class<?>[][]{Enchantment.common, Enchantment.uncommon,
				Enchantment.rare, Enchantment.curses, {Blocking.class, Blooming.class, Elastic.class,
				Kinetic.class, Lucky.class, Unstable.class, WetEnchantment.class,
				Survival.class, Jealousy.class, Reversal.class}}) {
			for (Class<?> type : group) {
				Enchantment e = (Enchantment) Reflection.newInstance(type);
				String id = language + " " + type.getSimpleName();
				h.check(readable(e.name(), chinese) && e.name("Sword").contains("Sword"), id + " 武器名与附魔名");
				h.check(readable(e.desc(), chinese), id + " 附魔说明");
				h.check(readable(Messages.get(e, "elestrike_desc"), chinese), id + " 元素打击");
			}
		}
		for (Class<?>[] group : new Class<?>[][]{Glyph.common, Glyph.uncommon, Glyph.rare, Glyph.curses}) {
			for (Class<?> type : group) {
				Glyph g = (Glyph) Reflection.newInstance(type);
				h.check(readable(g.name(), chinese) && g.name("Mail").contains("Mail")
						&& readable(g.desc(), chinese), language + " " + type.getSimpleName() + " 护甲名与刻印说明");
			}
		}
		checkMarks(h, language);
		String turns = Integer.toString((int) Weakness.DURATION);
		h.check(Talent.WET_ENCHANT.desc().contains(turns) && new WetEnchantment().desc().contains(turns),
				language + " 濡湿附魔和天赋都使用虚弱的实际时长");
	}

	private static void checkMarks(H h, Languages language) {
		boolean chinese = language == Languages.CHINESE;
		Clash.ClashMark clash = new Clash.ClashMark();
		clash.left = 2;
		Seeking.SeekingBuff seeking = new Seeking.SeekingBuff();
		seeking.left = 7.5f;
		Reaping reaping = new Reaping();
		Sword scythe = new Sword();
		scythe.enchant(reaping);
		Rat rat = new Rat();
		rat.HP = 1;
		for (int i = 0; i < 6; i++) reaping.proc(scythe, Dungeon.hero, rat, 1);
		Insight.MindEyeTracker eye = new Insight.MindEyeTracker();
		eye.critChance = 15;
		eye.critDamage = 0.1f + 0.2f;
		Overwrite.OverwriteMark mark = new Overwrite.OverwriteMark();
		mark.floor = 27;
		mark.extendDuration(3);
		h.check(readable(clash.desc(), chinese) && clash.desc().contains("50%") && clash.desc().contains("2"),
				language + " 交锋显示倍率和剩余回合");
		h.check(readable(seeking.desc(), chinese) && seeking.desc().contains("7.5"), language + " 追寻显示半回合");
		h.check(readable(reaping.weaponDesc(), chinese) && scythe.info().contains("6/10")
				&& !reaping.desc().contains("6/10") && Dungeon.hero.buff(Reaping.ReapingTracker.class) == null,
				language + " 只有武器显示收割层数");
		h.check(readable(eye.desc(), chinese) && eye.desc().contains("+15%") && eye.desc().contains("+0.3")
				&& !eye.desc().contains("0.30"), language + " 心眼显示实际加成");
		h.check(readable(mark.desc(), chinese) && mark.desc().contains("27")
				&& mark.desc().contains(mark.iconTextDisplay()), language + " 覆写显示记录伤害和剩余回合");

		for (Buff buff : new Buff[]{clash, seeking, eye, mark, new Pulse.PulseBoost(),
				new Distortion.Distorted(), new Crystal.Crystallized(), new Meteor.MeteorBuff(),
				new Blocking.BlockBuff(), new Kinetic.ConservedDamage(), new Swamp.Waterlogged(),
				new Viscosity.DeferedDamage(), new Wayward.WaywardBuff()}) {
			h.check(readable(buff.name(), chinese) && readable(buff.desc(), chinese),
					language + " " + buff.getClass().getSimpleName() + " 状态名称与说明");
		}

		Sword sword = new Sword();
		sword.identify();
		Dungeon.hero.belongings.weapon = sword;
		for (Enchantment e : new Enchantment[]{new Eclipse(), new Blazing(), new WetEnchantment()}) {
			sword.enchant(e);
			String desc = new ElementalStrike().desc();
			h.check(readable(desc, chinese) && desc.contains(Messages.get(e, "elestrike_desc")),
					language + " 元素打击 " + e.name());
		}
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.WARRIOR);
		h.world("对照图鉴和物品名", () -> {
			checkLanguage(h, Languages.CHINESE);
			checkLanguage(h, Languages.ENGLISH);
			Messages.setup(Languages.CHINESE);
			h.check(new Midas().desc().contains("50"), "点金注明单次上限");
			h.check(new Harmony().desc().contains("力量需求"), "协调按力量需求而非阶级");
			h.check(new Seeking().desc().contains("20"), "追寻注明标记上限");
			h.check(!new Lamp().desc().contains("更容易被"), "明灯没有额外暴露惩罚");
			h.check(new WetEnchantment().name().equals(Talent.WET_ENCHANT.title()), "濡湿名称一致");
			Sword sword = new Sword();
			Eclipse eclipse = new Eclipse();
			sword.enchant(eclipse);
			String general = eclipse.desc();
			h.check(sword.info().contains(general) && sword.name().contains("日蚀"), "未鉴定武器显示图鉴中的日蚀说明");
			sword.identify();
			h.check(sword.info().contains(Messages.get(eclipse, "active_desc", "20")), "已鉴定背包武器显示日蚀的基础倍率");
			sword.level(4);
			h.check(sword.info().contains(Messages.get(eclipse, "active_desc", "28")) && eclipse.desc().equals(general),
					"背包日蚀跟随武器等级，图鉴始终保留通用说明");
			GameScene.show(new WndInfoItem(sword));
		});
		h.frames(24);
		h.screenshot("eclipse");
		h.closeWindows();
	}
}
