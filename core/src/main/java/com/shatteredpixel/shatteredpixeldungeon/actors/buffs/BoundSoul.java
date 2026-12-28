package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.PathFinder;

public class BoundSoul extends FlavourBuff {
	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	@Override public String icon() { return BuffIndicator.MARK; }
	@Override public void tintIcon(Image icon) { icon.hardlight(0xCD8AFF); }

	// 只在真正死亡时触发。净化、换层和单纯从场上移除都可能使标记提前消失。
	public void release() {
		detach();
		if (Dungeon.hero == null || !Dungeon.hero.isAlive() || Dungeon.level == null) return;
		for (int step : PathFinder.NEIGHBOURS8) {
			Char other = Actor.findChar(target.pos + step);
			if (other != null && other.isActive() && other.alignment == Char.Alignment.ENEMY) {
				Buff.prolong(other, Terror.class, 3f).object = Dungeon.hero.id();
			}
		}
	}
}
