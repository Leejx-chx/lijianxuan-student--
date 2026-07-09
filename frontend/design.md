---
name: Intelligent Supply Chain AI Design System
colors:
  surface: '#faf8ff'
  surface-dim: '#d4d9ee'
  surface-bright: '#faf8ff'
  surface-container-lowest: '#ffffff'
  surface-container-low: '#f1f3ff'
  surface-container: '#e9edff'
  surface-container-high: '#e2e8fc'
  surface-container-highest: '#dde2f6'
  on-surface: '#151b2a'
  on-surface-variant: '#434655'
  inverse-surface: '#2a303f'
  inverse-on-surface: '#edf0ff'
  outline: '#737686'
  outline-variant: '#c3c6d7'
  surface-tint: '#0053db'
  primary: '#004ac6'
  on-primary: '#ffffff'
  primary-container: '#2563eb'
  on-primary-container: '#eeefff'
  inverse-primary: '#b4c5ff'
  secondary: '#712ae2'
  on-secondary: '#ffffff'
  secondary-container: '#8a4cfc'
  on-secondary-container: '#fffbff'
  tertiary: '#005e6e'
  on-tertiary: '#ffffff'
  tertiary-container: '#00788c'
  on-tertiary-container: '#d7f6ff'
  error: '#ba1a1a'
  on-error: '#ffffff'
  error-container: '#ffdad6'
  on-error-container: '#93000a'
  primary-fixed: '#dbe1ff'
  primary-fixed-dim: '#b4c5ff'
  on-primary-fixed: '#00174b'
  on-primary-fixed-variant: '#003ea8'
  secondary-fixed: '#eaddff'
  secondary-fixed-dim: '#d2bbff'
  on-secondary-fixed: '#25005a'
  on-secondary-fixed-variant: '#5a00c6'
  tertiary-fixed: '#acedff'
  tertiary-fixed-dim: '#4cd7f6'
  on-tertiary-fixed: '#001f26'
  on-tertiary-fixed-variant: '#004e5c'
  background: '#faf8ff'
  on-background: '#151b2a'
  surface-variant: '#dde2f6'
  risk-high: '#EF4444'
  risk-medium: '#F59E0B'
  risk-low: '#10B981'
  surface-bg: '#F8FAFC'
  border-light: '#E2E8F0'
typography:
  display-lg:
    fontFamily: Hanken Grotesk
    fontSize: 36px
    fontWeight: '700'
    lineHeight: 44px
    letterSpacing: -0.02em
  headline-lg:
    fontFamily: Hanken Grotesk
    fontSize: 28px
    fontWeight: '600'
    lineHeight: 36px
  headline-md:
    fontFamily: Hanken Grotesk
    fontSize: 22px
    fontWeight: '600'
    lineHeight: 30px
  body-lg:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: '400'
    lineHeight: 24px
  body-md:
    fontFamily: Inter
    fontSize: 14px
    fontWeight: '400'
    lineHeight: 20px
  label-md:
    fontFamily: JetBrains Mono
    fontSize: 13px
    fontWeight: '500'
    lineHeight: 16px
  headline-lg-mobile:
    fontFamily: Hanken Grotesk
    fontSize: 24px
    fontWeight: '600'
    lineHeight: 32px
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  sidebar-width: 240px
  sidebar-collapsed: 64px
  header-height: 64px
  gutter: 24px
  margin-page: 32px
  stack-sm: 8px
  stack-md: 16px
---

## Brand & Style
This design system is engineered for a high-stakes enterprise environment where data density must coexist with cognitive clarity. The brand personality is **authoritative, precise, and forward-thinking**, bridging the gap between traditional logistics and predictive AI.

The design style follows a **Corporate / Modern** aesthetic, utilizing a structured layout, purposeful whitespace, and subtle technological accents. It prioritizes efficiency and trust, ensuring that supply chain managers can identify anomalies at a glance while feeling supported by "smart" automated insights. The visual language is inspired by high-density SaaS platforms, optimized for long-term user focus and systematic data management.

