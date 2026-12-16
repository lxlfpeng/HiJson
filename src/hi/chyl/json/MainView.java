package hi.chyl.json;

import com.formdev.flatlaf.FlatClientProperties;
import com.google.gson.JsonElement;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FileDialog;
import java.awt.FlowLayout;
import java.awt.Image;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.EventObject;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.IntConsumer;
import javax.swing.ActionMap;
import javax.swing.ButtonGroup;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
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
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToolBar;
import javax.swing.JTree;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.text.Document;
import javax.swing.text.Segment;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.TreeNode;
import javax.swing.tree.TreePath;
import org.apache.commons.lang.StringEscapeUtils;
import org.jdesktop.application.Application;
import org.jdesktop.application.FrameView;
import org.jdesktop.application.ResourceMap;
import org.jdesktop.application.SingleFrameApplication;

public class MainView extends FrameView {
    private JDialog     aboutBox;
    private final JTabbedPane tabs = new JTabbedPane(JTabbedPane.TOP, JTabbedPane.SCROLL_TAB_LAYOUT);
    private final Appearance appearance;
    private boolean saving;
    private boolean isTxtFindDlgOpen = false;
    private boolean isTreeFinDlgdOpen = false;
    private List<TreePath> treePathLst = new ArrayList<TreePath>();
    private int curPos = 0;
    private ResourceMap resourceMap;
    private final Path sessionFile;
    private final JCheckBoxMenuItem restoreOnStartup = new JCheckBoxMenuItem("启动时恢复上次会话");
    
