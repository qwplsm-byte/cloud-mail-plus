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

## 界面

收件箱、侧边栏、邮件分类，实机截图：

<p align="center">
  <img src="doc/demo/app-inbox.jpg" width="31%" />
  <img src="doc/demo/app-drawer.jpg" width="31%" />
  <img src="doc/demo/app-drawer-ai.jpg" width="31%" />
</p>

---

## 项目简介

填一个域名，就能拥有完整的邮箱服务，不需要服务器、不需要运维：

- **后端**跑在 Cloudflare Workers，数据存 D1 / R2 / KV，免费额度即可起步
- **网页端**打开即用，支持 PWA 添加到桌面
- **安卓端**独立 App，与网页同源，可填任意后端地址
- **多域名**一套系统挂多个域名，随时追加
- **AI 助手**能读邮件、做分类、执行动作、发语音
- **数据自持**域名、数据库、对象存储都在部署者自己的 Cloudflare 账号

适合个人自用、小团队内部邮箱、给站点用户批量开通邮箱等场景。

---

## 功能一览

| 模块 | 能力 |
| --- | --- |
| 邮件 | 收件、发件、草稿、星标、全部邮件、搜索、附件预览 |
| 邮箱 | 多域名、多账号切换、别名收发 |
| 分类 | 账号、通知、账单、推广、其他，支持自动归类 |
| AI 助手 | 对话、邮件摘要、批量整理、代写信、执行动作 |
| 语音 | AI 以日语口语回复语音消息 |
| 网盘 | 文件上传、管理、AI 打标签归类 |
| 管理 | 用户列表、权限控制、注册密钥、分析页、系统设置 |
| 客户端 | 网页 / PWA / 安卓 App |
| 外观 | 毛玻璃、浅色 / 深色 / 跟随系统 / 壁纸取色 |

---

## 邮件

- 收件箱、发件箱、草稿箱、星标邮件、全部邮件五个入口
- 关键字搜索：标题、发件人、正文
- 附件在线预览，图片 / 视频内联展示
- R2 预签名直传，图片、视频、GIF 不经过 Worker 中转，支持大文件
- 邮件列表虚拟滚动，几千封也不卡
- 域名多选，发信时可指定发件地址

---

## AI 助手

对话式操作邮箱，不用记菜单：

**能做什么**

- 「帮我整理未分类的邮件，按类型归类」
- 「找出推广/广告类邮件并删除」
- 「总结我未读的邮件，按重要程度列出」
- 「帮我写一封邮件，收件人是……」
- 记住用户画像与偏好：常用发件地址、称呼、写作风格
- 对话记录存服务端，换设备登录可继续

**可执行动作**

| 动作 | 说明 |
| --- | --- |
| `delete` / `deleteEmails` | 删除指定邮件 |
| `categorize` / `autoCategorize` | 单封或批量归类 |
| `markRead` | 标记已读 / 未读 |
| `star` | 加星标 |
| `sendMail` | 代写并发送邮件 |
| `sendVoice` | 发送语音消息 |
| `addEmails` | 批量开通邮箱 |
| `registerUsers` / `deleteUsers` | 批量创建 / 删除用户 |

**语音**

接入 Fish Audio，AI 的回复可以生成语音消息，固定日语口语输出，短句自然。配置 `FISH_API_KEY`、`FISH_VOICE_ID` 即可启用。

**形象**

支持 Live2D 模型：待机动作循环、点击互动、表情切换，并随对话状态变化（思考中 / 成功 / 失败）。

---

## 网盘

- 文件上传、下载、删除
- 按类型与标签浏览
- AI 自动打标签、智能归类
- 与邮件附件共用 R2 存储

---

## 管理与权限

- **用户列表**：查看、搜索、禁用、删除
- **权限控制**：角色与菜单权限，管理员与普通用户分离
- **注册密钥**：关闭公开注册后，凭密钥开通账号
- **分析页**：收发量、用户增长、邮件分布
- **系统设置**：域名、发信、站点信息、AI 参数

---

## 客户端

**网页端**

- 响应式布局，手机浏览器可用
- PWA：可添加到桌面，离线壳缓存
- 背景支持图片与视频，解码失败自动回退

**安卓 App**

- 包名 `com.cloudmail.app`，最低 Android 7.0（API 24）
- 与网页同源，功能一致
- 登录页可手动填写服务器地址，连哪个后端由你决定
- 支持返回键、文件选择、下载与外部打开

