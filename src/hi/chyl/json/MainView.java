package hi.chyl.json;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Image;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentEvent;
import java.awt.event.ComponentListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.EventObject;
import java.util.List;
import javax.swing.ActionMap;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBoxMenuItem;
import org.jdesktop.application.SingleFrameApplication;
import org.jdesktop.application.FrameView;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToolBar;
import javax.swing.JTree;
import javax.swing.JViewport;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.text.Document;
import javax.swing.text.Segment;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreeNode;
import javax.swing.tree.TreePath;
import org.apache.commons.lang.StringEscapeUtils;
import org.apache.commons.lang.StringUtils;
import org.fife.ui.rsyntaxtextarea.RSyntaxDocument;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.SyntaxConstants;
import org.fife.ui.rsyntaxtextarea.SyntaxScheme;
import org.fife.ui.rsyntaxtextarea.Token;
import org.fife.ui.rtextarea.RTextScrollPane;
import org.jdesktop.application.Application;
import org.jdesktop.application.ResourceMap;
import org.netbeans.swing.tabcontrol.DefaultTabDataModel;
import org.netbeans.swing.tabcontrol.TabData;
import org.netbeans.swing.tabcontrol.TabDataModel;
import org.netbeans.swing.tabcontrol.TabbedContainer;

public class MainView extends FrameView {
    private JDialog     aboutBox;
    private TabDataModel tabDataModel;
    private TabbedContainer  tabbedContainer;
    private boolean isTxtFindDlgOpen = false;
    private boolean isTreeFinDlgdOpen = false;
    private List<TreePath> treePathLst = new ArrayList<TreePath>();
    private int curPos = 0;
    private ResourceMap resourceMap;
    private final Path sessionFile;
    private final JCheckBoxMenuItem restoreOnStartup = new JCheckBoxMenuItem("启动时恢复上次会话");
    
    public MainView(SingleFrameApplication app) {
        super(app);
        sessionFile = app.getContext().getLocalStorage().getDirectory().toPath().resolve("session.json");
        resourceMap = Application.getInstance(MainApp.class).getContext().getResourceMap(MainView.class);
        initUI();
        app.addExitListener(new Application.ExitListener() {
            public boolean canExit(EventObject event) {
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
        setComponent(tabbedContainer);
    }

    private JToolBar createToolBar(){
        JToolBar toolbar = new JToolBar();
        final JTextField textField = new JTextField();
        textField.setMaximumSize(new Dimension(180,25));
        JButton btnAppTitle = new JButton("标题修改");
        JButton btnFormat = new JButton("格式化(F)");
        JButton btnClean = new JButton("清空(D)");
        JButton btnParse = new JButton("粘帖(V)");
        JButton btnNewLine = new JButton("清除(\\n)");
        JButton btnXG = new JButton("清除(\\)");
        JButton btnTxtFind = new JButton("文本查找");
        JButton btnNodeFind = new JButton("节点查找");
        JButton btnNewTab = new JButton("新标签(N)");
        JButton btnSelTabName = new JButton("标签名修改");
        JButton btnCloseTab = new JButton("关闭标签");
        
        //btnFormat.setBackground(Color.GREEN);

        btnAppTitle.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                System.out.println(textField.getText());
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
                    tabDataModel.setText(selIndex, textField.getText());
                    System.out.println("Modify HashCode : " + getTree(selIndex).hashCode() + " . TabTitle : " + textField.getText() + " !");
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
                    tabDataModel.removeTab(selIndex);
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
        return tabbedContainer.getSelectionModel().getSelectedIndex();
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
                openFileAction(getTextArea());
            }
        });
        fileMenu.add(menuItemOpenFile);
        
        JMenuItem menuItemSaveFile = createMenuItem("menuItemSaveFile", KeyEvent.VK_S);
        menuItemSaveFile.addActionListener(new ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                saveFileAction(getTextArea());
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
        for (TabData tab : tabDataModel.getTabs()) {
            session.tabs.add(new EditorSession.Tab(tab.getText(), getTextArea(tab).getText()));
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

    private TabData restoreTab(EditorSession.Tab saved) {
        TabData tab = newTabData(saved.title, saved.title, null);
        RSyntaxTextArea editor = (RSyntaxTextArea) getTextArea(tab);
        editor.setText(saved.text);
        editor.discardAllEdits();
        editor.setCaretPosition(0);
        if (saved.text.trim().isEmpty()) return tab;
        try {
            // Rebuild the tree without formatting or modifying drafts.
            JsonElement element = new JsonParser().parse(saved.text);
            setJsonTree(getTree(tab), element);
        } catch (JsonParseException ex) {
            // Incomplete JSON is a valid editor draft. Leave its tree empty.
        }
        return tab;
    }

    private void initTabbedContainer() {
        EditorSession session = loadSession();
        restoreOnStartup.setSelected(session != null);
        TabData[] tabs;
        int selected = 0;
        if (session == null || session.tabs.isEmpty()) {
            tabs = new TabData[] { newTabData("Welcome!", "This is a Tab!", null) };
        } else {
            tabs = new TabData[session.tabs.size()];
            for (int i = 0; i < tabs.length; i++) {
                tabs[i] = restoreTab(session.tabs.get(i));
            }
            selected = session.selectedIndex;
        }
        tabDataModel = new DefaultTabDataModel(tabs);
        tabbedContainer = new TabbedContainer(tabDataModel, TabbedContainer.TYPE_EDITOR);
        tabbedContainer.getSelectionModel().setSelectedIndex(selected);
        tabbedContainer.setShowCloseButton(true);

        tabbedContainer.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                //System.out.println("@@@:TabbedContainerActionCommand = "+e.getActionCommand());
                if("select".equalsIgnoreCase(e.getActionCommand())){
                    treePathLst.clear();
                }
            }
        });

    }

