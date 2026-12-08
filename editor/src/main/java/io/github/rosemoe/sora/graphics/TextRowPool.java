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

import androidx.annotation.NonNull;

/**
 * A small thread-local pool of {@link TextRow} instances.
 * <p>
 * TextRow objects are created for every visible row, and more than once per row when
 * decorations (selection, search matches, diagnostics, non-printable characters) are drawn.
 * Reusing them avoids a steady stream of short-lived allocations during scrolling and typing.
 * <p>
 * Borrowed rows must be returned with {@link #recycle(TextRow)} once the caller is done with
 * them. Instances are cleared on {@link TextRow#reset()} when borrowed so no state leaks
 * between uses.
 *
 * @author Rosemoe
 */
public final class TextRowPool {

    private static final int MAX_POOL_SIZE = 16;

    private static final ThreadLocal<Pool> LOCAL = ThreadLocal.withInitial(Pool::new);

    private TextRowPool() {
    }

    @NonNull
    public static TextRow obtain() {
        return LOCAL.get().obtain();
    }

    public static void recycle(@NonNull TextRow row) {
        LOCAL.get().recycle(row);
    }

    private static final class Pool {

        private final TextRow[] rows = new TextRow[MAX_POOL_SIZE];
        private int size;

        @NonNull
        TextRow obtain() {
            if (size == 0) {
                return new TextRow();
            }
            TextRow row = rows[--size];
            rows[size] = null;
            row.reset();
            return row;
        }

        void recycle(@NonNull TextRow row) {
            if (size < MAX_POOL_SIZE) {
                rows[size++] = row;
            }
        }
    }

}