## Colors
The palette is rooted in a deep **Primary Blue (#2563EB)** to convey stability and institutional trust. This is balanced by a neutral scale derived from a dark slate tone to ensure text remains legible and professional.

To differentiate AI-driven features from standard operations, the system employs **Secondary Purple (#7C3AED)** and **Tertiary Cyan (#06B6D4)**. Use these sparingly for "Smart Suggestions," "Auto-replenishment" indicators, or predictive chart lines. Semantic colors follow industry standards for risk management: Red for critical disruptions, Amber for potential delays, and Green for optimal flow. The background remains a very light off-white to reduce eye strain during extended use.

## Typography
The typography system uses a tiered approach to handle complex data hierarchies. **Hanken Grotesk** is used for headlines to provide a sharp, modern professional feel. **Inter** is the primary workhorse for body text and table data, chosen for its exceptional legibility in dense UI environments. **JetBrains Mono** is introduced for labels, SKUs, and data timestamps to provide a distinct, technical character to numerical information.

For the Chinese implementation, the system falls back to **PingFang SC** or **Source Han Sans**, ensuring that the weight and visual balance of the Latin characters are mirrored in the logographic characters. Always ensure a minimum contrast ratio of 4.5:1 for body text against backgrounds.

## Layout & Spacing
The system utilizes a **Fixed Grid** three-pane layout for the core dashboard.
1. **Navigation Pane:** A collapsible sidebar (240px) on the left for primary modules (Inventory, Logistics, AI Insights).
2. **Top Bar:** A persistent utility bar (64px) for global search, notifications, and profile settings.
3. **Canvas:** A main content area using a 12-column grid.

On Desktop, margins are set to 32px to provide a "breathable" frame around data-heavy cards. Between cards, a 24px gutter is maintained. As the screen scales down to Tablet, the sidebar collapses into an icon-only rail, and margins reduce to 16px. On Mobile, the layout reflows into a single column with the sidebar becoming a bottom-sheet or drawer-based navigation.

## Elevation & Depth
This design system uses **Tonal Layers** rather than heavy shadows to create depth. 
- **Level 0 (Background):** The base surface uses the light neutral background color.
- **Level 1 (Cards/Containers):** Pure white surfaces with a subtle 1px border (#E2E8F0) and a very soft, diffused ambient shadow (0px 2px 4px rgba(0,0,0,0.04)).
- **Level 2 (Popovers/Dropdowns):** Use a slightly more pronounced shadow (0px 10px 15px rgba(0,0,0,0.1)) to indicate interaction priority.
- **AI Accent Depth:** Elements influenced by AI (like smart cards) may feature a subtle 2px left-border using the Secondary Purple color to distinguish them from standard data.

## Shapes
A **Rounded (2)** shape language is applied across the system. Standard UI components like buttons and input fields use a 0.5rem (8px) radius. Larger containers and cards use a 1rem (16px) radius to soften the high-density data environment and make the platform feel approachable. 

Status tags and badges use a "Pill" shape (fully rounded) to contrast against the more structural, rectangular nature of data tables and cards, allowing them to stand out as status indicators.

## Components
### Buttons
Primary buttons use the Primary Blue with white text. "Smart" action buttons (AI-triggered) use a gradient from Primary Blue to Secondary Purple. Ghost buttons with 1px borders are used for secondary actions.

### Stat Cards
Containers for key metrics (e.g., "Total Throughput") feature a large display font for the metric, a trend indicator (up/down arrow), and a small Sparkline chart at the bottom.

### Data Tables
Tables are the heart of the system. They should feature "Zebra striping" on hover, fixed headers, and condensed row heights (40px-48px) for maximum data visibility. Status badges within tables must follow the semantic color rules.

### Input Fields & Filters
Inputs should have clear placeholder text and use the 1px border (#E2E8F0). On focus, the border transitions to Primary Blue with a subtle 2px outer glow.

### ECharts Visualizations
Charts should use the primary and secondary color palette. Avoid default chart colors. Tooltips should be styled with a dark neutral background (#252B3A) and white text for high contrast.

### Drawers & Modals
Used for "Detail View" of specific supply chain nodes. Drawers slide from the right, occupying 40% of the screen width, allowing the user to maintain context of the main data table.