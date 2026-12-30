package io.github.rosemoe.sora.widget;

import static com.google.common.truth.Truth.assertWithMessage;

import android.view.View;

import java.time.Duration;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.shadows.ShadowLooper;
import org.robolectric.shadows.ShadowSystemClock;


/**
 * A programmatic jump (jumpToLine / setSelection with makeItVisible) requested before the
 * editor has been laid out (getHeight() == 0) must still land once the editor gets a real
 * height. With a zero-height viewport ensurePositionVisible cannot compute a meaningful
 * target, so the request is deferred and applied from onSizeChanged.
 *
 * <p>Settling note: on a device, the draw traversal calls CodeEditor.computeScroll()
 * every frame; that calls EditorScroller.computeScrollOffset(), which advances the
 * OverScroller with the frame clock and, while it returns true, copies currX/currY onto
 * the view via setScrollX/setScrollY (EditorScroller.setEditorOffsets). CodeEditor's
 * resting offset (getOffsetY/getRawScrollY) reads scroller.getCurrY(), so it only moves
 * as computeScrollOffset advances. Under Robolectric there is no draw traversal, so the
 * test advances the shadow system clock and calls computeScroll() the same way the
 * traversal would, until the scroller reports finished. The pending-jump path applies
 * with noAnimation=true (duration 0), so it settles immediately.
 */
@RunWith(RobolectricTestRunner.class)
public class CodeEditorPendingJumpTest {

    private static CodeEditor editorWithManyLines() {
        var sb = new StringBuilder();
        for (int i = 0; i < 200; i++) {
            sb.append("line ").append(i).append((char) 10);
        }
        var editor = new CodeEditor(RuntimeEnvironment.getApplication());
        editor.setText(sb.toString());
        return editor;
    }

    private static void layout(CodeEditor editor, int width, int height) {
        editor.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        editor.layout(0, 0, width, height);
    }

    private static void settleScroll(CodeEditor editor) {
        ShadowLooper.idleMainLooper();
        for (int i = 0; i < 500 && !editor.getScroller().isFinished(); i++) {
            ShadowSystemClock.advanceBy(Duration.ofMillis(16));
            editor.computeScroll();
            ShadowLooper.idleMainLooper();
        }
        editor.computeScroll();
        ShadowLooper.idleMainLooper();
    }

    private static String state(CodeEditor editor) {
        return "h=" + editor.getHeight() + " rowH=" + editor.getRowHeight()
                + " rawY=" + editor.getRawScrollY() + " finalY=" + editor.getScroller().getFinalY()
                + " finished=" + editor.getScroller().isFinished() + " maxY=" + editor.getScrollMaxY()
                + " first=" + editor.getFirstVisibleRow() + " last=" + editor.getLastVisibleRow()
                + " cursorLine=" + editor.getCursor().getRightLine();
    }

    @Test
    public void jumpToLineBeforeLayoutLandsAfterLayout() {
        var editor = editorWithManyLines();
        assertWithMessage(state(editor)).that(editor.getHeight()).isEqualTo(0);

        ShadowLooper.idleMainLooper();
        editor.jumpToLine(100);
        assertWithMessage(state(editor)).that(editor.getCursor().getRightLine()).isEqualTo(100);

        layout(editor, 800, 600);
        settleScroll(editor);

        assertWithMessage(state(editor)).that(editor.getFirstVisibleRow()).isLessThan(100);
        assertWithMessage(state(editor)).that(editor.getLastVisibleRow()).isAtLeast(100);
        // Bottom-invisible branch (current path): targetY = yOffset - height + rowHeight,
        // so line 100 rests near the bottom, not the top. Either resting place inside
        // the viewport is a correct jump; visibility above is the real assertion.
        assertWithMessage(state(editor)).that(editor.getRawScrollY()).isGreaterThan(100 * editor.getRowHeight() - editor.getHeight());
    }

    @Test
    public void jumpToLineAfterLayoutStillWorks() {
        var editor = editorWithManyLines();
        layout(editor, 800, 600);
        // Drain any work queued by setText/layout (e.g. touch-handler reset) BEFORE the jump,
        // otherwise it runs during settleScroll's idle and cancels the just-started animation.
        ShadowLooper.idleMainLooper();
        editor.jumpToLine(100);
        settleScroll(editor);

        assertWithMessage(state(editor)).that(editor.getLastVisibleRow()).isAtLeast(100);
        assertWithMessage(state(editor)).that(editor.getFirstVisibleRow()).isLessThan(100);
    }

    @Test
    public void pendingJumpIsClearedBySetText() {
        var editor = editorWithManyLines();
        editor.jumpToLine(150);

        var replacement = new StringBuilder();
        for (int i = 0; i < 200; i++) {
            replacement.append("other ").append(i).append((char) 10);
        }
        editor.setText(replacement.toString());

        layout(editor, 800, 600);
        settleScroll(editor);
        assertWithMessage(state(editor)).that(editor.getFirstVisibleRow()).isLessThan(10);
    }
}
