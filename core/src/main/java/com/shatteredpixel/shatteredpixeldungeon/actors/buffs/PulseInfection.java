package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.custom.utils.RangeMap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

public class PulseInfection extends Buff {

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	private boolean onDeath;
	private int lastPos;

	@Override
	public String icon() {
		return BuffIndicator.INFECTION;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.4f, 1f, 1f);
	}

	@Override
	public String desc() {
		return Messages.get(this, onDeath ? "death_desc" : "desc");
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("onDeath", onDeath);
		bundle.put("lastPos", lastPos);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		onDeath = bundle.getBoolean("onDeath");
		lastPos = bundle.getInt("lastPos");
	}

	static boolean enemy(Char ch) {
		return ch != null && ch.alignment == Char.Alignment.ENEMY && ch.isActive()
				&& Dungeon.level != null && Dungeon.level.mobs.contains(ch) && ch.occupiesCell();
	}

	// 同一发先取齐旧状态。普通脉冲按生物类别施加的控制，以及这次转友的目标，都不参与互传。
	public static class Burst {
		private final Map<Char, ContagiousEffects> hits = new LinkedHashMap<>();

		public void capture(Char ch) {
			if (enemy(ch)) hits.put(ch, new ContagiousEffects(ch));
		}

		public void resolve(int rank) {
			// 火元素收到冻伤可能当场死亡。资格在普通脉冲结束时统一确定，不能受互传顺序影响。
			hits.keySet().removeIf(ch -> !enemy(ch));
			if (hits.size() < 2) return;
			for (Char ch : hits.keySet()) {
				ContagiousEffects incoming = new ContagiousEffects();
				for (Map.Entry<Char, ContagiousEffects> hit : hits.entrySet()) {
					if (hit.getKey() != ch) incoming.merge(hit.getValue());
				}
				incoming.apply(ch);
			}
			if (rank < 2) return;
			for (Char ch : hits.keySet()) {
				if (!enemy(ch)) continue;
				PulseInfection mark = Buff.affect(ch, PulseInfection.class);
				if (ch.buff(PulseInfection.class) == mark) {
					mark.lastPos = ch.pos;
					mark.onDeath |= rank >= 3;
				}
			}
		}
	}

	public void moved() {
		if (!enemy(target)) {
			detach();
			return;
		}
		int previous = lastPos;
		lastPos = target.pos;
		if (previous != lastPos && Dungeon.level.insideMap(previous)) spread(1, previous);
	}

	public void died() {
		if (onDeath && target.alignment == Char.Alignment.ENEMY && Dungeon.level != null
				&& Dungeon.level.insideMap(target.pos)) spread(2, -1);
	}

	// 只传播此刻携带的异常，不传播标记。接触时只选本次新靠近的邻居。
	private void spread(int radius, int previous) {
		ArrayList<Char> candidates = new ArrayList<>();
		for (int cell : RangeMap.centeredRect(target.pos, radius, radius)) {
			if (!Dungeon.level.insideMap(cell) || cell == target.pos) continue;
			if (previous >= 0 && Dungeon.level.adjacent(previous, cell)) continue;
			Char ch = Actor.findChar(cell);
			if (enemy(ch) && ch.buff(PulseInfection.class) == null) candidates.add(ch);
		}
		if (candidates.isEmpty()) return;
		Char recipient = Random.element(candidates);
		ContagiousEffects effects = new ContagiousEffects(target);
		detach();
		effects.apply(recipient);
	}
}
