package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.List;

public abstract class DamageOverTime extends Buff {
	private static final String ORIGIN_ID = "damage_origin_id";

	private final List<Object> causeChain = new ArrayList<>();
	private int originId;

	protected void setCauseChain(List<?> chain) {
		causeChain.clear();
		originId = 0;
		if (chain == null) return;
		for (Object cause : chain) {
			if (cause == null) continue;
			if (originId == 0 && cause instanceof Char) originId = ((Char) cause).id();
			causeChain.add(cause);
		}
	}

	public List<Object> getCauseChain() {
		// 状态可能先于施加者读档，只在结算时按编号查找，避免把整名角色写进状态中。
		if (causeChain.isEmpty() && originId > 0) {
			Actor origin = Actor.findById(originId);
			if (origin instanceof Char) causeChain.add(origin);
		}
		return new ArrayList<>(causeChain);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (originId > 0) bundle.put(ORIGIN_ID, originId);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		causeChain.clear();
		originId = bundle.getInt(ORIGIN_ID);
	}
}
