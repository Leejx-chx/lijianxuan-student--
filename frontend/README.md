# scm-platform-frontend

智能供应链核心管理与 AI 赋能平台 —— 前端。

## 技术栈（依据《技术选型说明文档》）

- Vue 3 + TypeScript + Vite
- Pinia（状态管理）
- Vue Router（路由）
- Element Plus（中后台 UI 组件）
- ECharts + AntV G6（看板图表 / 供应商关系图）
- Axios（HTTP）

## 目录结构

```
src/
├── main.ts          应用入口
├── App.vue          根组件
├── env.d.ts         环境与 .vue 类型声明
├── api/             接口封装（request.ts 为 axios 实例，各模块接口按文件拆分）
├── router/          路由表（按模块划分）
├── stores/          Pinia store（user.ts 用户态）
├── layouts/         布局（主框架、侧边菜单、顶栏）
├── views/           页面，按模块分目录
│   ├── login/       登录
│   ├── supplier/    供应商档案、资质、风险画像
│   ├── contract/    合同上传、审查报告、检索
│   ├── dashboard/   风险概览看板
│   ├── search/      自然语言搜索
│   └── system/      用户/权限/账号管理
├── components/      通用组件
├── types/           TS 类型定义
├── utils/           工具函数
└── assets/          静态资源
```

> 当前为 MVP 脚手架：`views/`、`api/`、`components/` 等为空目录（含 `.gitkeep`），
> 由对应负责人按《用户故事清单 V1.1.0》补充页面与接口。

## 本地启动

```bash
npm install
npm run dev   # http://localhost:5173 ，/api 自动代理到后端 8080
```
