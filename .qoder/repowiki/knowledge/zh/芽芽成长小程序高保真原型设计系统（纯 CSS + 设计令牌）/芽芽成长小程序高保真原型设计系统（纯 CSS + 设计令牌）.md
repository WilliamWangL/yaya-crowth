---
kind: frontend_style
name: 芽芽成长小程序高保真原型设计系统（纯 CSS + 设计令牌）
category: frontend_style
scope:
    - '**'
source_files:
    - design/tokens.css
    - design/miniapp.html
    - design/index.html
    - design/admin.html
---

## 1. 体系概览

本仓库的 `design/` 目录是「芽芽成长」小程序的高保真静态原型，采用 **纯 HTML + CSS + 内联 SVG** 实现，无构建工具、无前端框架、无组件库。视觉风格由一个集中式 `tokens.css` 驱动，三个页面（`index.html` / `miniapp.html` / `admin.html`）作为画布引用它。

- 视觉方向：奶油白 / 浅绿 / 暖橙点缀，温馨、可信、轻量（见 `tokens.css` 顶部注释）
- 目标设备：iPhone 尺寸 375 × 812（`.phone` 容器固定该尺寸）
- 交互载体：浏览器直接打开 HTML 文件即可预览，无需编译

## 2. 关键文件

| 文件 | 作用 |
|---|---|
| `design/tokens.css` | 设计令牌 + 全局组件样式（颜色、圆角、阴影、字体、按钮、卡片、标签、表单、图表、弹层等） |
| `design/miniapp.html` | 小程序高保真稿，共 23 屏（登录、首页空态/已建、成长主页/录入/历史/百分位详情/身高参考、辅食列表/计划/详情/日记、好物列表），内含完整 SVG 图标精灵 |
| `design/index.html` | 设计规范入口页 |
| `design/admin.html` | 运营后台原型页 |

## 3. 架构与约定

### 3.1 设计令牌（Design Tokens）
所有视觉变量集中在 `:root` 下，按语义分组：
- 色彩：`--cream` / `--white` / `--green-{50..900}` / `--orange-{100..700}` / `--ink-{2..4}` / `--line{-2}` / `--gold` / `--blue` / `--red` / `--red-100`
- 几何：`--r-xs/sm/md/lg/xl`（8/12/16/20/26px）
- 阴影：`--sh-1/2/3`（三层柔和投影）
- 字体：`--font` 优先使用 PingFang SC / Noto Sans CJK SC / Source Han Sans SC 等中文字体栈

组件样式通过 `var(--*)` 引用令牌，禁止在业务类中硬编码色值。

### 3.2 命名与结构
- 类名采用 BEM 风格的短前缀组合：`.btn.primary`、`.card.sm`、`.chip.on`、`.tabbar .t.on`、`.metric3 .m`、`.rcard .thumb` 等
- 布局以 Flexbox 为主，辅以少量 CSS Grid（`.gallery`、`.stat-quad`、`.grid-entries`）
- 字号层级：`.h1`(21) → `.h2`(17) → `.h3`(15)，辅助文本用 `.tiny`(11.5)、`.mini-t`(10.5)
- 数字统一使用 `font-variant-numeric: tabular-nums`（`.num`、`.v`、`.pct-big`）保证对齐

### 3.3 图标系统
所有图标以内联 `<svg><symbol id="i-*">` 形式定义于 `miniapp.html` 顶部的隐藏 `<defs>` 中，通过 `<svg class="i"><use href="#i-home"/></svg>` 引用。提供 `i`、`i.sm`、`i.xs`、`i.fill` 四种尺寸变体。

### 3.4 原型画板
每个屏幕被包裹在 `.screen-card > .phone` 结构中：
- `.phone` 固定 375×812，带外框阴影和底部 Home Indicator
- 内部再分 `.sb`（状态栏）、`.nav`（导航栏）、`.body`（滚动内容区）、`.tabbar`（底部标签栏）、`.actionbar`（底部操作栏）
- 弹窗使用 `.dim` + `.sheet`（底部弹出面板）+ `.grab`（拖拽条）

### 3.5 响应式策略
仅有一个断点：`@media (max-width: 900px)`，将画廊切换为单列并缩小 `.page` 内边距；`.phone` 本身保持 375×812 比例不变，缩放由外层容器处理。

### 3.6 合规与披露元素
原型中反复出现 `.disc`（免责声明）和 `.alert.warn/danger`（警告/危险提示），用于承载产品方案要求的合规文案（标准版本、购买披露、返利口径、免责声明、儿童个人信息说明等）。这些不是装饰，而是 PRD 第 3 章强制纳入的界面要素。

## 4. 约定与约束

- **颜色必须走令牌**：所有色值应通过 `var(--green-*)`、`var(--orange-*)`、`var(--ink-*)` 等 CSS 自定义属性引用，避免在业务类中写死十六进制色值。
- **字号层级固定**：标题使用 `.h1/.h2/.h3`，正文使用 `.tiny/.mini-t`，数值使用 `.num` 或带 `tabular-nums` 的 `.v`。
- **圆角阶梯**：使用 `--r-xs/sm/md/lg/xl`，不要随意发明新的圆角值。
- **阴影阶梯**：使用 `--sh-1/2/3`，卡片默认 `--sh-1`。
- **图标统一**：通过 `<svg class="i[.sm|.xs|.fill]"><use href="#i-xxx"/></svg>` 引用，不手写路径。
- **手机画板**：新增页面需遵循 `.screen-card > .phone > (.sb | .nav | .body | .tabbar | .actionbar)` 结构。
- **合规文案**：涉及健康数据、推广链接、返利、儿童信息的内容必须附带 `.disc` 或 `.alert` 说明。
- **无构建依赖**：所有样式为原生 CSS，可直接被浏览器加载；如需扩展，应在 `tokens.css` 中以 `:root` 变量或组件类追加。
- **移动端基准**：设计基准尺寸为 375 × 812，所有间距、字号、圆角均围绕此尺寸设计，桌面端仅做画廊展示适配。

## 5. 适用范围

该风格体系目前仅服务于 `design/` 下的静态原型页面，尚未下沉到实际小程序代码（如微信小程序 WXML/WXSS 或 UniApp 组件）。若后续落地到小程序端，建议将 `tokens.css` 中的 `:root` 变量映射为小程序全局样式或主题配置，以保持视觉一致性。