    public void showAboutBox() {
        if (aboutBox == null) {
            JFrame mainFrame = MainApp.getApplication().getMainFrame();
            aboutBox = new MainAboutBox(mainFrame);
            aboutBox.setLocationRelativeTo(mainFrame);
        }
        MainApp.getApplication().show(aboutBox);
    }

    private TabData newTabData(String tabName,String tabTip,Icon icon){
        final JSplitPane splitPane = new JSplitPane();
        splitPane.addComponentListener(new ComponentListener() {
            public void componentResized(ComponentEvent e) {
                 splitPane.setDividerLocation(0.45);
            }
            public void componentMoved(ComponentEvent e) {}
            public void componentShown(ComponentEvent e) {}
            public void componentHidden(ComponentEvent e) {}
        });

        RSyntaxTextArea textArea = newTextArea();
       
//        textArea.set
        RTextScrollPane sp = new RTextScrollPane(textArea);
        sp.setFoldIndicatorEnabled(true);
        splitPane.setLeftComponent(sp);
        //splitPane.setLeftComponent(new JScrollPane(textArea));

        final JSplitPane rightSplitPane = new JSplitPane();
        rightSplitPane.addComponentListener(new ComponentListener() {
            public void componentResized(ComponentEvent e) {
                int w = rightSplitPane.getWidth();
                if(w>500){
                    rightSplitPane.setDividerLocation((w-220)/(w*1.0f));
                }else{
                    rightSplitPane.setDividerLocation(0.8);
                }
            }
            public void componentMoved(ComponentEvent e) {}
            public void componentShown(ComponentEvent e) {}
            public void componentHidden(ComponentEvent e) {}
        });
        
        JTree tree = newTree();

        rightSplitPane.setLeftComponent(new JScrollPane(tree));
        JTable table = newTable();
        rightSplitPane.setRightComponent(new JScrollPane(table));

        splitPane.setRightComponent(rightSplitPane);
        
        TabData tabData = new TabData(splitPane, icon, tabName, tabTip);
        
        return tabData;
    }

    private RSyntaxTextArea newTextArea(){
//        JTextArea textArea = new JTextArea();
//        textArea.setAutoscrolls(true);
////      textArea.getDocument().addUndoableEditListener(undoMg);
//        textArea.addMouseListener(new TextAreaMouseListener());
        RSyntaxTextArea textArea = new RSyntaxTextArea();
        textArea.setSyntaxEditingStyle(SyntaxConstants.SYNTAX_STYLE_JAVASCRIPT);
        ((RSyntaxDocument) textArea.getDocument()).setSyntaxStyle(new JsonTokenMaker());
        textArea.setCodeFoldingEnabled(true);
        textArea.setAntiAliasingEnabled(true);
        textArea.setAutoscrolls(true);

        SyntaxScheme scheme = textArea.getSyntaxScheme();
//        scheme.getStyle(Token.COMMENT_KEYWORD).foreground = Color.red;
//      scheme.getStyle(Token.DATA_TYPE).foreground = Color.blue;
        scheme.getStyle(Token.LITERAL_STRING_DOUBLE_QUOTE).foreground = Color.BLUE;
        scheme.getStyle(Token.LITERAL_NUMBER_DECIMAL_INT).foreground = new Color(164, 0, 0);
        scheme.getStyle(Token.LITERAL_NUMBER_FLOAT).foreground = new Color(164, 0, 0);
        scheme.getStyle(Token.LITERAL_BOOLEAN).foreground = Color.RED;
        scheme.getStyle(Token.OPERATOR).foreground = Color.BLACK;
        textArea.revalidate();
        textArea.addMouseListener(new TextAreaMouseListener());
       
        return textArea;
    }

