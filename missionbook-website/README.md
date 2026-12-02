# MissionBook 官网

独立的一页式官网，使用 Vite、Vue 3 和 TypeScript；复用 output/website-concepts/site-02-washi/index.html 的和纸风视觉与插画素材，不依赖 Flutter Web 页面。

## 环境

- Node.js 22.12 或更新版本（Vite 8 要求）
- npm
- Vite 8.4.0、Vue 3.5.46、@vitejs/plugin-vue 6.0.11、vue-tsc 3.3.14
- TypeScript 固定为 5.9.3：当前 vue-tsc 在 TypeScript 7.0.2 下会访问未导出的 TypeScript 内部入口，等语言工具链兼容后再升级

## 开发与构建


```powershell
npm ci
npm run dev
```

本机开发服务器默认运行在 http://127.0.0.1:5173。生产构建前会运行 Vue/TypeScript 类型检查：

```powershell
npm run typecheck
npm run build
npm run preview
```

构建结果写入 `dist/`。官网尚未部署；把它部署到站点根路径时可直接使用默认 Vite 配置。

## 设计与边界

- 视觉延续和纸底色、墨绿、章节编号和留白；桌面导航使用页内锚点，小屏导航可展开并通过 Escape 关闭。
- 插画由原型内嵌 PNG 转成 WebP，置于 public/images/；主要内容仍是 HTML 文本，图片提供中文替代文本。
- 页面文案明确说明本地数据、平台间无自动同步及当前尚未公开可直接下载的安装包；“查看项目源码”链接指向 GitHub 项目，不伪造下载入口。
- 滚动显现遵守减少动态效果偏好；不依赖外部字体、图片 CDN、跟踪脚本或第三方 UI 库。
