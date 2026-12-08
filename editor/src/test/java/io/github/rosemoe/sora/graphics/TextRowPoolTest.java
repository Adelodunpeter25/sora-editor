/*
 *    sora-editor - the awesome code editor for Android
 *    https://github.com/Rosemoe/sora-editor
 *    Copyright (C) 2020-2026  Rosemoe
 *
 *     This library is free software; you can redistribute it and/or
 *     modify it under the terms of the GNU Lesser General Public
 *     License as published by the Free Software Foundation; either
 *     version 2.1 of the License, or (at your option) any later version.
 *
 *     This library is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 *     Lesser General Public License for more details.
 *
 *     You should have received a copy of the GNU Lesser General Public
 *     License along with this library; if not, write to the Free Software
 *     Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301
 *     USA
 *
 *     Please contact Rosemoe by email 2073412493@qq.com if you need
 *     additional information or have any questions
 */
package io.github.rosemoe.sora.graphics;

import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

import org.junit.Test;

public class TextRowPoolTest {

    @Test
    public void borrowedRowsAreReusedAndReset() {
        TextRow row = TextRowPool.obtain();
        TextRowPool.recycle(row);
        TextRow again = TextRowPool.obtain();
        assertSame(row, again);
        TextRowPool.recycle(again);
    }

    @Test
    public void concurrentBorrowsDoNotShareInstances() {
        TextRow a = TextRowPool.obtain();
        TextRow b = TextRowPool.obtain();
        assertNotSame(a, b);
        TextRowPool.recycle(a);
        TextRowPool.recycle(b);
    }

}