    public MainView(SingleFrameApplication app, Appearance appearance) {
        super(app);
        this.appearance = appearance;
        sessionFile = app.getContext().getLocalStorage().getDirectory().toPath().resolve("session.json");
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

            public void willExit(EventObject event) {}
        });
    }


    private void initUI(){
        
        Image ico = new ImageIcon(getClass().getResource("resources/json.png")).getImage();
        getFrame().setIconImage(ico);
        setToolBar(createToolBar());
        setMenuBar(createMenuBar());
        initTabbedContainer();
        setComponent(tabs);
    }

    private JToolBar createToolBar(){
        JToolBar toolbar = new JToolBar();
        final JTextField textField = new JTextField();
        textField.setMaximumSize(new Dimension(180,25));
        JButton btnAppTitle = new JButton("标题修改");
        JButton btnFormat = new JButton("格式化(F)");
        JButton btnClean = new JButton("清空(D)");
        JButton btnParse = new JButton("粘贴(V)");
        JButton btnNewLine = new JButton("清除(\\n)");
        JButton btnXG = new JButton("清除(\\)");
        JButton btnTxtFind = new JButton("文本查找");
        JButton btnNodeFind = new JButton("节点查找");
        JButton btnNewTab = new JButton("新标签(N)");
        JButton btnSelTabName = new JButton("标签名修改");
        JButton btnCloseTab = new JButton("关闭标签");
        
        toolbar.setFloatable(false);
        toolbar.setRollover(true);

        btnAppTitle.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                getFrame().setTitle(textField.getText());
            }
        });
        btnFormat.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                formatJson();
            }
        });

        btnClean.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                  JTextArea ta = getTextArea();
                  if(ta!=null){
                      ta.setText("");
                  }

            }
        });
        
        btnParse.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                 JTextArea ta = getTextArea();
                 if(ta!=null){
                      ta.paste();
                      formatJson();
                 }
            }
        });

        btnNewLine.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                JTextArea ta = getTextArea();
                 if(ta!=null){
                      ta.setText(ta.getText().replaceAll("\n", ""));
                 }
            }
        });

        btnXG.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                 JTextArea ta = getTextArea();
                 if(ta!=null){
                      ta.setText(ta.getText().replaceAll("\\\\", ""));
                 }
            }
        });

        btnTxtFind.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                if(isTxtFindDlgOpen) return;
                showFindDialog(1, "文本查找对话框");
            }
        });

        btnNodeFind.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                if(isTreeFinDlgdOpen) return;
                showFindDialog(2, "树节点查找对话框");
            }
        });

        btnSelTabName.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                int selIndex = getTabIndex();
                if(selIndex>=0){
                    tabs.setTitleAt(selIndex, textField.getText());
                }
            }
        });

        btnNewTab.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                addTab("NewTab",true);
            }
        });

        btnCloseTab.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                int selIndex = getTabIndex();
                if(selIndex >= 0){
                    closeTab(selIndex);
                }
            }
        });
        toolbar.add(btnNewTab);
        toolbar.add(btnCloseTab);
        toolbar.add(btnFormat);
        toolbar.add(btnClean);
        toolbar.add(btnParse);
        toolbar.add(btnNewLine);
        toolbar.add(btnXG);
        toolbar.add(btnNodeFind);
        toolbar.add(btnTxtFind);
        toolbar.addSeparator(new Dimension(30, 20));
        toolbar.add(textField);
        toolbar.add(btnAppTitle);
        toolbar.add(btnSelTabName);
        return toolbar;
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

        JMenuItem menuItemOpenFile = createMenuItem("menuItemOpenFile", KeyEvent.VK_O);
        menuItemOpenFile.addActionListener(new ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                openFileAction();
            }
        });
        fileMenu.add(menuItemOpenFile);
        
        JMenuItem menuItemSaveFile = createMenuItem("menuItemSaveFile", KeyEvent.VK_S);
        menuItemSaveFile.addActionListener(new ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                saveFileAction(menuItemSaveFile);
            }
        });
        fileMenu.add(menuItemSaveFile);



        JMenuItem exitMenuItem = new JMenuItem();
        ActionMap actionMap = Application.getInstance(MainApp.class).getContext().getActionMap(MainView.class, this);
        exitMenuItem.setAction(actionMap.get("quit"));
        exitMenuItem.setName("exitMenuItem");
        exitMenuItem.setText(resourceMap.getString("exitMenu.text"));
        fileMenu.add(exitMenuItem);

        menuBar.add(fileMenu);

        editMenu.setText(resourceMap.getString("editMenu.text"));

        JMenuItem menuItemClean = createMenuItem("menuItemClean", KeyEvent.VK_D);
        menuItemClean.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                getTextArea().setText("");
            }
        });
        editMenu.add(menuItemClean);

        JMenuItem menuItemFormat = createMenuItem("menuItemFormat", KeyEvent.VK_F);
        menuItemFormat.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent evt) {
                formatJson();
            }
        });
        editMenu.add(menuItemFormat);

        menuBar.add(editMenu);

        toolMenu.setText(resourceMap.getString("toolMenu.text"));

        JMenuItem menuItemLayout = createMenuItem("menuItemLayout", KeyEvent.VK_L);
        menuItemLayout.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                changeLayout();
            }
        });
        toolMenu.add(menuItemLayout);

        

        JMenuItem menuItemNew = createMenuItem("menuItemNew", KeyEvent.VK_N);
        menuItemNew.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                addTab("NewTab", true);
            }
        });
        toolMenu.add(menuItemNew);

        JMenuItem menuItemCode = createMenuItem("menuItemCode", KeyEvent.VK_T);
        menuItemCode.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                codeChangeAction();
            }
        });
        toolMenu.add(menuItemCode);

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
                        Files.deleteIfExists(sessionFile);
                    }
                } catch (IOException ex) {
                    restoreOnStartup.setSelected(!enabled);
                    showMessageDialog(enabled ? "无法保存会话" : "无法删除已保存的会话", ex.getMessage());
                }
            }
        });
        ButtonGroup themes = new ButtonGroup();
        JRadioButtonMenuItem light = new JRadioButtonMenuItem("亮色模式", !appearance.isDark());
        JRadioButtonMenuItem dark = new JRadioButtonMenuItem("暗色模式", appearance.isDark());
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
            session.tabs.add(new EditorSession.Tab(tabs.getTitleAt(i), tab(i).editor.getText()));
        }
        session.save(sessionFile);
    }

    private EditorSession loadSession() {
        try {
            return EditorSession.load(sessionFile);
        } catch (IOException ex) {
            SwingUtilities.invokeLater(new Runnable() {
                public void run() {
                    showMessageDialog("无法恢复上次会话", "已保留原会话文件。\n" + sessionFile);
                }
            });
            return null;
        }
    }

    private void initTabbedContainer() {
        tabs.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_CLOSABLE, true);
        tabs.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_CLOSE_CALLBACK, (IntConsumer) this::closeTab);
        tabs.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_CLOSE_TOOLTIPTEXT, "关闭标签");
        tabs.addChangeListener(e -> resetSearch());
        EditorSession session = loadSession();
        restoreOnStartup.setSelected(session != null);
        if (session == null || session.tabs.isEmpty()) {
            addTab("Welcome!", true);
        } else {
            for (EditorSession.Tab saved : session.tabs) {
                addTab(saved.title, false).restore(saved.text);
            }
            tabs.setSelectedIndex(session.selectedIndex);
        }
    }

    private void resetSearch() {
        treePathLst.clear();
        curPos = 0;
    }

    public void showAboutBox() {
        if (aboutBox == null) {
            JFrame mainFrame = MainApp.getApplication().getMainFrame();
            aboutBox = new MainAboutBox(mainFrame);
            aboutBox.setLocationRelativeTo(mainFrame);
        }
        MainApp.getApplication().show(aboutBox);
    }

    private EditorTab addTab(String title, boolean select) {
        EditorTab tab = new EditorTab();
        tab.editor.addMouseListener(new TextAreaMouseListener());
        setNodeIcon(tab.tree);
        tab.tree.addPropertyChangeListener("model", e -> {
            if (tab == activeTab()) resetSearch();
        });
        tabs.addTab(title, tab);
        if (select) tabs.setSelectedComponent(tab);
        return tab;
    }

    private void closeTab(int index) {
        tab(index).cancelPreview();
        tabs.removeTabAt(index);
        if (tabs.getTabCount() == 0) addTab("Welcome!", true);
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

    private JTree getTree() {
        return activeTab().tree;
    }

    private void formatJson() {
        activeTab().format();
    }

    private void setNodeIcon(JTree tree) {
        tree.setCellRenderer(new DefaultTreeCellRenderer() {
            private final Icon object = new ImageIcon(getClass().getResource("resources/o.gif"));
            private final Icon array = new ImageIcon(getClass().getResource("resources/a.gif"));
            private final Icon number = new ImageIcon(getClass().getResource("resources/n.gif"));
            private final Icon text = new ImageIcon(getClass().getResource("resources/v.gif"));
            private final Icon nil = new ImageIcon(getClass().getResource("resources/k.gif"));

            @Override
            public Component getTreeCellRendererComponent(JTree tree, Object value, boolean sel,
                    boolean expanded, boolean leaf, int row, boolean hasFocus) {
                super.getTreeCellRendererComponent(tree, value, sel, expanded, leaf, row, hasFocus);
                JsonElement element = ((JsonTreeNode) value).value;
                if (element == null || element.isJsonObject()) setIcon(object);
                else if (element.isJsonArray()) setIcon(array);
                else if (element.isJsonNull()) setIcon(nil);
                else if (element.getAsJsonPrimitive().isNumber()) setIcon(number);
                else setIcon(text);
                return this;
            }
        });
    }

    private void showMessageDialog(String title,String msg){
        if(msg==null) msg = "";
        String ex = "com.google.gson.stream.MalformedJsonException:";
        int index = msg.indexOf(ex);
        if(index>=0){
            msg = msg.substring(index+ex.length());
        }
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

    private void modifyDialgTitle(JDialog dlg,boolean flag,int n){
        String[] tmp = dlg.getTitle().split("-");
        if(n==-1){
            dlg.setTitle(tmp[0] + "-" + "  ==");
            return;
        }
        if (flag) {
            dlg.setTitle(tmp[0] + "-" + "  找到了^_^");
        } else {
            dlg.setTitle(tmp[0] + "-" + "  没找到╮(╯_╰)╭");
        }
    }

    private TreePath expandTreeNode(JTree tree,TreeNode[] arr, Boolean expand) {
        TreePath[] tp = new TreePath[arr.length];
        tp[0] = new TreePath(arr[0]);
        int pos = 0;
        for (int i = 1; i < arr.length; i++) {
            tp[i] = tp[i - 1].pathByAddingChild(arr[i]);
        }
        for (int i = 0; i < arr.length; i++) {
            if (expand) {
                tree.expandPath(tp[i]);
            } else {
                tree.collapsePath(tp[i]);
            }
            pos = i;
        }
        return tp[pos];
    }

    private void findTreeChildValue(String findText,List<TreePath> treePathLst) {
        JTree tree = getTree();
        DefaultMutableTreeNode root = (DefaultMutableTreeNode)tree.getModel().getRoot();
        Enumeration e = root.depthFirstEnumeration();
        treePathLst.clear();
        curPos = 0;
        while (e.hasMoreElements()) {
            DefaultMutableTreeNode node = (DefaultMutableTreeNode) e.nextElement();
            if (node.isLeaf()) {
                String str = node.toString();
                if (str.indexOf(findText) >= 0) {
                    tree.expandPath(new TreePath(node.getPath()));
                    TreePath tp = expandTreeNode(tree,node.getPath(), true);
                    treePathLst.add(tp);
                }
            }
        }
        if(!treePathLst.isEmpty()){
            tree.setSelectionPath(treePathLst.get(0));
            tree.scrollPathToVisible(treePathLst.get(0));
        }
//        return treePathLst;
    }

    /**
     * 打开查找对话框
     * @param type 查找类型（1：文本查找，2树节点查找）
     * @param title 打开的窗口标题名称
     */
    private void showFindDialog(final int type,String title){
        final  JDialog openDlg = new JDialog(getFrame());
        openDlg.setTitle(title);
        openDlg.setModal(false);
        openDlg.setSize(500,70);
        openDlg.setResizable(false);
        java.awt.Container pane =  openDlg.getContentPane();
        FlowLayout layout = new FlowLayout(FlowLayout.LEFT);
        pane.setLayout(layout);
        JButton btnFind = new JButton("查找");
        JButton btnNext = new JButton("下一个");
        JButton btnPrev = new JButton("上一个");
        final JTextField textFieldFind = new JTextField(50);
        pane.add(textFieldFind);
        pane.add(btnFind);
        pane.add(btnPrev);
        pane.add(btnNext);
        //从头开始查找
        btnFind.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                boolean flag = false;
                modifyDialgTitle(openDlg,flag,-1);
                if(type==1){
                    flag =  startSegmentFindOrReplaceOperation(getTextArea(),textFieldFind.getText(), true, true,true);
                }else{
                    findTreeChildValue(textFieldFind.getText(),treePathLst);
                    if(!treePathLst.isEmpty()) flag = true;
                }
                modifyDialgTitle(openDlg,flag,1);
            }
        });
        //向下查找
        btnNext.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                boolean flag = false;
                modifyDialgTitle(openDlg,flag,-1);
                JTree tree = getTree();
                if(type==1){
                    flag =  startSegmentFindOrReplaceOperation(getTextArea(),textFieldFind.getText(), true, true,false);
                }else{
                    curPos++;
                    if(curPos<treePathLst.size()){
                        tree.setSelectionPath(treePathLst.get(curPos));
                        tree.scrollPathToVisible(treePathLst.get(curPos));
                        flag = true;
                    }else{
                        curPos = treePathLst.size() - 1;
                    }
                }
                modifyDialgTitle(openDlg,flag,1);
            }
        });
        //向上查找
        btnPrev.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                boolean flag = false;
                JTree tree = getTree();
                modifyDialgTitle(openDlg,flag,-1);
                 if(type==1){
                    flag = startSegmentFindOrReplaceOperation(getTextArea(),textFieldFind.getText(), true, false,false);
                }else{
                    curPos--;
                    if(curPos>=0){
                        tree.setSelectionPath(treePathLst.get(curPos));
                        tree.scrollPathToVisible(treePathLst.get(curPos));
                        flag = true;
                    }else{
                        curPos = 0;
                    }
                }
                modifyDialgTitle(openDlg,flag,1);
            }
        });

        openDlg.addWindowListener(new WindowListener() {
            public void windowOpened(WindowEvent e) {}
            public void windowClosing(WindowEvent e) {
                treePathLst.clear();
                if(type == 1){
                    isTxtFindDlgOpen = false;
                }else{
                    isTreeFinDlgdOpen = false;
                }
            }
            public void windowClosed(WindowEvent e) { }
            public void windowIconified(WindowEvent e) {}
            public void windowDeiconified(WindowEvent e) {}
            public void windowActivated(WindowEvent e) {}
            public void windowDeactivated(WindowEvent e) {}
        });

        MainApp.getApplication().show(openDlg);

        if(type == 1){
            isTxtFindDlgOpen = true;
        }else{
            isTreeFinDlgdOpen = true;
        }
    }

    /**
     * 文本内容查找定位
     * @param key 要查找的字符串
     * @param ignoreCase 是否区分大小写
     * @param down  查找方向（向上false，向下true）
     * @param isFirst 是否从开头开始查找
     * @return
     */
    public boolean startSegmentFindOrReplaceOperation(JTextArea textArea, String key, boolean ignoreCase, boolean down,boolean isFirst) {
        int length = key.length();
        Document doc = textArea.getDocument();
        int offset = textArea.getCaretPosition();
        int charsLeft = doc.getLength() - offset;
        if(charsLeft <=0 ){
            offset = 0;
            charsLeft = doc.getLength() - offset;
        }
        if (!down) {
            offset -= length;
            offset--;
            charsLeft = offset;
        }
        if(isFirst){
            offset = 0;
            charsLeft = doc.getLength() - offset;
        }
        Segment text = new Segment();
        text.setPartialReturn(true);
        try {
            while (charsLeft > 0) {
                doc.getText(offset, length, text);
                if ((ignoreCase == true && text.toString().equalsIgnoreCase(key))
                        || (ignoreCase == false && text.toString().equals(key))) {
                    textArea.requestFocus();////焦点,才能能看到效果
                    textArea.setSelectionStart(offset);
                    textArea.setSelectionEnd(offset + length);
                    return true;
                }
                charsLeft--;
                if (down) {
                    offset++;
                } else {
                    offset--;
                }

            }
        } catch (Exception e) {

        }
        return false;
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


    private Path chooseFile(int mode) {
        String title = resourceMap.getString(mode == FileDialog.LOAD ? "openDlg.text" : "closeDlg.text");
        FileDialog dialog = new FileDialog(getFrame(), title, mode);
        try {
            dialog.setVisible(true);
            return JsonFiles.selection(dialog.getDirectory(), dialog.getFile());
        } finally {
            dialog.dispose();
        }
    }

    private void openFileAction() {
        Path path = chooseFile(FileDialog.LOAD);
        if (path != null) activeTab().open(path);
    }

    private void codeChangeAction(){
        javax.swing.JDialog dlg = new javax.swing.JDialog(getFrame());
        dlg.setTitle(resourceMap.getString("menuItemCode.text"));
        dlg.setSize(500, 350);
        dlg.setMinimumSize(new Dimension(500, 350));
        JSplitPane spiltPane2 = new JSplitPane();
        spiltPane2.setDividerLocation(150);
        spiltPane2.setOrientation(JSplitPane.VERTICAL_SPLIT);

        final JTextArea textAreaSrc = new JTextArea();
        final JTextArea textAreaDest = new JTextArea();
        textAreaSrc.setLineWrap(true);
        textAreaDest.setLineWrap(true);

        spiltPane2.setTopComponent(new JScrollPane(textAreaSrc));
        spiltPane2.setBottomComponent(new JScrollPane(textAreaDest));

        JButton btnOK = new JButton("转换");
        btnOK.setSize(50, 25);
        java.awt.Container pane = dlg.getContentPane();
        BorderLayout layout = new BorderLayout();
        //layout.addLayoutComponent(spiltPane, BorderLayout.CENTER);
       // layout.addLayoutComponent(btnOK, BorderLayout.SOUTH);
        pane.setLayout(layout);
        pane.add(spiltPane2,  BorderLayout.CENTER);
        pane.add(btnOK,  BorderLayout.SOUTH);

        btnOK.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                String str = textAreaSrc.getText();
                str = StringEscapeUtils.unescapeJava(str);
                textAreaDest.setText(str);
            }
        });
        MainApp.getApplication().show(dlg);

    }

    private void saveFileAction(JMenuItem save) {
        Path path = chooseFile(FileDialog.SAVE);
        if (path == null) return;
        String text = getTextArea().getText();
        save.setEnabled(false);
        saving = true;
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws IOException {
                JsonFiles.save(path, text);
                return null;
            }

            @Override protected void done() {
                saving = false;
                save.setEnabled(true);
                try {
                    get();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    showMessageDialog("保存文件失败", path + "\n" + ex.getCause().getMessage());
                }
            }
        }.execute();
    }
}
