# HiJson，一款json字符串格式化查看的桌面工具

HiJson一款json字符串格式化查看工具,在web开发中，开发者若使用json作为数据交换格式，那么她将给开发者带来非常强大的的辅助，可谓是web开发必备之神器。

JSON作为一种数据交换格式越来越多地被用于web开发中，并在很多场合中取代了xml。具有相同的数据信息，json有比XML更小的数据传输量，和在前台开发中更方便的操作性。但json字符串的缺点是不方便开发人员直接阅读，对于数据问题的定位带来非常大的不方便。相对于xml多如牛毛的各种解析查看工具，json这方面的工具却是凤毛麟角。HiJson为json字符串的解析查看，带来的非常大的方便性，工具虽小，但功能强大。为开发人员提供不可或缺的辅助作用，web程序员之必备！

HiJson使用java开发，基于gson包，格式化json字符并以树的形式展示，支持各种常用操作，支持多标签！



## 预览树右键菜单

在预览树上右键单击节点即可复制 Key、Value 或 Key+Value。例如选中 `body` 下的 `id` 字段，值为 `1` 时，三项分别复制 `id`、`1` 和 `"id": 1`。复制 Value 时，字符串保留原文，对象和数组输出完整 JSON。

「展开所有子节点」和「收起所有子节点」只影响所选分支。「展开所有节点」和「收起所有节点」作用于当前标签页的整棵树。

## 恢复上次会话

在「设置」中勾选「启动时恢复上次会话」。开启时和正常退出时，HiJson 会在本机保存当前打开的标签页。下次启动会恢复标签名、顺序、选中的标签和编辑器原文，并为可解析的 JSON 重建树形视图。未完成的草稿也会保留。

此选项默认关闭。会话文件为明文，macOS 上位于 `~/Library/Application Support/HiJson/session.json`。关闭选项会立即删除保存的会话，保留当前窗口中的内容。强制退出时可能丢失最近的修改。

## Requirement

* NetBeans IDE 8
* JDK 1.7 or higher




## About

License: [Apache License 2.0](http://www.apache.org/licenses/LICENSE-2.0)

Author: [藏言(Cangyan)](mailto:beetle082@163.com)

Website: [HiJson](https://code.google.com/p/json-view/)
