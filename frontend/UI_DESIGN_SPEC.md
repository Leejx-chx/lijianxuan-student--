# Smart Supply Chain Core Management & AI Empowerment Platform — Frontend UI Design Spec

> Version V1.1 | Group 11 | Scope: all team frontend pages
> (English version for AI/tooling. Human-facing Chinese version: `前端UI设计规范说明.md`. Both must be kept in sync.)
>
> V1.1 changes: color/font/spacing/radius/elevation tokens aligned with Stitch's exported `design.md`; primary blue fixed at `#2563EB`; added font-loading guidance (China network) and component details.
>
> Distilled from the 9 Google Stitch design mockups (see the `前端设计/` directory). Goal: **unify the visual language across all team pages** so that whoever owns a module implements to the same spec and the assembled app stays consistent. Stack: Vue 3 + TypeScript + Element Plus + ECharts.

---

## 0. How to use this doc

- **Page developers**: before coding, read Ch.2 (Colors), Ch.3 (Layout), Ch.5 (Components → Element Plus mapping), then the Ch.6 notes for your specific page.
- **Mockups**: `ruan kai/前端设计/*.png`, 9 images for the 9 core screens.
- **Consistency principle**: consistency is enforced in code via a **shared layout component + unified theme variables**, not by pixel-matching each mockup. Once the shared shell exists, business pages only write their "content area" and inherit the sidebar, top bar, and theme automatically.

---

## 1. Brand & naming (canonical)

The mockups show several brand names (SmartChain AI / 智链 AI 赋能平台 / 供应链协同平台). **Standardize to the table below in implementation:**

| Usage | Canonical text |
| --- | --- |
| Official full name (login title, docs) | 智能供应链核心管理与 AI 赋能平台 |
| Logo / short English name (sidebar top) | SmartChain AI |
| Subtitle / slogan | AI 赋能的供应商风险与合同智能管理 |
| Supplier portal title | 供应商门户 (footer signature: 供应链协同平台) |

**Nav and button labels are all Simplified Chinese** (replace any English like `Overview / Reports / Analytics / Settings / Support` in the mockups with Chinese).

---

## 2. Color spec (design tokens)

Color is the primary source of consistency. The values below are aligned with Stitch's exported `design.md` tokens and are **shared by all pages**.

> **Primary-blue decision (final)**: Stitch's tokens contain two blues — `primary: #004ac6` (darker) and `primary-container: #2563eb` — while its prose explicitly says "deep Primary Blue **#2563EB**", and all 9 mockups render `#2563EB`. Therefore **this project uses `#2563EB` as the main brand blue**, with `#004AC6` as the darker pressed/hover shade.

### 2.1 Primary & brand colors

| Name | Value | Usage |
| --- | --- | --- |
| Primary | `#2563EB` | Primary buttons, selected state, links, emphasis (global brand blue) |
| Primary-dark (hover/pressed) | `#004AC6` | Button hover, dark emphasis (Stitch `primary`) |
| Primary-tint | `#EFF4FF` | Selected menu background, light highlight blocks |
| Brand gradient | `linear-gradient(135deg, #2563EB 0%, #7C3AED 100%)` | Login button, AI "smart" action buttons, AI-related cards |
| AI Purple (Secondary) | `#7C3AED` | AI/smart accents (AI insights, smart suggestions, AI tags) |
| AI Cyan (Tertiary) | `#06B6D4` | Smart search, predictive chart lines — sparing use |

### 2.2 Risk semantic colors (fixed, do not misuse)

| Risk level | Value | Text/background | Element Plus |
| --- | --- | --- | --- |
| High | `#EF4444` red | tint `#FEF2F2` | `type="danger"` |
| Medium | `#F59E0B` amber | tint `#FFFBEB` | `type="warning"` |
| Low | `#10B981` green | tint `#ECFDF5` | `type="success"` |

> Qualification "expiring soon" uses the amber warning bar; "overdue/expired" uses red.

### 2.3 Neutrals (text / border / background)

| Name | Value | Usage |
| --- | --- | --- |
| Text primary | `#1F2937` | Titles, body main color |
| Text secondary | `#6B7280` | Helper text, table headers |
| Placeholder/disabled | `#9CA3AF` | placeholder, disabled text |
| Border/divider | `#E2E8F0` | Card borders, table lines (Stitch `border-light`) |
| Page background | `#F8FAFC` | Admin content-area background (Stitch `surface-bg`) |
| Card background | `#FFFFFF` | Cards, sidebar, top bar |
| Login dark background | `linear-gradient(135deg, #0F172A 0%, #1E293B 100%)` | Login page only |

