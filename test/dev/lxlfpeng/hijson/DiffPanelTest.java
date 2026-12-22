package dev.lxlfpeng.hijson;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import javax.swing.SwingUtilities;
import org.junit.Test;
import static org.junit.Assert.*;

public class DiffPanelTest {
    private static void await(BooleanSupplier condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        do {
            var check = new FutureTask<>(condition::getAsBoolean);
            SwingUtilities.invokeAndWait(check);
            if (check.get()) return;
            Thread.sleep(10);
        } while (System.nanoTime() < deadline);
        fail("Timed out waiting for the comparison workspace");
    }

    @Test public void navigatesBothWaysAndClearsResultsAfterSwap() throws Exception {
        var create = new FutureTask<>(() -> new DiffPanel(() -> null, new WorkspaceTabs()));
        SwingUtilities.invokeAndWait(create);
        var panel = create.get();
        SwingUtilities.invokeAndWait(() -> {
            panel.left.input.setText("[1,2,3]");
            panel.right.input.setText("[4,2,5]");
            panel.compare.doClick(0);
        });
        await(() -> panel.next.isEnabled());
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(1, panel.left.result.currentRow());
            panel.previous.doClick(0);
            assertEquals(3, panel.right.result.currentRow());
            panel.next.doClick(0);
            assertEquals(1, panel.left.result.currentRow());
            panel.tabs.setSelectedIndex(0);
            panel.swap.doClick(0);
            assertEquals("[4,2,5]", panel.left.input.getText());
            assertEquals("", panel.left.result.getText());
            assertFalse(panel.next.isEnabled());
        });
    }

    @Test public void openingFileTargetsOneSideAndDoesNotOverwriteLaterEdits() throws Exception {
        Path file = Files.createTempFile("hijson-diff", ".json");
        try {
            Files.writeString(file, "\ufeff[1,\r\n2]");
            var create = new FutureTask<>(() -> new DiffPanel(() -> file, new WorkspaceTabs()));
            SwingUtilities.invokeAndWait(create);
            var panel = create.get();
            SwingUtilities.invokeAndWait(() -> {
                panel.left.open.doClick(0);
                panel.left.input.setText("[3]");
                panel.right.open.doClick(0);
            });
            await(() -> panel.compare.isEnabled() && !panel.right.input.getText().isEmpty());
            SwingUtilities.invokeAndWait(() -> {
                assertEquals("[3]", panel.left.input.getText());
                assertEquals("[1,\n2]", panel.right.input.getText());
                panel.compare.doClick(0);
                panel.tabs.setSelectedIndex(0);
                panel.left.input.setText("[1,\n2]");
                panel.compare.doClick(0);
            });
            await(() -> panel.summary.getText().contains("一致"));
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test public void jsonModeShowsPathsFiltersAndRevealsNestedChanges() throws Exception {
        var create = new FutureTask<>(() -> new DiffPanel(() -> null, new WorkspaceTabs()));
        SwingUtilities.invokeAndWait(create);
        var panel = create.get();
        String a = "{\"user\":{\"id\":1,\"city\":\"上海\"},\"keep\":true}";
        String b = "{\"keep\":true,\"user\":{\"id\":2,\"city\":\"北京\"}}";
        SwingUtilities.invokeAndWait(() -> {
            panel.left.input.setText(a);
            panel.right.input.setText(b);
            assertTrue(panel.ignoreOrder.isVisible());
            panel.compare.doClick(0);
        });
        await(() -> panel.next.isEnabled());
        SwingUtilities.invokeAndWait(() -> {
            assertEquals("user.id", panel.left.path.getText());
            assertTrue(panel.summary.getText().contains("修改 2"));
            assertTrue(panel.left.result.getText().contains("keep"));
            panel.onlyChanges.doClick(0);
            assertFalse(panel.right.result.getText().contains("keep"));
            panel.collapseAll.doClick(0);
            assertEquals(1, panel.left.result.getLineCount());
            panel.next.doClick(0);
            assertEquals("user.city", panel.right.path.getText());
            assertTrue(panel.right.result.getText().contains("北京"));
            panel.tabs.setSelectedIndex(0);
            assertEquals(a, panel.left.input.getText());
            assertEquals(b, panel.right.input.getText());
        });
    }

    @Test public void jsonErrorsReturnToTheOffendingInputAndAllowRetry() throws Exception {
        var create = new FutureTask<>(() -> new DiffPanel(() -> null, new WorkspaceTabs()));
        SwingUtilities.invokeAndWait(create);
        var panel = create.get();
        SwingUtilities.invokeAndWait(() -> {
            panel.left.input.setText("[1,2]");
            panel.right.input.setText("[1,\n]");
            panel.right.input.setCaretPosition(0);
            panel.compare.doClick(0);
        });
        await(() -> panel.tabs.getSelectedIndex() == 0 && panel.right.status.getText().contains("第 2 行"));
        SwingUtilities.invokeAndWait(() -> {
            assertEquals("[1,\n]", panel.right.input.getText());
            assertEquals(4, panel.right.input.getCaretPosition());
            assertTrue(panel.left.status.getText().isEmpty());
            panel.right.input.setText("[2,1]");
            assertTrue(panel.right.status.getText().isEmpty());
            panel.ignoreOrder.doClick(0);
            panel.compare.doClick(0);
        });
        await(() -> panel.summary.getText().contains("一致"));
        SwingUtilities.invokeAndWait(() -> {
            assertFalse(panel.next.isEnabled());
            assertEquals(panel.left.result.getText(), panel.right.result.getText());
            assertTrue(panel.summary.getText().contains("忽略数组顺序"));
        });
    }
}