    private JTree newTree(){
        JsonTreeNode root = new JsonTreeNode("JSON", null);
        DefaultTreeModel model = new DefaultTreeModel(root);
        JTree tree = new JTree(model);
        tree.addTreeSelectionListener(new javax.swing.event.TreeSelectionListener() {
            public void valueChanged(javax.swing.event.TreeSelectionEvent evt) {
                treeSelection(getTree(),getTable());
            }
        });
        setNodeIcon(tree);
        JsonTreeMenu.install(tree);
        return tree;
    }

    private JTable newTable(){
        String col[] ={"key","value"};
        DefaultTableModel tm = new DefaultTableModel();
        tm.setColumnCount(2);
        tm.setColumnIdentifiers(col);
        JTable table = new JTable(tm);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setAutoscrolls(true);
        table.setMinimumSize(new Dimension(160, 100));
        return table;
    }

    private void treeSelection(JTree tree,JTable table){
        JsonTreeNode selNode = (JsonTreeNode) tree.getLastSelectedPathComponent();
        if (selNode == null) return;
        DefaultTableModel tm = (DefaultTableModel) table.getModel();
        int rows = selNode.isLeaf() ? 1 : selNode.getChildCount();
        tm.setRowCount(rows);
        for (int i = 0; i < rows; i++) {
            JsonTreeNode row = selNode.isLeaf() ? selNode : (JsonTreeNode) selNode.getChildAt(i);
            tm.setValueAt(row.key(), i, 0);
            tm.setValueAt(row.displayValue(), i, 1);
        }
        table.setModel(tm);
        TableColumn column0 = table.getColumnModel().getColumn(0);
        column0.setPreferredWidth(getPreferredWidthForColumn(table,column0));
        TableColumn column1 = table.getColumnModel().getColumn(1);
        column1.setPreferredWidth(getPreferredWidthForColumn(table,column1));
        table.updateUI();
    }

    private int addTab(String tabName,boolean isSel){
        TabData  tabData = newTabData(tabName,tabName,null);
        int newIndex = tabbedContainer.getTabCount();
        tabDataModel.addTab(newIndex, tabData);
        if(isSel){
            tabbedContainer.getSelectionModel().setSelectedIndex(newIndex);
        }
        return newIndex;
    }

    private JTextArea getTextArea(){
        int selIndex = getTabIndex();
        return selIndex >= 0 ? getTextArea(tabDataModel.getTab(selIndex)) : null;
    }

    private JTextArea getTextArea(TabData tab) {
        JSplitPane splitPane = (JSplitPane) tab.getComponent();
        JScrollPane scrollPane = (JScrollPane) splitPane.getLeftComponent();
        return (JTextArea) scrollPane.getViewport().getView();
    }

     private JTree getTree(TabData tabData){
         if(tabData==null){
             return null;
         }
         JSplitPane selSplitPane = (JSplitPane)tabData.getComponent();
         JSplitPane rightSplitPane = (JSplitPane)selSplitPane.getRightComponent();
         JScrollPane sp = (JScrollPane)rightSplitPane.getLeftComponent();
         JViewport vp = (JViewport)sp.getComponent(0);
         JTree t = (JTree)vp.getComponent(0);
         return t;
     }

    private JTree getTree(int tabIndex){
        if(tabIndex >= 0){
            TabData selTabData = tabDataModel.getTab(tabIndex);
            return getTree(selTabData);
        }
        return null;
    }

    private JTree getTree(){
        return getTree(getTabIndex());
    }

    private JTable getTable(int tabIndex){
        if(tabIndex >= 0){
            TabData selTabData = tabDataModel.getTab(tabIndex);
            JSplitPane selSplitPane = (JSplitPane)selTabData.getComponent();
            JSplitPane rightSplitPane = (JSplitPane)selSplitPane.getRightComponent();
            JScrollPane sp = (JScrollPane)rightSplitPane.getRightComponent();
            JViewport vp = (JViewport)sp.getComponent(0);
            JTable t = (JTable)vp.getComponent(0);
            return t;
        }
        return null;
    }

    private JTable getTable(){
        return getTable(getTabIndex());
    }

