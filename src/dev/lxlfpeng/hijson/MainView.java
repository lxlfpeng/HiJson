package dev.lxlfpeng.hijson;

import com.formdev.flatlaf.icons.FlatAbstractIcon;
import com.formdev.flatlaf.ui.FlatUIUtils;
import com.fasterxml.jackson.core.JsonToken;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FileDialog;
import java.awt.Graphics2D;
import java.awt.Taskbar;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.EventObject;
import java.util.concurrent.ExecutionException;
import javax.swing.ActionMap;
import javax.swing.ButtonGroup;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTree;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.tree.DefaultTreeCellRenderer;
import org.jdesktop.application.Application;
import org.jdesktop.application.FrameView;
import org.jdesktop.application.ResourceMap;
import org.jdesktop.application.SingleFrameApplication;
import static com.formdev.flatlaf.util.UIScale.scale;

public class MainView extends FrameView {
    private final Timer midnight = new Timer(0, e -> refreshTabTitles());
    private JsonWorkspace workspace;
    private JMenuItem saveMenu, cleanMenu, formatMenu, findMenu, layoutMenu, compareMenu;
    private final WorkspaceTabs tabs = new WorkspaceTabs();
    private final Appearance appearance;
    private boolean saving;
    private ResourceMap resourceMap;
    private final SessionStore sessions;
    private final JCheckBoxMenuItem restoreOnStartup = new JCheckBoxMenuItem("启动时恢复上次会话");

    public MainView(SingleFrameApplication app, Appearance appearance) {
        super(app);
        this.appearance = appearance;
        sessions = new SessionStore(app.getContext().getLocalStorage().getDirectory().toPath().resolve("session.json"));
        resourceMap = Application.getInstance(MainApp.class).getContext().getResourceMap(MainView.class);
        initUI();
        app.addExitListener(new Application.ExitListener() {
            public boolean canExit(EventObject event) {
                if (saving) {
                    JOptionPane.showMessageDialog(getFrame(), "正在保存文件，请稍后再退出。");
                    return false;
                }
                if (!restoreOnStartup.isSelected()) return true;
                try {
                    saveSession();
                    return true;
                } catch (IOException ex) {
                    return JOptionPane.showConfirmDialog(getFrame(),
                            "无法保存本次会话。仍要退出吗？\n" + ex.getMessage(),
                            "会话保存失败", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE)
                            == JOptionPane.YES_OPTION;
                }
            }

            public void willExit(EventObject event) { midnight.stop(); }
        });
    }

    private void initUI(){

        getFrame().setTitle(resourceMap.getString("Application.title"));
        getFrame().setIconImages(java.util.List.of(AppIcon.image(16), AppIcon.image(32),
                AppIcon.image(48), AppIcon.image(64), AppIcon.image(128), AppIcon.image(256)));
        if (System.getProperty("jpackage.app-path") == null && Taskbar.isTaskbarSupported()
                && Taskbar.getTaskbar().isSupported(Taskbar.Feature.ICON_IMAGE)) {
            Taskbar.getTaskbar().setIconImage(AppIcon.image(512));
        }
        setMenuBar(createMenuBar());
        initTabbedContainer();
        workspace = new JsonWorkspace(tabs, () -> chooseFile(FileDialog.LOAD, null), this::updateMenus);
        setComponent(workspace);
        getFrame().setMinimumSize(new Dimension(scale(820), scale(510)));
    }

    private void updateMenus() {
        boolean editing = !workspace.comparing();
        saveMenu.setEnabled(editing && !saving);
        cleanMenu.setEnabled(editing);
        formatMenu.setEnabled(editing);
        findMenu.setEnabled(editing);
        layoutMenu.setEnabled(editing);
        compareMenu.setText(editing ? "JSON 对比" : "返回编辑器");
    }

    private void newJsonTab() {
        addNewTab();
        workspace.showEditor();
    }

    private int getTabIndex(){
        return tabs.getSelectedIndex();
    }