### 2.4 Element Plus theme override (implementation)

Override Element Plus CSS variables globally to apply site-wide (put in `src/styles/theme.css`, import in `main.ts`):

```css
:root {
  --el-color-primary: #2563EB;
  --el-color-success: #10B981;
  --el-color-warning: #F59E0B;
  --el-color-danger:  #EF4444;
  --el-border-radius-base: 8px;   /* buttons/inputs */
  --el-border-color:      #E2E8F0;
}
body { background: #F8FAFC; color: #1F2937; }
/* Cards use a larger radius (see 3.4); set 16px on the card class individually. */
```

---

## 3. Layout spec

### 3.1 Two layouts

1. **Admin shell (4 internal roles)**: left sidebar + top bar + content area. Used by: dashboard, supplier management, contract center, AI search, user management.
2. **Supplier portal (external suppliers)**: no complex sidebar; top horizontal nav + large content cards; lighter and friendlier.
3. **Login page**: standalone dark full-screen centered card; not part of either layout.

### 3.2 Admin shell structure

```
┌──────────────────────────────────────────────┐
│  Top bar (height 64px)                         │
│  [global search]   [bell🔔] [help?] [user/role/avatar] [logout]│
├────────────┬─────────────────────────────────┤
│ Sidebar    │  Content                          │
│ (240px,    │  ┌ breadcrumb  Suppliers / List   │
│  collapse  │  ┌ page title + toolbar buttons   │
│  to 64px)  │  └ card area (KPI / charts / table)│
│ Logo       │                                  │
│ Dashboard  │                                  │
│ Suppliers  │                                  │
│ Contracts  │                                  │
│ AI Search  │                                  │
│ Users      │                                  │
│ ──────     │                                  │
│ Settings/Support                              │
└────────────┴─────────────────────────────────┘
```

### 3.3 Sidebar menu (canonical items & icons)

| Menu item | Route | Element Plus icon (suggested) | Visible to |
| --- | --- | --- | --- |
| 仪表盘 Dashboard | `/dashboard` | `Odometer` | All internal roles |
| 供应商管理 Suppliers | `/supplier` | `OfficeBuilding` | Admin/Purchaser/Supply-chain mgr |
| 合同中心 Contracts | `/contract` | `Document` | Admin/Purchaser/Supply-chain mgr |
| AI 搜索 AI Search | `/search` | `Search` | Internal roles |
| 用户管理 Users | `/system/user` | `User` | Admin only |
| (bottom) 设置 Settings | `/system/config` | `Setting` | Admin only |
| (bottom) 技术支持 Support | — | `Service` | All |

- Selected item: tint background `#EFF4FF` + blue text/icon `#2563EB` + 3px left blue indicator bar.
- The top "New X" primary button (the blue button in the dashboard mockup) is **optional**; put it in each module's list-page toolbar, not in the sidebar.

### 3.4 Spacing, radius & elevation (aligned with Stitch tokens)

| Item | Value | Source |
| --- | --- | --- |
| Sidebar width | 240px (collapsed 64px) | sidebar-width |
| Top bar height | 64px | header-height |
| Page margin | 32px (tablet 16px) | margin-page |
| Card gutter | 24px | gutter |
| Card radius | 16px (1rem) | rounded.lg |
| Button/input radius | 8px (0.5rem) | rounded.DEFAULT |
| Status tag/badge | Pill, fully rounded (9999px) | rounded.full |
| Card padding | 16–20px | stack |
| Card shadow (Level 1) | `0 2px 4px rgba(0,0,0,.04)` + 1px border `#E2E8F0` | tonal layers, no heavy shadow |
| Popover shadow (Level 2) | `0 10px 15px rgba(0,0,0,.1)` | dropdowns/popovers |
| AI smart card | 2px left border `#7C3AED` | distinguish AI content from plain data |

> **Use "tonal layers" rather than heavy shadows for depth**: background `#F8FAFC` → pure-white card + 1px light border + very soft shadow → popovers get a more pronounced shadow.

---

## 4. Typography & text hierarchy

Stitch specifies three Latin typefaces: **Hanken Grotesk** (headings), **Inter** (body/tables), **JetBrains Mono** (numeric labels like IDs/SKUs/timestamps); Chinese fallback **PingFang SC / Source Han Sans**.

