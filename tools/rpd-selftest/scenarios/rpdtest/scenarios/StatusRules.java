package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.Soulstaker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.CardScrollConditioningTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.DeadKnight.Sentence;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech.Shredded;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Gorgon.Petrification;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects.CardGlyphBoost;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class StatusRules implements Scenario {

	public String describe() { return "状态图鉴、战斗实值和卷轴调理的可用次数"; }

	private static int charges() {
		CardScrollConditioningTracker tracker = Dungeon.hero.buff(CardScrollConditioningTracker.class);
		return tracker == null ? 0 : tracker.charges;
	}

	public void run(H h) {
		Arena.start(h);
		h.world("其他英雄获得卷轴调理", () -> Dungeon.hero.talents.get(1).put(Talent.SCROLL_CONDITIONING, 1));
		h.read(h.give(new ScrollOfMagicMapping()));
		h.check(h.get(StatusRules::charges) == 1, "一级读卷轴获得一次加速，实际 " + h.get(StatusRules::charges));
		h.world("提升到二级", () -> Dungeon.hero.talents.get(1).put(Talent.SCROLL_CONDITIONING, 2));
		h.read(h.give(new ScrollOfMagicMapping()));
		h.check(h.get(StatusRules::charges) == 3, "二级再给两次，不额外多给一次，实际 " + h.get(StatusRules::charges));
		h.saveAndReload();
		h.check(h.get(StatusRules::charges) == 3, "读档保留剩余次数");
		Rat rat = Arena.dummy(h, Arena.c(11, 10));
		h.attack(rat.pos);
		h.check(h.get(StatusRules::charges) == 2, "实际挥刀仅消耗一次");
		h.world("图鉴与战斗说明", () -> {
			Hero hero = Dungeon.hero;
			CardScrollConditioningTracker conditioning = hero.buff(CardScrollConditioningTracker.class);
			Sentence sentence = new Sentence();
			Reflect.set(sentence, "damage", 8);
			Petrification stone = new Petrification();
			stone.set(14);
			Shredded shred = new Shredded();
			Reflect.set(shred, "loss", 7);
			Soulstaker hymn = Buff.affect(hero, Soulstaker.class, 13);
			Languages old = Messages.lang();
			try {
				for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
					Messages.setup(lang);
					boolean zh = lang == Languages.CHINESE;
					h.check(!new Sentence().journalDesc().contains("0") && sentence.desc().contains("8"),
							lang + " 余刑图鉴不显示零伤害，实战显示实际加成");
					h.check(stone.journalDesc().contains("100%") && stone.desc().contains("14%")
							&& !stone.journalDesc().contains("14%"), lang + " 石化阈值与进度分开");
					h.check(shred.desc().contains("7") && !shred.journalDesc().contains("7"), lang + " 巨兽威压说明当前损失");
					h.check(conditioning != null && conditioning.desc().contains("2") && !conditioning.journalDesc().contains("2"),
							lang + " 卷轴调理显示剩余次数");
					h.check(hymn.desc().contains("13") && !hymn.journalDesc().contains("13"), lang + " 噬魂咒时长与图鉴分开");
					String glyph = new CardGlyphBoost().setStrength(1.5f).desc();
					h.check(glyph.contains("150%") && glyph.contains(zh ? "原来" : "of its normal"),
							lang + " 刻印倍率按原有强度计");
				}
			} finally {
				Messages.setup(old);
			}
		});
	}
}
