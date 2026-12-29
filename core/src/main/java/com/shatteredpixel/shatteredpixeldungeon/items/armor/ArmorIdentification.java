package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShardOfOblivion;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

// 主甲和次甲各自保留鉴定进度。起初只能辨认一半，取得经验后才能继续靠受击鉴定。
final class ArmorIdentification {
	private static final int USES = 10;
	private static final String LEFT = "uses_left_to_id";
	private static final String AVAILABLE = "available_uses";

	private float left = USES;
	private float available = USES / 2f;

	void store(Bundle bundle) {
		bundle.put(LEFT, left);
		bundle.put(AVAILABLE, available);
	}

	void restore(Bundle bundle) {
		// 旧版本的次甲没有这两个字段，有进度的旧主甲仍沿用原键。
		left = bundle.contains(LEFT) ? bundle.getFloat(LEFT) : USES;
		available = bundle.contains(AVAILABLE) ? bundle.getFloat(AVAILABLE) : USES / 2f;
	}

	void reset() {
		left = USES;
		available = USES / 2f;
	}

	boolean ready() {
		return left <= 0;
	}

	void complete() {
		left = 0;
	}

	void onExp(EquipableItem item, Hero hero, float levelPercent) {
		if (!item.levelKnown && item.isEquipped(hero)) {
			float gain = levelPercent * Talent.itemIDSpeedFactor(hero, item) * USES;
			available = Math.min(USES / 2f, available + gain);
		}
	}

	void onHit(EquipableItem item, Hero hero) {
		if (item.levelKnown) return;
		boolean notified = left <= -1;
		float uses = Math.min(available, Talent.itemIDSpeedFactor(hero, item));
		available -= uses;
		left -= uses;
		if (!ready()) return;

		if (ShardOfOblivion.passiveIDDisabled()) {
			if (!notified) GLog.p(Messages.get(ShardOfOblivion.class, "identify_ready"), item.name());
			left = -1;
		} else {
			item.identify();
			GLog.p(Messages.get(Armor.class, item instanceof SecondaryArmor ? "identify_secondary" : "identify"));
			Badges.validateItemLevelAquired(item);
		}
	}
}
