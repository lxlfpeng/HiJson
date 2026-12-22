# HiJson

HiJson 是用 Java Swing 和 FlatLaf 构建的轻量 JSON 编辑器。启动后直接进入编辑区，左侧编辑 JSON，右侧查看结构树。使用「JSON → 布局」可切换分栏方向。

## 编辑与查找

- 点击「＋」新建标签，双击标签重命名，右键可以恢复默认名称、另存为 JSON 或关闭标签。打开文件默认使用 UTF-8，支持 BOM，解码失败时可尝试 GBK。另存为时按 UTF-8 写入原文。
- 工具栏提供格式化、压缩、转义和反转义。解析遇到重复键会保留原文并提示位置。单行超过 16,384 个字符时，这一行会跳过语法高亮。
- 搜索可限定为原文或树节点，也可以同时搜索两者。「Aa」切换大小写匹配，Enter 和 Shift+Enter 在结果间跳转，Esc 清空搜索。手动编辑后，格式化即可刷新结构树。
- 在树节点的右键菜单中可以复制键、值或键值对，也可以展开或收起当前分支。亮色和暗色模式在「设置」中切换。

| 操作 | macOS | Windows / Linux |
| --- | --- | --- |
| 新建、打开、保存 | Ctrl+N / O / S | Ctrl+N / O / S |
| 清空、切换布局 | Ctrl+D / L | Ctrl+D / L |
| 格式化 | Ctrl+F | Ctrl+Shift+F |
| 搜索 | ⌘F | Ctrl+F |
| 切换编辑器与 JSON 对比 | ⌘⇧D | Ctrl+Shift+D |
| 开始对比 | ⌘Enter | Ctrl+Enter |

## JSON 对比

点击标签栏右侧的「JSON 对比」。首次打开时左侧带入当前标签的内容，两侧都可从其他标签导入、粘贴或打开文件。对比区使用独立副本，返回编辑器时保留对比内容，退出应用后清空。

对象按键名匹配，忽略字段顺序和排版。数字按数值比较，缺失字段和 null 分开处理。数组默认按顺序比较，勾选「忽略数组顺序」后仍会检查重复元素的数量。

结果中绿色、红色和黄色分别标示新增、删除和修改。可以只显示差异、同步折叠节点，或用「上一处」「下一处」定位变化。

## 本地会话

「设置 → 启动时恢复上次会话」默认关闭。开启后，HiJson 会在开启时和正常退出时把编辑器标签的名称、顺序、选中位置和原文以明文保存在本机。关闭该选项会删除已保存的会话，当前窗口的内容仍然保留。请留意敏感数据，强制退出可能丢失最近的修改。

macOS 的会话文件位于 `~/Library/Application Support/dev.lxlfpeng.hijson/session.json`。首次启动且新配置目录不存在时，优先从旧版 HiJson 复制已保存的 JSON 会话和暗色模式设置。如果没有旧版 HiJson 配置目录，再尝试导入 HiTools Swing 的设置。旧目录保持不变。

## 构建与运行

使用 JDK 21 和 Maven，在工程根目录执行以下命令。

```sh
mvn clean verify
java -jar target/HiJson.jar
```

在目标系统上使用 JDK 21 的 jpackage 构建带运行时的安装包。例如，在 Apple 芯片的 Mac 上执行以下命令。

```sh
bash scripts/package.sh 2.3.1 macOS-arm64
```

构建结果位于 `target/packages/`。其他平台参数为 `macOS-x64`、`Windows-x64` 和 `Linux-x64`。Windows 构建还需要 WiX 3 和 Git Bash。macOS 本地包使用临时签名，未经 Apple 公证。

## 关于 HiJson

- 当前维护者 [lxlfpeng](https://github.com/lxlfpeng)
- 应用标识 `dev.lxlfpeng.hijson`
- 开源许可 [Apache License 2.0](LICENSE)
