package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.input.KeyEvent;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Gizmo;
import com.watabou.utils.Signal;

// 只在本层场景内拦截一次完整的按下和松开。读档恢复警示时，沿用保存的操作状态。
public class CrocodileWarning extends Gizmo {

	private final SewerBossLevel.Crocodile level;
	private final GameLog log;
	private boolean showing;
	private boolean remind;
	private Integer key;
	private Integer pointer;
	private final Signal.Listener<KeyEvent> keys = this::key;
	private final Signal.Listener<PointerEvent> pointers = this::pointer;

	public CrocodileWarning(SewerBossLevel.Crocodile level, GameLog log, boolean continuing) {
		this.level = level;
		this.log = log;
		// 继续游戏会清空整份日志。等八次警示展开后再补回应当看到的末回合提示。
		remind = continuing && level.aboutToSurface();
		KeyEvent.addKeyListener(keys);
		PointerEvent.addPointerListener(pointers);
	}

	private boolean key(KeyEvent event) {
		if (key != null && key == event.code) {
			if (!event.pressed) key = null;
			return true;
		}
		if (!event.pressed || !level.consumeWarningInput()) return false;
		key = event.code;
		return true;
	}

	private boolean pointer(PointerEvent event) {
		if (event == null || event.type == PointerEvent.Type.HOVER) return false;
		if (pointer != null && pointer == event.id) {
			if (event.type == PointerEvent.Type.UP) pointer = null;
			return true;
		}
		if (event.type != PointerEvent.Type.DOWN || !level.consumeWarningInput()) return false;
		pointer = event.id;
		return true;
	}

	@Override
	public void update() {
		boolean active = level.warningActive();
		if (active != showing) {
			showing = active;
			if (active) log.holdWarning(Messages.get(SewerCrocodile.class, "unseen"), 8);
			else log.releaseWarning();
		}
		if (remind) {
			remind = false;
			if (level.aboutToSurface()) GLog.n(Messages.get(SewerCrocodile.class, "last_turn"));
		}
	}

	@Override
	public void destroy() {
		KeyEvent.removeKeyListener(keys);
		PointerEvent.removePointerListener(pointers);
		super.destroy();
	}
}