    private void formatJson(){
        //格式化字符串
        JsonElement jsonEle = null;
        JTextArea ta = getTextArea();
        String text = ta.getText();
        try {
            JsonParser parser = new JsonParser();
            
            Object obj = JSON.parse(text);
            text = JSON.toJSONString(obj,SerializerFeature.WriteMapNullValue);
            jsonEle =  parser.parse(text);
            if(jsonEle!=null && !jsonEle.isJsonNull()){
                GsonBuilder gb = new GsonBuilder();
                gb.setPrettyPrinting();
                gb.serializeNulls();
                Gson gson = gb.create();
                String jsonStr = gson.toJson(jsonEle);
                if(jsonStr!=null){
                    jsonStr = StringEscapeUtils.unescapeJava(jsonStr);
                    ta.setText(jsonStr);
                }
            }else{
                showMessageDialog("非法JSON字符串！","是否缺少开始“{”或结束“}”？");
            }
        }catch (Exception ex) {
            showMessageDialog("非法JSON字符串！",ex.getMessage());
            return;
        }
        System.gc();

        setJsonTree(getTree(), jsonEle);
        System.gc();
    }

    private void setJsonTree(JTree tree, JsonElement jsonEle) {
        treePathLst.clear();
        DefaultTreeModel model = (DefaultTreeModel) tree.getModel();
        model.setRoot(new JsonTreeNode("JSON", jsonEle));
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

    //[start]自动调列宽
    private int getPreferredWidthForColumn(JTable table,TableColumn col) {
        int hw = columnHeaderWidth(table,col);  // hw = header width
        int cw = widestCellInColumn(table,col);  // cw = column width
        return hw > cw ? hw : cw;

    }
    private int columnHeaderWidth(JTable table,TableColumn col) {
        TableCellRenderer renderer = table.getTableHeader().getDefaultRenderer();
        Component comp = renderer.getTableCellRendererComponent(table, col.getHeaderValue(), false, false, 0, 0);
        return comp.getPreferredSize().width;
    }
    private int widestCellInColumn(JTable table,TableColumn col) {
        int c = col.getModelIndex();
        int width = 0, maxw = 0;
        for (int r = 0; r < table.getRowCount(); r++) {
            TableCellRenderer renderer = table.getCellRenderer(r, c);
            Component comp = renderer.getTableCellRendererComponent(table, table.getValueAt(r, c), false, false, r, c);
            width = comp.getPreferredSize().width;
            maxw = width > maxw ? width : maxw;
        }
        if(maxw<90)maxw = 90;
        return maxw + 10;
    }
    //[end]自动调列宽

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
                System.gc();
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
        int selIndex = getTabIndex();
        if(selIndex < 0){
            return;
        }
        TabData selTabData = tabDataModel.getTab(selIndex);
        JSplitPane splitPane = (JSplitPane)selTabData.getComponent();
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
         * optType 1:复制;2:粘帖;3:全选;4:清空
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


    private void openFileAction(JTextArea textArea) {
        String title = resourceMap.getString("openDlg.text");
        java.awt.FileDialog openDlg = new java.awt.FileDialog(getFrame(), title, java.awt.FileDialog.LOAD);
        openDlg.setVisible(true);
        File file = new File(openDlg.getDirectory(),openDlg.getFile()); //fc.getSelectedFile();
        if(file==null||file.getPath().length()==0) return;
        BufferedReader reader = null;
        StringBuilder sb = new StringBuilder();
        try {
            InputStreamReader isr = new InputStreamReader(new FileInputStream(file), "GBK");
            reader = new BufferedReader(isr);
            String temp = null;
            while ((temp = reader.readLine()) != null) {
                sb.append(temp);
            }
            reader.close();
        } catch (IOException e) {

        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException e1) {
                }
            }
        }
        textArea.setText(sb.toString());
        formatJson();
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

    private void saveFileAction(JTextArea textArea) {
 //       JFileChooser open = new JFileChooser();
        String title = resourceMap.getString("closeDlg.text");
        java.awt.FileDialog closeDlg = new java.awt.FileDialog(getFrame(), title, java.awt.FileDialog.SAVE);
        closeDlg.setVisible(true);
        File file = new File(closeDlg.getDirectory(),closeDlg.getFile());
        if(file==null||file.getPath().length()==0) return;
        BufferedWriter write= null;
        StringBuilder sb = new StringBuilder();
        try {
            OutputStreamWriter osw = new OutputStreamWriter(new FileOutputStream(file),"GBK");
            write = new BufferedWriter(osw);
            String text = StringUtils.replace(textArea.getText(), "\n", "\r\n");
            write.write(text, 0, text.length());
            write.close();
        } catch (IOException e) {

        } finally {
            if (write != null) {
                try {
                    write.close();
                } catch (IOException e1) {
                }
            }
        }
    }
}