---

## 主题与外观

- 毛玻璃 / 液态玻璃视觉
- 浅色、深色、跟随系统
- 安卓壁纸取色，主题跟随手机
- 触屏与窄屏自动降低模糊，保证流畅
- 语言包按需加载，构建分包

---

## 连接自己的后端

**App**：登录页填写服务器地址，例如 `https://mail.example.com`，保存后所有请求走该地址。

**网页**：构建时通过 `VITE_BASE_URL` 指定后端地址。

同一个客户端可以连不同部署，迁移或换域名不需要重新安装。

---

## 部署前准备

| 需要 | 用途 |
| --- | --- |
| Cloudflare 账号 | Workers、D1、R2、KV |
| 一个域名 | 邮箱后缀，托管在 Cloudflare |
| Resend 或 Brevo 账号 | 外发邮件（二选一，也可只用站内互发） |
| Fish Audio 账号 | 语音功能，可选 |

---

## 部署：GitHub Actions（推荐）

1. Fork 本仓库
2. 打开 `Settings → Secrets and variables → Actions`，添加上表中的变量
3. 推送到 `main`

工作流会完成：安装依赖 → 构建前端 → `wrangler deploy` → 初始化数据库。之后每次改动 `mail-worker/**` 或 `mail-vue/**` 都会自动发布。

### 必填变量

| 名称 | 说明 |
| --- | --- |
| `CLOUDFLARE_API_TOKEN` | API Token，需 Workers / D1 / R2 / KV 编辑权限 |
| `CLOUDFLARE_ACCOUNT_ID` | Cloudflare 账号 ID |
| `DOMAIN` | 邮箱域名，多个写成数组：`["a.com","b.com"]` |
| `ADMIN` | 管理员邮箱地址 |
| `JWT_SECRET` | 登录令牌密钥，随机长字符串 |
| `D1_DATABASE_ID` | D1 数据库 ID |
| `KV_NAMESPACE_ID` | KV 命名空间 ID |
| `R2_BUCKET_NAME` | R2 桶名，默认 `cloud-mail-vue` |

### 可选变量

| 名称 | 默认 | 说明 |
| --- | --- | --- |
| `NAME` | `cloud-mail` | Worker 名称 |
| `CUSTOM_DOMAIN` | 空 | 自定义访问域名 |
| `AI_MODEL` | `@cf/meta/llama-3.1-8b-instruct-fast` | AI 模型，兼容 OpenAI 格式的地址也可以 |
| `FISH_API_KEY` | 空 | Fish Audio 密钥 |
| `FISH_VOICE_ID` | 空 | 音色 ID |
| `FISH_TTS_MODEL` | `s2.1-pro-free` | 语音模型 |
| `BREVO_API_KEY` | 空 | Brevo 发信密钥 |
| `CF_EMAIL` | `false` | 使用 Cloudflare 原生发信 |
| `PROJECT_LINK` | 空 | 页脚项目链接 |
| `ANALYSIS_CACHE` | `false` | 分析页缓存开关 |

---

## 部署：手动

```bash
# 后端
cd mail-worker
pnpm install
# 按 wrangler.toml 填 D1 / KV / R2 / 域名 / 变量
pnpm deploy

# 前端
cd mail-vue
npm install
npm run build
# 产物部署到 Cloudflare Pages，或作为 Worker 静态资源
```

数据库表结构由后端首次启动时自动初始化，不需要手动执行 SQL。

---

## 域名与收发配置

收不到邮件，99% 是 DNS 没配全：

| 记录 | 作用 |
| --- | --- |
| `MX` | 指向 Cloudflare Email Routing，负责收信 |
| `SPF` | 声明允许的发信来源 |
| `DKIM` | 邮件签名，降低进垃圾箱概率 |
| `DMARC` | 退信与伪造策略 |

外发还需要在 Resend / Brevo 后台验证域名，拿到令牌填进系统设置。新域名建议先少量互发养一段时间信誉。

---

## 本地开发

```bash
# 后端：默认 127.0.0.1:8787
cd mail-worker
pnpm install
pnpm dev

# 网页端：读取 .env.dev
cd mail-vue
npm install
npm run dev

# 安卓端前端
cd mail-app
npm install
npm run build
```

前端环境变量（`mail-vue/.env.*`）：

