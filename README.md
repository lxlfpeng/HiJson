# HiJson

HiJson 是一款本地 JSON 查看器，支持格式化、树形预览、键值表、查找和多标签编辑。

[下载最新版本](https://github.com/lxlfpeng/HiJson/releases/latest) · [查看自动构建](https://github.com/lxlfpeng/HiJson/actions/workflows/release.yml)

## 使用

- 在「设置」中选择「亮色模式」或「暗色模式」，所有标签页立即切换，重启后保留选择。
- 格式化保留 JSON 转义、数字和 null。粘贴与打开文件时，JSON 解析和树构建在后台完成，可点击「取消」。编辑内容或关闭标签会取消当前任务。
- 同一对象内出现重复键时，应用会保留原文并提示位置，避免自动丢弃其中一个值。
- 默认按 UTF-8 打开文件，支持 UTF-8 BOM。解码失败时可以选择按 GBK 重试。保存统一使用 UTF-8。
- 当前标签有未保存的内容或后台任务时，打开文件会新建标签。切换文件会清空前一个文件的撤销记录。
- 在「工具」中单独执行反转义。清除反斜杠会修改字符串内容，请仅在需要时使用。

## 预览树右键菜单

在预览树上右键单击节点即可复制 Key、Value 或 Key+Value。例如选中 `body` 下的 `id` 字段，值为 `1` 时，三项分别复制 `id`、`1` 和 `"id": 1`。复制 Value 时，字符串保留原文，对象和数组输出完整 JSON。

「展开所有子节点」和「收起所有子节点」只影响所选分支。「展开所有节点」和「收起所有节点」作用于当前标签页的整棵树。

## 恢复上次会话

在「设置」中勾选「启动时恢复上次会话」。开启时和正常退出时，HiJson 会在本机保存当前打开的标签页。下次启动会恢复标签名、顺序、选中的标签和编辑器原文，并为可解析的 JSON 重建树形视图。未完成的草稿也会保留。

此选项默认关闭。会话文件为明文，macOS 上位于 `~/Library/Application Support/HiJson/session.json`。关闭选项会立即删除保存的会话，保留当前窗口中的内容。强制退出时可能丢失最近的修改。

同时运行多个实例时，如果其他实例已经修改或删除会话，旧窗口会提示冲突并停止写入。此时可取消退出，先将需要的内容保存到单独的文件。

## 下载与运行

macOS、Windows 和 Linux 平台包均内置 Java 21，安装或解压后可直接启动，无需另装 Java 或配置 `JAVA_HOME`。只有单独运行通用 JAR 时才需要本机提供 Java 21 或更高版本。

| 平台 | 发布文件 | 用法 |
| --- | --- | --- |
| Apple Silicon | `macOS-arm64.dmg` | 将 HiJson 拖到「应用程序」 |
| Intel Mac | `macOS-x64.dmg` | 将 HiJson 拖到「应用程序」 |
| Windows x64 | `Windows-x64.exe` | 运行安装程序 |
| Linux x64 | `Linux-x64.tar.gz` | 解压后运行 `HiJson/bin/HiJson` |
| 通用 JAR | `HiJson-版本号.jar` | 使用本机的 Java 21 或更高版本运行 |

发行文件附带 `SHA256SUMS.txt`。macOS 包未经过 Apple 公证，Windows 安装包未使用商业证书签名。

## 源码构建

使用 JDK 21 和 Maven 3.9 或更高版本。在 IDE 中打开 `pom.xml`，按 Maven 项目导入。Maven 会下载依赖并将构建结果写入 `target/`。

```sh
mvn clean verify
java -jar target/HiJson.jar
```

在目标系统上使用 JDK 21 的 jpackage 生成平台包。例如在 Apple Silicon 上执行以下命令，输出位于 `target/packages/`。

```sh
bash scripts/package.sh 2.2.1 macOS-arm64
```

其他目标为 `macOS-x64`、`Windows-x64` 和 `Linux-x64`。Windows 使用 Git Bash 和 WiX 3。

## 自动发布

主分支推送和 PR 会运行测试并构建 JAR。在 Actions 中手动运行工作流可检查所有平台的包。发布时先同步更新 `pom.xml` 和 `src/hi/chyl/json/resources/MainApp.properties` 的版本，提交并推送后，再推送匹配的版本标签，例如 `v2.2.1`。所有平台打包成功后，工作流会校验五个文件并创建正式 GitHub Release。

## About

License: [Apache License 2.0](http://www.apache.org/licenses/LICENSE-2.0)

Author: [藏言(Cangyan)](mailto:beetle082@163.com)

Website: [HiJson](https://code.google.com/p/json-view/)