- Recommended font stacks:
  - Headings: `"Hanken Grotesk", "PingFang SC", "Microsoft YaHei", sans-serif`
  - Body/tables: `"Inter", "PingFang SC", "Microsoft YaHei", sans-serif`
  - Numbers/IDs: `"JetBrains Mono", "Inter", monospace`

> **Loading guidance (keep-it-simple + China network)**: `Hanken Grotesk / JetBrains Mono` are Google Fonts, and **direct access to fonts.googleapis.com is often slow or blocked in China**. So:
> - **Simple (recommended)**: use `Inter` + system Chinese fonts (Microsoft YaHei / PingFang, no download) for body; headings may also use Inter for now — visual difference is small.
> - **For fidelity**: **self-host** the fonts (download woff2 into `public/fonts/` and use `@font-face`) or use a domestic font CDN; **do not link Google's CDN directly**.
> - Fonts are polish only and **do not affect functionality**; they can be wired up later in one place (the shared shell `theme.css`).

- Text hierarchy:

| Usage | Size | Weight |
| --- | --- | --- |
| Display title | 28–36px | 700 |
| Page title | 20px | 600 |
| Card title | 16px | 600 |
| Body | 14px | 400 |
| Helper/table header | 12–13px | 400 |
| KPI big number | 28–32px | 700 |

---

## 5. Components → Element Plus mapping

| Mockup element | Implement with | Notes |
| --- | --- | --- |
| KPI stat card (colored left bar) | `el-card` + `border-left: 3px` risk color | dashboard top 4 cards |
| Data table + pagination | `el-table` + `el-pagination` | list pages |
| Risk level tag | `el-tag` (danger/warning/success) | high/medium/low tri-color |
| Status switch (freeze/enable) | `el-switch` | user/supplier account status |
| Filter bar | `el-form inline` + `el-select` / `el-input` | list-page query |
| Donut/pie (risk distribution) | ECharts `pie` (donut) | dashboard |
| Bar chart (contract amounts) | ECharts `bar` | dashboard |
| Risk score gauge (e.g. 85) | ECharts `gauge` | supplier detail risk portrait |
| Factor bars (qualification/perf/fulfillment) | `el-progress` (line) | detail risk portrait |
| File drag-upload | `el-upload` drag | qualification upload |
| Tabs | `el-tabs` | detail page (profile/quals/perf/contracts) |
| Detail field grid | `el-descriptions` or `el-row/el-col` | supplier business info |
| Risk issue card (review report) | `el-card` + top risk-color tag | contract review |
| Search example quick tags | `el-tag` / `el-button plain` | AI search |
| Operation audit timeline | `el-timeline` | user mgmt right side |
| AI insight / smart hint block | light-purple `el-alert` or custom card | search/detail |

### 5.1 Component details (aligned with Stitch design.md)

- **Buttons**: primary = solid blue + white text; **AI "smart" action** = blue→purple gradient; secondary = 1px-border ghost button (`el-button plain`).
- **Status tags/badges**: use **Pill (fully rounded)** (`el-tag round`) to contrast with the rectangular tables/cards and stand out as status indicators; risk tags strictly follow the tri-color.
- **Data tables**: fixed header; **full-row hover highlight** (hover zebra); compact row height 40–48px for density; in-table status badges follow semantic colors.
- **Inputs/filters**: 1px border `#E2E8F0`; on focus the border turns primary blue with a subtle 2px outer glow.
- **KPI stat cards**: big number + up/down trend arrow; optional mini sparkline at the bottom.
- **ECharts charts**: **must use this spec's palette, never ECharts defaults**; tooltips use a dark background `#252B3A` + white text for high contrast.
- **Detail view via Drawer**: slides in from the right at ~40% screen width so the user **keeps the main-table context** (`el-drawer` direction="rtl"). Heavy pages like supplier detail may still be full-page; for per-row detail from a table, prefer the drawer.

---

## 6. Per-page notes (against the mockups)

### 6.1 Login (`登陆页面.png`)
- Dark gradient full-screen background, centered white card; top Logo + big title (full system name) + subtitle (slogan).
- Form: username (person icon), password (lock icon, toggle visibility), "Remember me" + "Forgot password", blue→purple gradient "登录平台" button.
- Below: "或通过 SSO 登录" divider + WeCom / Biometric buttons → **reserved extension points this iteration; shown disabled/greyed with a "future" hint, no logic wired**.
- Footer: test-account hint (purchaser/admin/supplier) + copyright.
- Login logic keeps the existing **mock login** (3 test accounts), unchanged.