| 变量 | 说明 |
| --- | --- |
| `VITE_APP_TITLE` | 站点标题 |
| `VITE_BASE_URL` | 后端 API 地址 |
| `VITE_PWA_NAME` | PWA 名称 |
| `VITE_OUT_DIR` | 构建输出目录 |

---

## 打包安卓 App

```bash
# 1. 构建 App 前端
cd mail-app
npm install
npm run build

# 2. 拷进安卓工程
cd ../android-app
rm -rf app/src/main/assets/web
cp -r ../mail-app/dist app/src/main/assets/web

# 3. 打包
./gradlew assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

版本号在 `android-app/app/build.gradle` 的 `versionCode` / `versionName`，改完重新打包即可。

---

## 技术栈

| 层 | 选型 |
| --- | --- |
| 运行时 | Cloudflare Workers |
| 后端框架 | Hono + Drizzle ORM |
| 数据库 | Cloudflare D1 |
| 对象存储 | Cloudflare R2 |
| 缓存 | Cloudflare KV |
| 前端 | Vue 3 + Vite + Element Plus + Pinia |
| 富文本 / 邮件渲染 | 自研渲染 + 安全过滤 |
| 客户端 | Android WebView |
| 发信 | Resend / Brevo / Cloudflare Email |
| AI | Workers AI 或兼容 OpenAI 格式的接口 |
| 语音 | Fish Audio |

---

## 目录结构

```
cloud-mail-vue
├── mail-worker                 # 后端
│   ├── src
│   │   ├── api                 # 接口层
│   │   ├── const               # 常量
│   │   ├── dao                 # 数据访问
│   │   ├── email               # 邮件解析与处理
│   │   ├── entity              # 数据表实体
│   │   ├── hono                # 框架、拦截器、异常
│   │   ├── i18n                # 国际化
│   │   ├── init                # 初始化与迁移
│   │   ├── security            # 认证与权限
│   │   ├── service             # 业务服务（邮件 / AI / 网盘 / 用户）
│   │   ├── template            # 消息模板
│   │   └── index.js            # 入口
│   └── wrangler.toml
│
├── mail-vue                    # 网页端
│   ├── src
│   │   ├── components          # 通用组件（虚拟列表等）
│   │   ├── i18n                # 按需加载的语言包
│   │   ├── layout              # 主体布局
│   │   ├── perm                # 权限与路由守卫
│   │   ├── request             # 请求封装
│   │   ├── store               # Pinia
│   │   ├── theme               # 主题变量
│   │   └── views               # 页面（email / ai / drive / user / setting …）
│   └── vite.config.js
│
├── mail-app                    # 安卓端前端
├── android-app                 # 安卓壳工程
├── doc                         # 截图与说明
└── .github/workflows           # 自动部署
```

---

## 安全与数据

- 登录使用 JWT，支持 WebAuthn / Passkey 通行密钥
- 管理员与普通用户权限分离，接口逐项鉴权
- 邮件 HTML 渲染前做安全过滤，脚本与危险标签会被移除
- 数据只存在部署者自己的 Cloudflare 账号，项目不经过任何第三方服务器
- 敏感变量全部走 Secrets，不写进仓库

---

## 常见问题

**收不到邮件？**
检查 MX 是否指向 Cloudflare Email Routing，再看 SPF / DKIM / DMARC 是否齐全。新域名有信誉观察期，先内部互发测试。

**能发到外部邮箱吗？**
需要配置 Resend 或 Brevo，并完成域名验证。只用站内互发则不需要。

**支持几个域名？**
不限，`DOMAIN` 填数组即可，前端下拉框自动出现新域名。

**AI 不说话 / 不执行动作？**
确认 `AI_MODEL` 可用，Workers AI 需要绑定 `ai`；用外部接口则填兼容 OpenAI 的地址与密钥。语音还需要 Fish Audio 的 key 与音色 ID。

**App 连不上？**
登录页服务器地址要带 `https://`，且后端已部署完成。自签证书或纯 HTTP 会被系统拦截。

**升级会不会丢数据？**
不会。数据在 D1 / R2，工作流只更新代码；表结构变更由后端启动时自动迁移。

**要花钱吗？**
Cloudflare 免费额度可以跑起来，域名是主要成本；Resend、Fish Audio 有免费档。用户量上来再考虑升级。

---

## 许可证

[MIT](LICENSE)

## 反馈

- 仓库：<https://github.com/qwplsm-byte/cloud-mail-vue>
- 问题：<https://github.com/qwplsm-byte/cloud-mail-vue/issues>
