package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deviloon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MoonLight;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Wandmaker;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class RuneQuestNPC implements Scenario {
	public String describe() { return "火印保留免伤任务角色，正常伤害和处决仍生效"; }

	public void run(H h) {
		Arena.start(h);
		int cell = Arena.c(8, 10);
		NPC[] quests = {new MoonLight(), new Ghost(), new Blacksmith(), new Imp(), new Wandmaker()};
		for (int i = 0; i < quests.length; i++) h.spawn(quests[i], cell + i%3 - 1 + (i/3-1)*Arena.W);
		Rat target = Arena.dummy(h, cell+1);
		Rat weak = Arena.dummy(h, cell+Arena.W);
		Rat survivor = h.spawn(new Rat() {
			@Override
			public void damage(DamageInfo info) {
				HP = 1;
			}
		}, cell+Arena.W+1);
		h.world("火印爆炸", () -> {
			weak.HP = 1;
			Reflect.call(new Deviloon.BlastRune(), "explode", new Class[]{int.class, Deviloon.class}, cell, null);
			for (NPC npc : quests) {
				h.check(npc.isAlive() && Dungeon.level.mobs.contains(npc), npc.getClass().getSimpleName() + " 仍在场");
			}
			h.check(target.HP < target.HT && target.HP > 1, "普通敌人受伤");
			h.check(!weak.isAlive(), "可受伤的一血目标正常死亡");
			h.check(!survivor.isAlive(), "本次降到一血仍会被处决");
		});
	}
}