### 6.2 Risk overview dashboard (`风险概览与可视化分析看板.png`) ⭐
- Top 4 KPI cards: high-risk supplier count (red), pending qualification warnings (amber), contracts expiring soon, total suppliers; cards show trend/tags.
- Two charts: left "supplier risk-level distribution" donut (red/amber/green), right "contract amount distribution" bar (month/quarter toggle).
- Bottom "pending qualification warnings" table: supplier, warning type, days remaining (overdue in red), updated time, status tag, actions.
- KPI cards and chart categories are **click-to-drill-down** to filtered lists; show "暂无预警" empty state when none.

### 6.3 Supplier list (`供应商列表页.png`)
- Top filter bar: name search, risk level, qualification status, account status + query/reset; right-aligned "新增供应商" primary button.
- Table columns: supplier name, unified social credit code, contact, main product, risk level (colored tag), qualification status, account status (switch), actions (view/edit/freeze). Pagination at bottom.

### 6.4 Supplier detail / risk portrait (`供应商详情页.png`) ⭐
- Top basic-info card (name/credit code/contact/main product) + "编辑资料" "发送通知".
- Top-right "综合风险画像": ECharts gauge (score + high/medium/low, red/amber/green) + qualification/performance/fulfillment factor bars + AI risk-reason note (light block).
- Below: `el-tabs` — 档案信息 / 资质文件 / 绩效记录 / 关联合同.

### 6.5 Qualification upload & AI recognition (`资质上传与AI识别.png`)
- Left: drag-upload area (hint jpg/png/pdf) + uploaded file preview (zoomable).
- Right: "AI 智能识别结果" — company name, unified social credit code, validity date, each with a "matches profile ✓" or red "mismatch" highlight; amber "expiring soon" bar on top; review remark + "通过审核 / 驳回" at bottom.

### 6.6 Contract smart review report (`合同只能审查报告页.png`, "只能" is a typo for 智能)
- Left: contract basic info & structured fields (name/number/linked supplier/amount/dates/payment terms).
- Right: "AI 智能审查报告" — list of risk-issue cards, each with a risk-level tag (high red / medium amber / completeness grey), issue type, explanation and suggestion; high-risk pinned/highlighted on top; "人工复核确认" at bottom.

### 6.7 Smart natural-language search (`智能自然语言搜索页.png`)
- Centered large search box + placeholder examples; example-question quick tags below.
- Results: matched-result cards (supplier name + risk tag + linked contracts + AI suggestion) + an "AI 自动洞察" block at the bottom. Generous whitespace, input-focused.

### 6.8 Supplier portal home (`供应商门户首页.png`)
- Top welcome with supplier name; three cards **all first-person**: 我的档案 / 绩效看板 / 关联合同.
- Below: to-do list + a "获取 AI 智能分析" gradient call-to-action block. Shows only "my own" data; lightweight, friendly layout.

### 6.9 User & permission management (`用户与权限管理.png`)
- `el-tabs`: 用户列表 / 角色管理 / 操作审计.
- User table: user info, role/permissions (tags), last login, status (switch), actions (edit/reset-password/delete).
- Right side "最近操作审计" `el-timeline`; "查看所有日志" at bottom.

---

## 7. Five inconsistencies to normalize in implementation

The mockups were generated screen-by-screen and have minor discrepancies; **normalize per this spec in code, no need to edit the images**:

1. **Brand name**: unify to Ch.1 (SmartChain AI / full system name).
2. **Nav language**: all Chinese; drop English like Overview/Reports/Analytics/Settings.
3. **Sidebar bottom**: unify to "设置 / 技术支持" in Chinese.
4. **Theme color**: unify to Ch.2 values (especially primary `#2563EB` and the risk tri-color).
5. **Mock data**: the 2024 years and a few typos in the mockups are illustrative; use real/reasonable data.

---

## 8. Suggested implementation order

1. **Shared shell + theme** (`MainLayout` sidebar+top bar, `theme.css`) — the foundation, do first.
2. **Login page** per 6.1 (mock-login logic already exists, only restyle).
3. Each module owner implements their page per 6.2–6.9, mounted in the shared shell, against this spec.

> Note: this is a living document. If the mockups change or the team agrees on new conventions, update on top of this version and record the change.