    private JMenuItem createMenuItem(String name,int keyCode){
        JMenuItem menuItem = new JMenuItem();
        menuItem.setAccelerator(KeyStroke.getKeyStroke(keyCode, InputEvent.CTRL_MASK));
        menuItem.setText(resourceMap.getString(name+".text"));
        return menuItem;
    }

    private JMenuBar createMenuBar(){
        JMenuBar menuBar = new JMenuBar();
        JMenu fileMenu = new JMenu();
        JMenu editMenu = new JMenu();
        JMenu toolMenu = new JMenu();
        JMenu helpMenu = new JMenu();

        menuBar.setName("menuBar");

        fileMenu.setText(resourceMap.getString("fileMenu.text"));
        fileMenu.setName("fileMenu");

        JMenuItem create = createMenuItem("menuItemNew", KeyEvent.VK_N);
        create.addActionListener(e -> newJsonTab());
        fileMenu.add(create);
        JMenuItem open = createMenuItem("menuItemOpenFile", KeyEvent.VK_O);
        open.addActionListener(e -> {
            if (workspace.comparing()) workspace.openComparisonFile();
            else openFileAction();
        });
        fileMenu.add(open);
        saveMenu = createMenuItem("menuItemSaveFile", KeyEvent.VK_S);
        saveMenu.addActionListener(e -> saveFileAction(activeTab(), false));
        fileMenu.add(saveMenu);
        fileMenu.addSeparator();

        JMenuItem exitMenuItem = new JMenuItem();
        ActionMap actionMap = Application.getInstance(MainApp.class).getContext().getActionMap(MainView.class, this);
        exitMenuItem.setAction(actionMap.get("quit"));
        exitMenuItem.setName("exitMenuItem");
        exitMenuItem.setText(resourceMap.getString("exitMenu.text"));
        fileMenu.add(exitMenuItem);

        menuBar.add(fileMenu);

        editMenu.setText(resourceMap.getString("editMenu.text"));

        cleanMenu = createMenuItem("menuItemClean", KeyEvent.VK_D);
        cleanMenu.addActionListener(e -> getTextArea().setText(""));
        editMenu.add(cleanMenu);
        formatMenu = createMenuItem("menuItemFormat", KeyEvent.VK_F);
        formatMenu.addActionListener(e -> formatJson());
        int shortcut = java.awt.Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        if (shortcut == InputEvent.CTRL_DOWN_MASK) {
            formatMenu.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F, shortcut | InputEvent.SHIFT_DOWN_MASK));
        }
        editMenu.add(formatMenu);
        findMenu = new JMenuItem("搜索内容");
        findMenu.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F, shortcut));
        findMenu.addActionListener(e -> activeTab().search.focusQuery());
        editMenu.add(findMenu);

        menuBar.add(editMenu);

        toolMenu.setText(resourceMap.getString("toolMenu.text"));

        compareMenu = new JMenuItem("JSON 对比");
        compareMenu.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_D, shortcut | InputEvent.SHIFT_DOWN_MASK));
        compareMenu.addActionListener(e -> workspace.toggle());
        toolMenu.add(compareMenu);
        layoutMenu = createMenuItem("menuItemLayout", KeyEvent.VK_L);
        layoutMenu.addActionListener(e -> changeLayout());
        toolMenu.add(layoutMenu);
        menuBar.add(toolMenu);

        JMenu settingsMenu = new JMenu("设置");
        restoreOnStartup.setToolTipText("将标签页内容以明文保存在本机，关闭后删除保存的会话");
        restoreOnStartup.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent event) {
                boolean enabled = restoreOnStartup.isSelected();
                try {
                    if (enabled) {
                        saveSession();
                    } else {
                        sessions.delete();
                    }
                } catch (IOException ex) {
                    restoreOnStartup.setSelected(!enabled);
                    showMessageDialog(enabled ? "无法保存会话" : "无法删除已保存的会话", ex.getMessage());
                }
            }
        });
        ButtonGroup themes = new ButtonGroup();
        var light = new JRadioButtonMenuItem("亮色模式", !appearance.isDark());
        var dark = new JRadioButtonMenuItem("暗色模式", appearance.isDark());
        themes.add(light);
        themes.add(dark);
        ActionListener change = e -> {
            try {
                appearance.select(e.getSource() == dark);
                for (int i = 0; i < tabs.getTabCount(); i++) {
                    tab(i).applyTheme();
                    setNodeIcon(tab(i).tree);
                }
            } catch (IOException ex) {
                (appearance.isDark() ? dark : light).setSelected(true);
                showMessageDialog("无法保存主题设置", ex.getMessage());
            }
        };
        light.addActionListener(change);
        dark.addActionListener(change);
        settingsMenu.add(light);
        settingsMenu.add(dark);
        settingsMenu.addSeparator();
        settingsMenu.add(restoreOnStartup);
        menuBar.add(settingsMenu);

        helpMenu.setText(resourceMap.getString("helpMenu.text"));
        helpMenu.setName("helpMenu");

        JMenuItem aboutMenuItem = new JMenuItem();
        aboutMenuItem.setText(resourceMap.getString("aboutMenu.text"));
        aboutMenuItem.setName("aboutMenuItem");
        aboutMenuItem.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                showAboutBox();
            }
        });
        helpMenu.add(aboutMenuItem);

        menuBar.add(helpMenu);

        return menuBar;
    }

    private void saveSession() throws IOException {
        EditorSession session = new EditorSession();
        session.selectedIndex = getTabIndex();
        for (int i = 0; i < tabs.getTabCount(); i++) {
            session.tabs.add(new EditorSession.Tab(tab(i).title, tab(i).editor.getText()));
        }
        sessions.save(session);
    }

    private EditorSession loadSession() {
        try {
            return sessions.load();
        } catch (IOException ex) {
            SwingUtilities.invokeLater(new Runnable() {
                public void run() {
                    showMessageDialog("无法恢复上次会话", "已保留原会话文件。\n" + sessions.file + "\n" + ex.getMessage());
                }
            });
            return null;
        }
    }

    private void initTabbedContainer() {
        tabs.enableSessions("新建 JSON 标签 (Ctrl+N)", this::newJsonTab, this::closeTab);
        tabs.addMouseListener(new TabMenu(tabs, this::closeTab, tab -> saveFileAction(tab, true),
                name -> JOptionPane.showInputDialog(getFrame(), "请输入新的标签名", name)));
        EditorSession session = loadSession();
        restoreOnStartup.setSelected(session != null);
        if (session == null || session.tabs.isEmpty()) {
            addNewTab();
        } else {
            for (EditorSession.Tab saved : session.tabs) {
                addTab(saved.restoreTitle(), false).restore(saved.text);
            }
            tabs.setSelectedIndex(session.selectedIndex);
        }
        midnight.setRepeats(false);
        refreshTabTitles();
        getFrame().addWindowListener(new WindowAdapter() {
            @Override public void windowActivated(WindowEvent event) {
                refreshTabTitles(); // Catch up after the computer wakes from sleep.
            }
        });
    }

    public void showAboutBox() {
        JFrame mainFrame = getFrame();
        var aboutBox = new MainAboutBox(mainFrame);
        aboutBox.setLocationRelativeTo(mainFrame);
        MainApp.getApplication().show(aboutBox);
    }

    private void refreshTabTitles() {
        ZonedDateTime now = ZonedDateTime.now();
        LocalDate today = now.toLocalDate();
        for (int i = 0; i < tabs.getTabCount(); i++) {
            String title = tab(i).title.display(today);
            if (!title.equals(tabs.getTitleAt(i))) tabs.setTitleAt(i, title);
        }
        ZonedDateTime tomorrow = today.plusDays(1).atStartOfDay(now.getZone());
        midnight.setInitialDelay((int) Duration.between(now, tomorrow).toMillis() + 1);
        midnight.restart();
    }

    private void addNewTab() {
        addTab(TabTitle.now(null), true);
    }

    private EditorTab addTab(TabTitle title, boolean select) {
        EditorTab tab = new EditorTab(title);
        tab.editor.addMouseListener(new TextAreaMouseListener());
        setNodeIcon(tab.tree);
        tabs.addTab(title.display(LocalDate.now()), null, tab, title.tooltip());
        if (select) tabs.setSelectedComponent(tab);
        return tab;
    }

    private void closeTab(int index) {
        tab(index).cancelPreview();
        tab(index).search.dispose();
        JsonTreeMenu.cancelExpansion(tab(index).tree);
        tabs.removeTabAt(index);
        if (tabs.getTabCount() == 0) addNewTab();
    }

    private EditorTab tab(int index) {
        return (EditorTab) tabs.getComponentAt(index);
    }

    private EditorTab activeTab() {
        return (EditorTab) tabs.getSelectedComponent();
    }

    private JTextArea getTextArea() {
        return activeTab().editor;
    }

    private void formatJson() {
        activeTab().format();
    }

    private void setNodeIcon(JTree tree) {
        tree.setCellRenderer(new DefaultTreeCellRenderer() {
            private final Icon object = new ImageIcon(getClass().getResource("resources/o.gif"));
            private final Icon array = new FlatAbstractIcon(16, 16, null) {
                @Override protected void paintIcon(Component c, Graphics2D g) {
                    g.setColor(c.getForeground());
                    g.setStroke(new BasicStroke(1.5f));
                    g.draw(FlatUIUtils.createPath(false, 6, 2.5, 3, 2.5, 3, 13.5, 6, 13.5));
                    g.draw(FlatUIUtils.createPath(false, 10, 2.5, 13, 2.5, 13, 13.5, 10, 13.5));
                }
            };
            private final Icon number = new ImageIcon(getClass().getResource("resources/n.gif"));
            private final Icon text = new ImageIcon(getClass().getResource("resources/v.gif"));
            private final Icon nil = new ImageIcon(getClass().getResource("resources/k.gif"));

            @Override
            public Component getTreeCellRendererComponent(JTree tree, Object value, boolean sel,
                    boolean expanded, boolean leaf, int row, boolean hasFocus) {
                super.getTreeCellRendererComponent(tree, value, sel, expanded, leaf, row, hasFocus);
                JsonToken element = ((JsonTreeNode) value).type;
                if (element == null || element == JsonToken.START_OBJECT) setIcon(object);
                else if (element == JsonToken.START_ARRAY) setIcon(array);
                else if (element == JsonToken.VALUE_NULL) setIcon(nil);
                else if (element.isNumeric()) setIcon(number);
                else setIcon(text);
                return this;
            }
        });
    }

    private void showMessageDialog(String title,String msg){
        if(msg==null) msg = "";
        JDialog dlg = new JDialog(getFrame());
        dlg.setTitle(title);
        dlg.setMinimumSize(new Dimension(350, 160));
        BorderLayout layout = new BorderLayout();
        dlg.getContentPane().setLayout(layout);
        dlg.getContentPane().add(new JLabel("异常信息："),  BorderLayout.NORTH);
        JTextArea ta = new JTextArea();
        ta.setLineWrap(true);
        ta.setText(msg);
        ta.setWrapStyleWord(true);
        dlg.getContentPane().add(new JScrollPane(ta), BorderLayout.CENTER);
        MainApp.getApplication().show(dlg);
    }

    private void changeLayout() {
        JSplitPane splitPane = activeTab().split;
        if (splitPane.getOrientation() == JSplitPane.VERTICAL_SPLIT) {
            splitPane.setOrientation(JSplitPane.HORIZONTAL_SPLIT);
            splitPane.setDividerLocation(0.45);
        } else {
            splitPane.setOrientation(JSplitPane.VERTICAL_SPLIT);
            splitPane.setDividerLocation(0.45);
        }
    }

    private class TextAreaMouseListener implements MouseListener{

        public void mouseClicked(MouseEvent e) {}

        public void mousePressed(MouseEvent e) {}

        public void mouseReleased(MouseEvent e) {
            if (e.isPopupTrigger()) {
                JPopupMenu popMenu = new JPopupMenu();
                JMenuItem mtCopy = new JMenuItem(resourceMap.getString("mtCopy.text"));
                JMenuItem mtPaste = new JMenuItem(resourceMap.getString("mtPaste.text"));
                JMenuItem mtSelAll = new JMenuItem(resourceMap.getString("mtSelAll.text"));
                JMenuItem mtClean = new JMenuItem(resourceMap.getString("mtClean.text"));

                popMenu.add(mtCopy);
                popMenu.add(mtPaste);
                popMenu.add(mtSelAll);
                popMenu.add(mtClean);
                JTextArea ta = getTextArea();
                if(ta.getSelectedText() == null || ta.getSelectedText().length()==0){
                    mtCopy.setEnabled(false);
                }

                mtCopy.addActionListener(new TextAreaMenuItemActionListener(1));
                mtPaste.addActionListener(new TextAreaMenuItemActionListener(2));
                mtSelAll.addActionListener(new TextAreaMenuItemActionListener(3));
                mtClean.addActionListener(new TextAreaMenuItemActionListener(4));
                popMenu.show(e.getComponent(), e.getX(), e.getY());
            }
        }

        public void mouseEntered(MouseEvent e) {}

        public void mouseExited(MouseEvent e) {}

    }

    private class TextAreaMenuItemActionListener implements ActionListener{
        private int optType;
        private String str;
        /**
         * optType 1:复制;2:粘贴;3:全选;4:清空
         * @param optType
         */
        public TextAreaMenuItemActionListener(int optType){
            this.optType = optType;
        }
        public void actionPerformed(ActionEvent e) {
            if(optType==1){
                getTextArea().copy();
            }else if(optType==2){
                getTextArea().paste();
                formatJson();
            }else if(optType==3){
                getTextArea().selectAll();
            }else if(optType==4){
                getTextArea().setText("");
            }
        }
    }//end TreeNodeCopyActionListener

    private Path chooseFile(int mode, String suggestedName) {
        String title = suggestedName != null ? "另存为 JSON 文件"
                : resourceMap.getString(mode == FileDialog.LOAD ? "openDlg.text" : "closeDlg.text");
        FileDialog dialog = new FileDialog(getFrame(), title, mode);
        try {
            if (suggestedName != null) dialog.setFile(suggestedName);
            dialog.setVisible(true);
            return JsonFiles.selection(dialog.getDirectory(), dialog.getFile());
        } finally {
            dialog.dispose();
        }
    }

    private void openFileAction() {
        Path path = chooseFile(FileDialog.LOAD, null);
        if (path == null) return;
        EditorTab destination = activeTab();
        if (!destination.canOpenInPlace()) {
            destination = addTab(TabTitle.now(path.getFileName().toString()), true);
        }
        destination.open(path);
    }

    private boolean confirmOverwrite(Path target) {
        return JOptionPane.showConfirmDialog(getFrame(), "文件已存在，是否覆盖？\n" + target,
                "确认覆盖", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    private void saveFileAction(EditorTab source, boolean asJson) {
        if (source.isOpeningFile()) {
            JOptionPane.showMessageDialog(getFrame(), "文件正在打开，请等内容加载完成后再保存。");
            return;
        }
        if (saving) {
            JOptionPane.showMessageDialog(getFrame(), "正在保存文件，请稍后再试。");
            return;
        }
        Path selected = chooseFile(FileDialog.SAVE, asJson ? source.title.jsonFileName() : null);
        Path path = asJson ? JsonFiles.jsonTarget(selected, this::confirmOverwrite) : selected;
        if (path == null) return;
        long snapshot = source.revision();
        writeFile(path, source.editor.getText(), () -> source.markSaved(snapshot));
    }

    private void setSaving(boolean saving) {
        this.saving = saving;
        updateMenus();
    }

    private void writeFile(Path path, String text, Runnable onSaved) {
        setSaving(true);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws IOException {
                JsonFiles.save(path, text);
                return null;
            }

            @Override protected void done() {
                setSaving(false);
                try {
                    get();
                    onSaved.run();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    showMessageDialog("保存文件失败", path + "\n" + ex.getCause().getMessage());
                }
            }
        }.execute();
    }
}
