package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.HeroDefinition;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.TalentSet;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import rpdtest.H;
import rpdtest.Scenario;

public class TalentRanks implements Scenario {
	@Override public String describe() { return "中英文天赋按实际等级逐段显示并标出重要效果"; }

	private static void collect(Set<Talent> result, HeroDefinition definition) {
		TalentSet set = definition.talents();
		if (set != null) {
			for (Talent[] tier : new Talent[][]{set.getTier1(), set.getTier2(), set.getTier3(), set.getTier4()}) {
				if (tier != null) Collections.addAll(result, tier);
			}
		}
		for (ArmorAbility ability : definition.armorAbilities()) Collections.addAll(result, ability.talents());
	}

	static Set<Talent> available() {
		Set<Talent> result = new LinkedHashSet<>();
		for (HeroClass cls : HeroClasses.ALL) {
			collect(result, cls.definition());
			for (HeroDefinition skin : cls.definition().skins()) collect(result, skin);
		}
		for (HeroSubClass sub : HeroSubClasses.ALL) {
			Collections.addAll(result, sub.subclassT3());
			Collections.addAll(result, sub.subclassT4());
		}
		// 鼠王皇冠的技能由道具解锁，不在各职业的护甲技能列表里。
		Collections.addAll(result, new Ratmogrify().talents());
		// 骰子法师跳过学派的次数只用于记账，不对应天赋按钮。
		result.remove(Talent.D3_SKIPPED);
		return result;
	}

	private static final Pattern ZH_RANK = Pattern.compile("_\\+(\\d+)：_(.+)", Pattern.DOTALL);
	private static final Pattern EN_RANK = Pattern.compile("_\\+(\\d+):_ (.+)", Pattern.DOTALL);
	private static final Pattern EMPHASIS = Pattern.compile("_[^_\\n]+_");

	private static boolean valid(Talent talent, String text) {
		if (text == null || text.contains(Messages.NO_TEXT_FOUND)) return false;
		boolean chinese = Messages.lang() == Languages.CHINESE;
		// 只有月华新王的三个形态在首级前介绍形态本身。
		boolean form = talent == Talent.HOLY_LANCE || talent == Talent.SOUL_STREAM || talent == Talent.FATAL_BLADE;
		if (!form && !text.startsWith(chinese ? "_+1：_" : "_+1:_ ")) return false;
		Pattern header = chinese ? ZH_RANK : EN_RANK;
		int rank = 0;
		for (String paragraph : text.split("\n\n")) {
			if (paragraph.contains("__") || paragraph.chars().filter(c -> c == '_').count() % 2 != 0) return false;
			if (!paragraph.startsWith("_+")) continue;
			Matcher m = header.matcher(paragraph);
			if (!m.matches() || !EMPHASIS.matcher(m.group(2)).find()) return false;
			if (Integer.parseInt(m.group(1)) != rank + 1) return false;
			rank++;
		}
		return rank == talent.maxPoints();
	}

	@Override public void run(H h) {
		Arena.start(h);
		h.world("核对职业、皮肤、转职、小恶魔和护甲技能天赋", () -> {
			Set<Talent> talents = available();
			Set<Talent> chineseMeta = new LinkedHashSet<>();
			Languages original = Messages.lang();
			try {
				for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
					Messages.setup(lang);
					for (Talent talent : talents) {
						if (talent.maxPoints() <= 1) continue;
						String label = lang.name() + " " + talent.name();
						h.check(valid(talent, talent.desc(false)), label);
						boolean hasMeta = Messages.isAvailable(Talent.class, talent.name() + ".meta_desc");
						if (lang == Languages.CHINESE && hasMeta) chineseMeta.add(talent);
						if (lang == Languages.ENGLISH && chineseMeta.contains(talent) != hasMeta) {
							h.check(false, label + " 缺少对应的蜕变说明");
						}
						if (hasMeta) {
							h.check(valid(talent, talent.desc(true)), label + " 蜕变");
						}
						if (Messages.isAvailable(Talent.class, talent.name() + ".fast_desc")) {
							h.check(valid(talent, Messages.get(Talent.class, talent.name() + ".fast_desc")), label + " 加速");
						}
					}
				}
			} finally {
				Messages.setup(original);
			}
		});
	}
}
