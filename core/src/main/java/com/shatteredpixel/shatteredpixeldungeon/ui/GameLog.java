/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2024 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.RenderedText;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Signal;

import java.util.ArrayList;
import java.util.regex.Pattern;

public class GameLog extends Component implements Signal.Listener<String> {

	private static final int MAX_LINES = 3;

	private static final Pattern PUNCTUATION = Pattern.compile( ".*[.,;?! ]$" );

	private RenderedTextBlock lastEntry;
	private int lastColor;
	private RenderedTextBlock warning;
	private static final int[] ALERT_COLORS = {
			0xFF5656, 0xFFD45A, 0xFF5656, 0x60E6FF, 0xFF5656, 0x85FF85, 0xFF5656, 0xD1A0FF
	};

	private static ArrayList<Entry> entries = new ArrayList<>();

	public GameLog() {
		super();
		GLog.update.replace( this );

		recreateLines();
	}
	
	private static ArrayList<String> textsToAdd = new ArrayList<>();
	
	@Override
	public synchronized void update() {

		if (!textsToAdd.isEmpty()){
			int maxLines = SPDSettings.interfaceSize() > 0 ? 5 : 3;
			for (String text : textsToAdd){
				if (length != entries.size()){
					clear();
					recreateLines();
				}

				if (text.equals( GLog.NEW_LINE )){
					lastEntry = null;
					continue;
				}

				int color = CharSprite.DEFAULT;
				if (text.startsWith( GLog.POSITIVE )) {
					text = text.substring( GLog.POSITIVE.length() );
					color = CharSprite.POSITIVE;
				} else
				if (text.startsWith( GLog.NEGATIVE )) {
					text = text.substring( GLog.NEGATIVE.length() );
					color = CharSprite.NEGATIVE;
				} else
				if (text.startsWith( GLog.WARNING )) {
					text = text.substring( GLog.WARNING.length() );
					color = CharSprite.WARNING;
				} else
				if (text.startsWith( GLog.HIGHLIGHT )) {
					text = text.substring( GLog.HIGHLIGHT.length() );
					color = CharSprite.NEUTRAL;
				}

				if (lastEntry != null && color == lastColor && lastEntry.nLines < maxLines) {

					String lastMessage = lastEntry.text();
					lastEntry.text( lastMessage.length() == 0 ? text : lastMessage + " " + text );

					entries.get( entries.size() - 1 ).text = lastEntry.text();

				} else {

					Entry entry = new Entry( text, color );
					addLine( entry );
					entries.add( entry );

				}

				if (length > 0) {
					int nLines;
					do {
						nLines = 0;
						for (int i = 0; i < length-1; i++) {
							if (members.get(i) != warning) nLines += ((RenderedTextBlock) members.get(i)).nLines;
						}

						if (nLines > maxLines) {
							int oldest = members.get(0) == warning ? 1 : 0;
							RenderedTextBlock r = ((RenderedTextBlock) members.get(oldest));
							remove(r);
							r.destroy();

							entries.remove(oldest);
						}
					} while (nLines > maxLines);
					if (entries.isEmpty()) {
						lastEntry = null;
					}
				}
			}

			layout();
			textsToAdd.clear();
		}
		super.update();
	}
	
	private synchronized void recreateLines() {
		for (Entry entry : entries) {
			addLine( entry );
		}
	}

	private void addLine( Entry entry ) {
		lastEntry = PixelScene.renderTextBlock( 6 );
		lastEntry.setHightlighting( false );
		lastEntry.text( entry.text );
		lastColor = entry.color;
		lastEntry.hardlight( lastColor );
		add( lastEntry );
	}

	// 日志只存一条原文，展开状态由当前场景控制，不把重复文本带进其他楼层。
	synchronized void holdWarning(String text) {
		if (warning != null) return;
		for (int i = entries.size() - 1; i >= 0; i--) {
			if (entries.get(i).warning) {
				warning = (RenderedTextBlock) members.get(i);
				break;
			}
		}
		if (warning == null) {
			Entry entry = new Entry(text, CharSprite.WARNING);
			entry.warning = true;
			addLine(entry);
			entries.add(entry);
			warning = lastEntry;
		}
		lastEntry = null;
		StringBuilder full = new StringBuilder(text);
		for (int i = 1; i < ALERT_COLORS.length; i++) full.append(' ').append(text);
		warning.text(full.toString());
		layout();
	}

	synchronized void releaseWarning() {
		if (warning == null) return;
		int index = members.indexOf(warning);
		if (index >= 0 && index < entries.size()) {
			Entry entry = entries.get(index);
			entry.warning = false;
			warning.text(entry.text);
			warning = null;
			layout();
		}
		warning = null;
	}

	public synchronized void newLine() {
		lastEntry = null;
	}

	@Override
	public synchronized boolean onSignal( String text ) {
		textsToAdd.add(text);
		return false;
	}

	@Override
	protected void layout() {
		float pos = y;
		for (int i=length-1; i >= 0; i--) {
			RenderedTextBlock entry = (RenderedTextBlock)members.get( i );
			entry.maxWidth((int)width);
			// 改变宽度会重建文字，按每组实际绘制的字词着色，忽略空格和换行。
			if (entry == warning) {
				int perLine = entry.length / ALERT_COLORS.length;
				int wordIndex = 0;
				if (perLine > 0) for (RenderedText word : entry.words) {
					if (word.parent == entry) word.hardlight(ALERT_COLORS[Math.min(wordIndex++ / perLine, ALERT_COLORS.length-1)]);
				}
			}
			entry.setPos(x, pos-entry.height());
			pos -= entry.height()+2;
		}
	}

	private static class Entry {
		boolean warning;
		public String text;
		public int color;
		public Entry( String text, int color ) {
			this.text = text;
			this.color = color;
		}
	}

	public static void wipe() {
		entries.clear();
		textsToAdd.clear();
	}
}
