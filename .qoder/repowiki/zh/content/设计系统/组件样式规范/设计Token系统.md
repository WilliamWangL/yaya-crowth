# 设计Token系统

<cite>
**本文引用的文件**   
- [tokens.css](file://design/tokens.css)
</cite>

## 目录
1. [引言](#引言)
2. [项目结构](#项目结构)
3. [核心组件](#核心组件)
4. [架构总览](#架构总览)
5. [详细Token说明](#详细token说明)
6. [依赖关系分析](#依赖关系分析)
7. [性能与可维护性](#性能与可维护性)
8. [故障排查指南](#故障排查指南)
9. [结论](#结论)
10. [附录：使用示例与最佳实践](#附录使用示例与最佳实践)

## 引言
本文件为“芽芽成长”项目的设计Token系统文档，聚焦于 design/tokens.css 中定义的设计变量与基础样式。该文件以CSS自定义属性（:root）集中管理色彩、圆角、阴影、字体等视觉基元，并在此基础上提供页面外壳、卡片、按钮、标签、表单、列表、首页组件、弹层、数据面板、会员卡、时间线、空状态、免责声明等UI构件的样式实现。目标是帮助开发者在组件样式中统一引用这些Token，确保设计语言的一致性与可维护性。

## 项目结构
本项目设计资源集中在 design 目录下，包含多个页面原型与一个核心的 tokens.css 设计Token文件。当前文档仅对 tokens.css 进行深度解析，其他HTML页面作为使用该Token系统的展示载体。

```mermaid
graph TB
A["design/tokens.css"] --> B["页面原型HTML"]
subgraph "设计Token"
C["色彩系统"]
D["圆角规范"]
E["阴影系统"]
F["字体系统"]
end
A --> C
A --> D
A --> E
A --> F
```

图表来源
- [tokens.css:5-40](file://design/tokens.css#L5-L40)

章节来源
- [tokens.css:1-52](file://design/tokens.css#L1-L52)

## 核心组件
- 设计Token根变量：通过 :root 定义的CSS自定义属性，涵盖色彩、圆角、阴影、字体等。
- 基础重置与全局样式：box-sizing、body背景、字体、字号、链接与标题默认样式。
- 页面外壳与导航：.page、.page-head、.brand、.page-nav 等用于原型画板与导航。
- 手机壳容器：.phone 模拟移动端视图，配合 .sb/.nav/.tabbar 等顶部/底部栏。
- 通用排版工具：.h1/.h2/.h3/.muted/.sub/.tiny/.mini-t/.num/.green/.orange/.center/.row/.between/.col/.grow 等。
- 卡片与区块：.card、.sec、.divider、.hr-soft。
- 按钮：.btn 及其变体 primary/warm/ghost/line/plain/sm/block/disabled。
- 标签与徽标：.chip、.tag、.dot。
- 表单控件：.field、.input、.textarea、.label、.helper、.seg、.check、.switch。
- 列表单元：.cell、.chev。
- 首页组件：.hero、.ava、.pill、.hero-metrics、.metric3、.chartwrap、.recipe、.rcard、.banner。
- 商品卡：.prod、.price、.coupon、.rebate、.pf、.disclosure。
- 底部操作栏：.actionbar。
- 弹层与遮罩：.dim、.sheet、.grab、.toast。
- 数据与钱包：.balance、.tabs-line、.ord。
- 会员：.mcard、.plan、.crown。
- 时间线：.tl、.tl-i。
- 空状态与免责声明：.empty、.disc、.alert。
- 交互高亮与页脚：.hot、.page-foot。

章节来源
- [tokens.css:42-365](file://design/tokens.css#L42-L365)

## 架构总览
下图展示了设计Token如何被各组件样式引用，形成从“视觉基元”到“具体组件”的层级关系。

```mermaid
graph LR
Tokens["设计Token<br/>--cream / --green-* / --orange-* / --r-* / --sh-* / --font"] --> Base["基础样式<br/>body / a / h1-h4 / p"]
Tokens --> Shell["页面外壳<br/>.page / .page-head / .brand / .page-nav"]
Tokens --> Phone["手机壳与导航<br/>.phone / .sb / .nav / .tabbar"]
Tokens --> Cards["卡片与区块<br/>.card / .sec / .divider / .hr-soft"]
Tokens --> Buttons["按钮<br/>.btn 及变体"]
Tokens --> ChipsTags["标签与徽标<br/>.chip / .tag / .dot"]
Tokens --> Forms["表单控件<br/>.field / .input / .textarea / .seg / .check / .switch"]
Tokens --> Lists["列表单元<br/>.cell / .chev"]
Tokens --> Home["首页组件<br/>.hero / .ava / .pill / .hero-metrics / .metric3 / .chartwrap / .recipe / .rcard / .banner"]
Tokens --> Products["商品卡<br/>.prod / .price / .coupon / .rebate / .pf / .disclosure"]
Tokens --> Actionbar["底部操作栏<br/>.actionbar"]
Tokens --> Modals["弹层与遮罩<br/>.dim / .sheet / .grab / .toast"]
Tokens --> DataWallet["数据与钱包<br/>.balance / .tabs-line / .ord"]
Tokens --> Membership["会员<br/>.mcard / .plan / .crown"]
Tokens --> Timeline["时间线<br/>.tl / .tl-i"]
Tokens --> EmptyAlerts["空状态与免责声明<br/>.empty / .disc / .alert"]
```

图表来源
- [tokens.css:5-40](file://design/tokens.css#L5-L40)
- [tokens.css:56-365](file://design/tokens.css#L56-L365)

## 详细Token说明

### 色彩系统
- 奶油白与中性色
  - --cream：主背景奶油白，常用于页面或容器底色。
  - --cream-2：浅奶油色，用于辅助背景或分隔。
  - --white：纯白，用于卡片、弹窗背景。
  - --ink / --ink-2 / --ink-3 / --ink-4：文本主色到弱化色的灰阶，用于正文、次要信息、占位符等。
  - --line / --line-2：分割线与边框色，强调层次与边界。
- 绿色系列（品牌主色）
  - --green-900 / --green-700 / --green-600 / --green-500 / --green-400 / --green-100 / --green-50：从深到浅的渐变，用于强调、成功态、激活态、背景点缀等。
- 橙色系列（暖色点缀）
  - --orange-700 / --orange-600 / --orange-500 / --orange-100：用于价格、优惠、警告提示等暖色场景。
- 金色与蓝色
  - --gold / --gold-100：会员等级、荣誉标识等。
  - --blue / --blue-100：信息类标签或中性强调。
- 红色
  - --red / --red-100：错误、危险提示等。

命名约定
- 颜色采用语义化前缀 + 明度等级的形式，如 green-700、orange-100；中性文本用 ink-* 分级；线条用 line / line-2。

使用场景
- 品牌主色：绿色系列用于主要CTA、激活态、进度与成功反馈。
- 暖色点缀：橙色系列用于价格、促销、提醒。
- 文本可读性：ink-* 保证不同层级信息的对比度。
- 分割与边界：line / line-2 用于细线分隔与边框。

章节来源
- [tokens.css:5-33](file://design/tokens.css#L5-L33)

### 圆角规范
- --r-xs：极小圆角，适用于紧凑元素。
- --r-sm：小圆角，常见于小型控件。
- --r-md：中等圆角，卡片、输入框常用。
- --r-lg：大圆角，用于重要卡片、横幅等。
- --r-xl：超大圆角，用于显著容器或强调区域。

命名约定
- r 表示 radius（圆角），后缀 xs/sm/md/lg/xl 表示尺寸递增。

使用场景
- 卡片与内容块：--r-md 或 --r-lg。
- 按钮与标签：--r-sm 或胶囊形（999px）。
- 头像与徽章：--r-md 或更大。

章节来源
- [tokens.css:34-35](file://design/tokens.css#L34-L35)

### 阴影系统
- --sh-1：轻阴影，用于卡片、浮层的基础投影。
- --sh-2：中等阴影，用于选中态、重点卡片。
- --sh-3：重阴影，用于强调悬浮或突出显示。

命名约定
- sh 表示 shadow，数字越大阴影越重。

使用场景
- 卡片与商品卡：--sh-1。
- 会员计划选中态：--sh-2。
- 重要弹窗或强调区域：--sh-3。

章节来源
- [tokens.css:36-38](file://design/tokens.css#L36-L38)

### 字体系统
- --font：系统字体栈，优先使用苹果系统字体，其次回退到PingFang SC、微软雅黑、Noto Sans CJK等，确保多平台一致渲染。
- body 默认字号：14px，行高与抗锯齿优化。

命名约定
- font 直接指向字体族变量。

使用场景
- 全局文本：body 应用 --font。
- 标题与正文：结合 .h1/.h2/.h3 等排版工具类。

章节来源
- [tokens.css:39-52](file://design/tokens.css#L39-L52)

### 间距与布局工具
- 间距工具类：.mt4/.mt6/.mt8/.mt10/.mt12/.mt16/.mt20 提供上边距增量。
- 布局工具类：.row/.between/.col/.grow/.center 提供Flex布局快捷方式。
- 文本工具类：.muted/.sub/.tiny/.mini-t/.num/.green/.orange/.ellip/.clamp2 提供文本样式与截断。

命名约定
- mtX 表示 margin-top 数值；布局类名简洁明了。

使用场景
- 组件内部间距：使用 .mtX 控制垂直节奏。
- 横向排列：.row 与 .between 快速对齐。
- 文本降级：.ellip 单行省略，.clamp2 两行截断。

章节来源
- [tokens.css:111-129](file://design/tokens.css#L111-L129)

### 组件样式与Token引用
- 卡片：.card 使用 --white、--r-md、--sh-1；变体 flat/tint/warm 分别调整边框与背景。
- 按钮：.btn 使用 --white、--ink、--sh-1；primary/warm 使用渐变色与彩色阴影；ghost/line/plain 提供轻量变体。
- 标签与徽标：.chip 使用 --line-2 边框与背景；.tag 使用 --green-100/--orange-100 等浅色背景。
- 表单：.field 使用 --line 分割；.input/.textarea 使用 --ink 与 --ink-4 占位；.seg 使用 --line-2 边框与 --green-100 激活态。
- 列表单元：.cell 使用 --line 分割；图标背景使用 --green-100 或 --orange-100。
- 首页组件：.hero 使用 --r-lg 与 --sh-1；.metric3 使用 --sh-1；.recipe/.rcard 使用 --r-md 与 --sh-1。
- 商品卡：.prod 使用 --r-md 与 --sh-1；.price 使用 --orange-700 强调现价。
- 弹层与遮罩：.sheet 使用 --cream 背景与圆角；.toast 使用深色半透明背景。
- 数据与钱包：.balance 使用 --r-lg 与渐变背景；.tabs-line 使用 --line 下划线与 --green-500 指示器。
- 会员：.mcard 使用 --r-lg 与渐变背景；.plan.on 使用 --gold 内描边与 --sh-2。
- 时间线：.tl 使用 --line 竖线；.tl-i 使用 --green-500 节点与 --green-100 外圈。
- 空状态与免责声明：.empty 使用 --green-500 图标；.disc 使用 --ink-3 文本；.alert.warn/danger 使用 --gold-100/--red-100 背景。

章节来源
- [tokens.css:131-353](file://design/tokens.css#L131-L353)

## 依赖关系分析
- Token到组件的单向依赖：所有组件样式均引用 :root 中的Token，不反向依赖组件。
- 组件之间的耦合：部分组件组合使用（如 .hero 与 .hero-metrics、.recipe 与 .thumb），但均通过Token保持视觉一致性。
- 外部依赖：无JS依赖，纯CSS实现；字体依赖系统字体栈，跨平台兼容。

```mermaid
graph TD
Tokens[":root 设计Token"] --> Components["组件样式"]
Components --> Cards[".card / .hero / .recipe / .prod / .mcard"]
Components --> Controls[".btn / .chip / .tag / .field / .seg / .check / .switch"]
Components --> Layout[".page / .phone / .tabbar / .actionbar"]
Components --> Feedback[".alert / .toast / .disc"]
```

图表来源
- [tokens.css:5-40](file://design/tokens.css#L5-L40)
- [tokens.css:56-365](file://design/tokens.css#L56-L365)

章节来源
- [tokens.css:5-40](file://design/tokens.css#L5-L40)
- [tokens.css:56-365](file://design/tokens.css#L56-L365)

## 性能与可维护性
- 性能
  - 使用CSS自定义属性减少重复值，提升渲染效率。
  - 阴影与渐变适度使用，避免过度复杂影响滚动与动画性能。
  - 字体栈优先系统字体，减少网络请求。
- 可维护性
  - 单一Token源：修改 :root 即可全局生效，降低不一致风险。
  - 命名清晰：色彩、圆角、阴影、字体均有明确前缀与等级。
  - 组件样式分层：基础Token与组件样式分离，便于扩展与替换主题。

[本节为通用指导，无需特定文件引用]

## 故障排查指南
- 颜色不一致
  - 检查是否误用硬编码颜色而非Token变量。
  - 确认组件是否正确引用 --green-* / --orange-* / --ink-*。
- 阴影过强或过弱
  - 根据层级选择 --sh-1 / --sh-2 / --sh-3，避免混用导致视觉混乱。
- 圆角不统一
  - 统一使用 --r-* 变量，避免手写像素值。
- 字体渲染异常
  - 检查 --font 字体栈是否完整，必要时补充目标平台字体。
- 文本可读性不足
  - 使用 --ink-* 分级控制对比度，避免浅色背景配浅色文字。

章节来源
- [tokens.css:5-40](file://design/tokens.css#L5-L40)
- [tokens.css:131-353](file://design/tokens.css#L131-L353)

## 结论
tokens.css 通过集中化的设计Token与清晰的组件样式组织，为“芽芽成长”项目提供了稳定、可扩展且易维护的设计语言。开发者在实现组件时，应严格引用Token变量，遵循命名约定与使用场景，以确保整体视觉一致性与长期可维护性。

[本节为总结，无需特定文件引用]

## 附录：使用示例与最佳实践
- 在卡片中使用Token
  - 背景：使用 --white 或 --cream。
  - 圆角：使用 --r-md 或 --r-lg。
  - 阴影：使用 --sh-1。
  - 参考路径：[tokens.css:131-143](file://design/tokens.css#L131-L143)
- 在按钮中使用Token
  - 主按钮：使用渐变背景与彩色阴影，文本颜色使用 --white。
  - 幽灵按钮：背景使用 --green-100，文本使用 --green-700。
  - 参考路径：[tokens.css:144-155](file://design/tokens.css#L144-L155)
- 在标签与徽标中使用Token
  - 标签背景：使用 --green-100 或 --orange-100。
  - 文本颜色：使用 --green-700 或 --orange-700。
  - 参考路径：[tokens.css:157-171](file://design/tokens.css#L157-L171)
- 在表单中使用Token
  - 字段分割线：使用 --line。
  - 输入文本：使用 --ink；占位符：使用 --ink-4。
  - 分段控制器：使用 --line-2 边框与 --green-100 激活态。
  - 参考路径：[tokens.css:173-199](file://design/tokens.css#L173-L199)
- 在列表单元中使用Token
  - 分割线：使用 --line。
  - 图标背景：使用 --green-100 或 --orange-100。
  - 参考路径：[tokens.css:201-211](file://design/tokens.css#L201-L211)
- 在首页组件中使用Token
  - Hero卡片：使用 --r-lg 与 --sh-1。
  - 指标卡片：使用 --sh-1 与 --green-100 百分比标签。
  - 参考路径：[tokens.css:213-242](file://design/tokens.css#L213-L242)
- 在商品卡中使用Token
  - 卡片：使用 --r-md 与 --sh-1。
  - 价格：使用 --orange-700 强调现价。
  - 参考路径：[tokens.css:269-283](file://design/tokens.css#L269-L283)
- 在弹层与遮罩中使用Token
  - 弹出面板：使用 --cream 背景与圆角。
  - Toast：使用深色半透明背景与圆角。
  - 参考路径：[tokens.css:290-296](file://design/tokens.css#L290-L296)
- 在数据与钱包中使用Token
  - 余额卡片：使用 --r-lg 与渐变背景。
  - 标签页：使用 --line 下划线与 --green-500 指示器。
  - 参考路径：[tokens.css:298-314](file://design/tokens.css#L298-L314)
- 在会员中使用Token
  - 会员卡：使用 --r-lg 与渐变背景。
  - 选中计划：使用 --gold 内描边与 --sh-2。
  - 参考路径：[tokens.css:321-331](file://design/tokens.css#L321-L331)
- 在时间线中使用Token
  - 竖线：使用 --line。
  - 节点：使用 --green-500 与 --green-100 外圈。
  - 参考路径：[tokens.css:333-338](file://design/tokens.css#L333-L338)
- 在空状态与免责声明中使用Token
  - 空状态图标：使用 --green-500。
  - 免责声明：使用 --ink-3 文本。
  - 警告与危险提示：使用 --gold-100 与 --red-100 背景。
  - 参考路径：[tokens.css:340-353](file://design/tokens.css#L340-L353)

章节来源
- [tokens.css:131-353](file://design/tokens.css#L131-L353)