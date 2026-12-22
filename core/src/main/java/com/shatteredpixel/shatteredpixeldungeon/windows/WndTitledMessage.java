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

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

public class WndTitledMessage extends Window {

	protected static final int WIDTH_MIN    = 120;
	protected static final int WIDTH_MAX    = 220;
	protected static final int GAP	= 2;

	protected final RenderedTextBlock messageBody;

	public WndTitledMessage( Image icon, String title, String message ) {
		
		this( new IconTitle( icon, title ), message );

	}
	
	public WndTitledMessage( Component titlebar, String message ) {
		this( titlebar, message, 0 );
	}

	// 有些说明下方还会添加天赋栏，横屏换行时要给这些控件留出高度。
	protected WndTitledMessage( Component titlebar, String message, int footerHeight ) {
		super();

		int width = WIDTH_MIN;

		titlebar.setRect( 0, 0, width, 0 );
		add(titlebar);

		messageBody = PixelScene.renderTextBlock( 6 );
		messageBody.text( message, width );
		messageBody.setPos( titlebar.left(), titlebar.bottom() + 2*GAP );
		add( messageBody );

		while (PixelScene.landscape()
				&& messageBody.bottom() + footerHeight > (PixelScene.MIN_HEIGHT_L - 10)
				&& width < WIDTH_MAX){
			width += 20;
			titlebar.setRect(0, 0, width, 0);
			messageBody.setPos( titlebar.left(), titlebar.bottom() + 2*GAP );
			messageBody.maxWidth(width);
		}

		bringToFront(titlebar);

		resize( width, (int)messageBody.bottom() + 2 );
	}
}
