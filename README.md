<p align="center">
  <img src="doc/demo/logo.png" width="76" />
  <h1 align="center">CloudMail</h1>
  <p align="center">一个域名，一套邮箱。网页 + 安卓 App，全部跑在 Cloudflare 上。</p>
  <p align="center">
    <img src="https://img.shields.io/badge/Cloudflare-Workers-F38020?logo=cloudflare&logoColor=white" />
    <img src="https://img.shields.io/badge/Vue-3-42b883?logo=vuedotjs&logoColor=white" />
    <img src="https://img.shields.io/badge/Android-App-3ddc84?logo=android&logoColor=white" />
    <img src="https://img.shields.io/badge/License-MIT-blue" />
  </p>
</p>

> 基于上游 [maillab/cloud-mail](https://github.com/maillab/cloud-mail) 二次开发：重做了整套界面，补上安卓 App、AI 助手、语音、网盘与多域名能力。兼容官方仓库的部署方式，也能完全自建。

---

## 界面

收件箱、侧边栏、邮件分类，都是实机截图：

<p align="center">
  <img src="doc/demo/app-inbox.jpg" width="31%" />
  <img src="doc/demo/app-drawer.jpg" width="31%" />
  <img src="doc/demo/app-drawer-ai.jpg" width="31%" />
</p>

---

## 这是什么

填一个域名，就能拥有自己的邮箱服务：

- **不买服务器**：后端是 Cloudflare Workers，数据在 D1 / R2 / KV，免费额度即可起步
- **不装环境**：网页打开即用，支持 PWA 安装；安卓端有独立 App
- **不只是一个收件箱**：邮件分类、AI 助手、语音回复、网盘、多账号管理都在里面
- **数据在自己手里**：域名、数据库、存储都在部署者自己的 Cloudflare 账号

---

## 和原版的区别

| 能力 | 上游 cloud-mail | 本仓库 |
| --- | --- | --- |
| 界面 | 传统邮箱布局 | 毛玻璃 / 深浅色 / 壁纸取色，移动端适配 |
| 安卓 App | 无 | 有，支持自定义服务器地址 |
| AI 助手 | 无 | 有，可读写邮件、整理分类、执行动作 |
| 语音 | 无 | 有，AI 可直接发语音消息 |
| 网盘 | 无 | 有，支持 AI 打标签归类 |
| 多域名 | 支持 | 支持，配置项直接追加 |
| 部署 | 自建 | 自建，或直接兼容官方仓库部署 |

---

## 功能

**邮箱**

- 多域名、多账号，一套系统管理多个地址
- 收件 / 发件 / 草稿 / 星标 / 全部邮件
- 邮件分类：账号、通知、账单、推广、其他，自动归类
- 附件预览、图片与视频内联显示

**AI**

- 对话式操作邮箱：整理未分类邮件、清理推广、未读摘要、代写邮件
- 记忆与用户画像，记住常用发件地址与偏好
- Live2D 形象，会随对话状态变化（思考 / 成功 / 失败）
- 语音回复，可直接播放

**网盘**

- 文件上传、管理与 AI 智能归类
- 对象存储直传，支持大文件

**管理**

- 用户列表、权限控制、注册密钥
- 分析页、系统设置、发件与域名配置

**客户端**

- 网页端：响应式，手机浏览器可加到桌面
- 安卓 App：与网页同源，登录页可填任意服务器地址

---

## 两种部署都能用

App 的登录页可以手动填写服务器地址，所以同一个安装包既能连：

1. **官方 cloud-mail 仓库部署的后端**：基础邮箱功能可用
2. **本仓库部署的后端**：全部功能，含 AI、语音、网盘

网页端通过 `VITE_BASE_URL` 指向后端，自建时改成自己的地址即可。

---

## 部署

### 方式一：GitHub Actions（推荐）

1. Fork 本仓库
2. 在仓库 `Settings → Secrets and variables → Actions` 配置：

| 名称 | 说明 |
| --- | --- |
| `CLOUDFLARE_API_TOKEN` | Cloudflare API Token，需 Workers / D1 / R2 / KV 权限 |
| `CLOUDFLARE_ACCOUNT_ID` | Cloudflare 账号 ID |
| `JWT_SECRET` | 登录令牌密钥，随机长字符串 |
| `ADMIN` | 管理员邮箱 |
| `DOMAIN` | 邮箱域名，多个用数组：`["a.com","b.com"]` |
| `RESEND_TOKEN` | Resend 发信令牌（可选，用于外发） |

3. 推送到 `main`，工作流会自动构建前端、部署 Worker、初始化数据库

### 方式二：手动部署

```bash
# 后端
cd mail-worker
pnpm install
# 按 wrangler.toml 填好 D1 / R2 / KV / 域名
pnpm deploy

# 前端
cd mail-vue
npm install
npm run build   # 产物部署到 Cloudflare Pages 或 Worker 静态资源
```

---

## 域名配置

邮件能不能收到，取决于 DNS，和代码无关。域名需要配好：

- `MX` 记录指向 Cloudflare Email Routing
- `SPF`、`DKIM`、`DMARC` 三条记录
- 外发邮件需要 Resend 验证域名

新域名建议先少量收发养一段时间，再正式使用。

---

## 本地开发

```bash
# 后端
cd mail-worker
pnpm install
pnpm dev          # 读取 wrangler-dev.toml，默认 127.0.0.1:8787

# 网页端
cd mail-vue
npm install
npm run dev       # 读取 .env.dev

# 安卓端
cd mail-app
npm install
npm run build     # 产物拷进 android-app/assets/web
```

---

## 技术栈

| 层 | 选型 |
| --- | --- |
| 运行时 | Cloudflare Workers |
| 后端框架 | Hono + Drizzle ORM |
| 存储 | D1（数据）/ R2（对象）/ KV（缓存） |
| 前端 | Vue 3 + Vite + Element Plus + Pinia |
| 客户端 | Android WebView |
| 发信 | Resend |
| AI | 兼容 OpenAI 格式的接口，语音可选 Fish Audio |

---

## 目录结构

```
cloud-mail-vue
├── mail-worker      # 后端：Hono + Workers，接口 / 邮件 / 服务
├── mail-vue         # 网页端：Vue 3 + Vite
├── mail-app         # 安卓端前端：与网页同源的精简版
├── android-app      # 安卓壳工程
├── doc              # 截图与文档
└── .github/workflows/deploy-cloudflare.yml
```

---

## 常见问题

**收不到邮件？**
先查 MX 与 SPF/DKIM/DMARC，再看 Cloudflare Email Routing 的日志。域名是新的话，投递方会有信誉观察期。

**能挂多个域名吗？**
可以，`DOMAIN` 填数组即可，前端下拉框会自动出现新域名。

**数据存在哪？**
部署者自己的 Cloudflare 账号，项目不经过任何第三方服务器。

**要花钱吗？**
Cloudflare 免费额度可以跑起来，域名是主要成本。用户量大了再考虑升级。

---

## 许可证

[MIT](LICENSE)

## 致谢

- 上游项目：[maillab/cloud-mail](https://github.com/maillab/cloud-mail)
- 本仓库：<https://github.com/qwplsm-byte/cloud-mail-vue>
- 问题反馈：<https://github.com/qwplsm-byte/cloud-mail-vue/issues>
