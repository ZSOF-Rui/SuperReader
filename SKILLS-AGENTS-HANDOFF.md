# 卡阅项目 Skill / Agent 交接清单

- 盘点日期：2026-11-03（同日完成 C → D 的 Skill 迁移）
- 适用环境：Qoder Desktop（Windows），项目根目录 `<PROJECT_ROOT>`
- 盘点对象：本机 Qoder 用户级 Skill、Qoder Marketplace 插件、Qoder 自定义 Agent；另附同机 CodeArts 与其他工具链的 Skill / Agent，便于交接时区分。
- 活跃配置根：`<LOCAL_TOOLCHAINS>\.qoder`。`<USER_HOME>\.qoder` 是指向它的 junction，两个路径看到的是同一份文件。
- 迁移状态：7 个工具链的 `skills` 目录已用 junction 指向 `<LOCAL_TOOLCHAINS>\toolchains\`；C 盘入口保留，数据实体在 D 盘。详见 1.3 节。

## 0. 结论速览

| 类别 | 数量 | 说明 |
| --- | --- | --- |
| Qoder 用户级 Skill | 37 | 位于 `<LOCAL_TOOLCHAINS>\.qoder\skills\`，每个目录一个 `SKILL.md` |
| Qoder Marketplace 插件 | 7 个已启用 + 1 个隐藏内置 | `settings.json` 的 `enabledPlugins`；插件另带 36 个 Skill |
| Qoder 自定义 Agent | 0 | `manage_app_agent list`（含归档）返回空 |
| Skill 附带 Agent 描述 | 21 个顶层 Skill | `agents/openai.yaml` / `interface.yaml`，是 UI 与调用策略描述，不是可执行 Agent |
| Qoder 内置子 Agent 类型 | 3 | Explore、Plan、general-purpose，不是用户自建 |
| 项目级 Skill / Agent | 0 | 项目内没有 `.qoder/skills` 或 `.qoder/agents` |
| CodeArts 用户级 Agent | 10 | 位于 `<USER_HOME>\.codearts\agents\`，不参与 Qoder |
| CodeArts 用户级 Skill | 10 个顶层 + 1 个嵌套 | 入口 `<USER_HOME>\.codearts\skills\`（junction → D），不参与 Qoder |

**关键结论：**

1. Qoder 侧没有“用户自行创建并保存”的自定义 Agent；当前可用的是内置 Explore、Plan、general-purpose 三类子 Agent。
2. 37 个 Qoder Skill 全部是用户级安装包，不是项目自带；其中 `agent-browser` 标记为 `hidden: true`，不显示在普通 Skill 列表，但仍可被调用。
3. `agents/openai.yaml` 只是 Skill 的显示名、简介、默认提示词和隐式调用策略，不等同于 Codex/CodeArts 的独立 Agent 定义。
4. 本机另有 CodeArts 的 10 个 Agent 与 10 个 Skill；它们属于另一套工具链，Qoder 不会加载，交接时不要混用路径。
5. `skills.backup-20261028-190516` 与 `<USER_HOME>\.qoder.backup-20261028-191211` 是旧快照，不是当前生效目录，不要直接修改或据此判断已安装清单。
6. Qoder 自身的 `.qoder` 原本就在 D 盘；本次把 Codex、CodeArts、CodeArtsDoer、Codebase CLI、Agents、DSH 的 `skills` 实体迁到 `<LOCAL_TOOLCHAINS>\toolchains\`，C 盘仅保留 junction。迁移没有改变任何 Skill 的加载路径与内容。

---

## 1. 路径与判定方法

### 1.1 Qoder 当前生效路径

| 内容 | 路径 |
| --- | --- |
| 用户级 Skill | `<LOCAL_TOOLCHAINS>\.qoder\skills\` |
| Skill 旧快照 | `<LOCAL_TOOLCHAINS>\.qoder\skills.backup-20261028-190516\` |
| Marketplace 插件缓存 | `<USER_HOME>\.qoder\plugins\cache\qoder-marketplace\` |
| 插件安装清单 | `<USER_HOME>\.qoder\plugins\installed_plugins_v2.json` |
| 启用插件 | `<LOCAL_TOOLCHAINS>\.qoder\settings.json` 的 `enabledPlugins` |
| Skill 使用记录 | `<LOCAL_TOOLCHAINS>\.qoder\skill-usage.json` |
| 项目级配置 | `<PROJECT_ROOT>\.qoder`：不存在 |

### 1.2 判定边界

- “用户自行安装”按 `<LOCAL_TOOLCHAINS>\.qoder\skills\` 下的顶层目录统计，共 37 个。
- “Marketplace 插件”按 `installed_plugins_v2.json` 统计；`qoder-context` 是隐藏内置插件，单独标注。
- “自定义 Agent”按 Qoder 的 `manage_app_agent list` 统计，包含归档项；结果为空。
- 随 Qoder 安装的内置 Skill（如 `sites:*`、`collaboration-cli:desktop`、`qoder-helper:skills`、`qoder-repowiki:*`、`qoder-qmind:*`、`qoder-canvas`、`skill-creator`、`imagegen` 等）不计入“自装 37 个”。
- CodeArts、Codex、DSH、Hindsight 等其他工具链的 Skill / Agent 单独列在附录；它们不会出现在 Qoder 的 Skill 调用列表中，除非另有桥接。

### 1.3 C → D Skill 迁移状态（2026-11-03）

迁移原则：目录实体放到 D 盘，原 C 路径用 junction 保留，工具链无需改配置；所有入口经 `dir /AL` 验证可解析。

| C 盘入口（junction） | D 盘实体 |
| --- | --- |
| `<USER_HOME>\.codex\skills` | `<LOCAL_TOOLCHAINS>\toolchains\codex\skills` |
| `<USER_HOME>\.codearts\skills` | `<LOCAL_TOOLCHAINS>\toolchains\codearts\skills` |
| `<USER_HOME>\.codeartsdoer\skills` | `<LOCAL_TOOLCHAINS>\toolchains\codeartsdoer\skills` |
| `<USER_HOME>\.codebase-cli\0.2.48\skills` | `<LOCAL_TOOLCHAINS>\toolchains\codebase-cli\0.2.48\skills` |
| `<USER_HOME>\.codebase-cli\0.2.59\skills` | `<LOCAL_TOOLCHAINS>\toolchains\codebase-cli\0.2.59\skills` |
| `<USER_HOME>\.agents\skills` | `<LOCAL_TOOLCHAINS>\toolchains\agents\skills` |
| `<USER_HOME>\.dsh\skills` | `<LOCAL_TOOLCHAINS>\toolchains\dsh\skills` |

补充说明：

- `<USER_HOME>\.qoder` 在迁移前就是指向 `<LOCAL_TOOLCHAINS>\.qoder` 的 junction，本次没有改动；Qoder 的 37 个用户级 Skill 原本就在 D 盘。
- `<USER_HOME>\.codearts\agents\` 没有迁移，10 个 Agent `.md` 文件仍在 C 盘；本次只迁 Skill。
- `<USER_HOME>\.codeartsdoer\cache\system\skills\` 与 `cache\enterprise\skills\` 属于安装缓存，没有迁移。
- 迁移后已删除 C 盘上经核对重复的 Skill 备份；`<USER_HOME>\.qoder.backup-20261028-191211\` 是整份 Qoder 配置旧快照（非纯 Skill），保留未动。
- 若要回退：先确认 D 盘实体完整，再删除 C 端 junction（只删链接，不要删目标），把 D 目录复制回 C 即可。不要对 junction 使用 `rmdir /S` 之外的递归删除方式。

验证命令：

```bash
MSYS_NO_PATHCONV=1 cmd /c "dir /AL <USER_HOME>\.codex <USER_HOME>\.codearts <USER_HOME>\.codeartsdoer <USER_HOME>\.agents <USER_HOME>\.dsh <USER_HOME>\.codebase-cli\0.2.48 <USER_HOME>\.codebase-cli\0.2.59"
```

---

## 2. Qoder 用户级 Skill 清单（37 个）

> 说明：表格中的“用途”按各 Skill 的 `SKILL.md` 描述压缩；“调用”一列只标出与默认行为不同的情况。未标注的通常由模型按任务自动选择，也可以显式点名。

### 2.1 学术 / 论文（9 个）

| Skill | 用途 | 调用 / 备注 |
| --- | --- | --- |
| `academic-paper-writing` | 学术稿件规划、起草、修订与审计：结构、证据链、期刊风格 | **仅显式调用**（`$academic-paper-writing` / “学术论文写作”）；不要用于普通写作、翻译或润色 |
| `academic-paper-writing-skill` | 证据优先的学术研究总路由：选题、文献检索、论文阅读、综述、研究设计、统计、图表、写作、审稿回复、投稿包 | 可自动路由；本机使用次数最多的自装 Skill |
| `latex-paper-en` | 英文 LaTeX 期刊/会议论文：编译修复、版面、参考文献、章节写作、逻辑、相关工作、表格/伪代码、去 AI 味、审稿回复 | 需要已有的 `.tex` 工程 |
| `latex-thesis-zh` | 中文 LaTeX 学位论文与评阅书：编译诊断、GB/T 7714、模板、结构、公式断行、术语、文献综述、方法/工程应用章、盲审隐匿、终检、评阅回复 | 不负责 Beamer 答辩稿；答辩稿应使用 `latex-defense-zh`，本机未安装该独立 Skill |
| `nature-paper2ppt` | 从论文或研读笔记生成中文科研 PPTX，保留源图并加讲者备注 | 适合组会、文献汇报、答辩预演 |
| `nature-reader` | 生成中英对照、图表/公式对齐、来源可追溯的论文精读 | 适合全文翻译、精读、带出处提问 |
| `nature-shared` | Nature 系列 Skill 的共享参考包 | **仅供其他 Nature Skill 调用**，不要单独使用 |
| `paper-research-assistant` | 论文研读、结构化报告、查找官方代码/数据集、复现代码框架、实验设计 | 偏科研复现全流程 |
| `scholar-search-skills` | 搜索、筛选、下载 arXiv / ICLR / ICML / NeurIPS 论文，生成摘要与 BibTeX | 需要网络；下载前注意论文许可 |

**重叠选择：**

- 只是“写一段/改一段”用 `academic-paper-writing-skill` 的写作模块或 `academic-paper-writing`；不要同时加载两套。
- 已有 `.tex` 工程才用 `latex-paper-en` / `latex-thesis-zh`；纯 Markdown/Word 不要强行套 LaTeX 流程。
- `nature-shared` 只作为依赖，不单独触发。

### 2.2 开发 / 架构 / 逆向（6 个）

| Skill | 用途 | 调用 / 备注 |
| --- | --- | --- |
| `codebase-design` | 深模块设计词汇：接口、深化机会、测试缝、可测试性、AI 可导航性 | 适合先统一设计语言，再改代码 |
| `domain-modeling` | 建立和打磨领域模型；编写 `GLOSSARY.md`；记录 ADR | 适合术语混乱或需要长期维护的模块 |
| `improve-codebase-architecture` | 扫描代码库的架构深化机会，生成 HTML 报告，再逐项 grill 选中的方案 | **隐式调用关闭**；需要用户明确选择方案 |
| `tdd` | 测试驱动开发：红—绿—重构；集成测试 | 适合修 bug、加功能前先写失败测试 |
| `codex-autoresearch` | 以数值目标为约束做重复 Git 实验，保留改进、回滚失败 | **隐式调用关闭**；用于自主优化，不是一次性改动 |
| `reverse-engineer-anything` | 用 REA 逆向 native、managed、Electron/JavaScript、打包产物、固件、浏览器目标；构建 AgentEnv；基于发布产物或运行时证据解释功能、比较版本、反编译、指导重建 | 本项目读卡协议逆向已使用；普通源码仓库架构分析不要用 REA |

**本项目建议：**

- 读卡协议、APDU 顺序、MAD/GPB/BCC、厂商块结构：优先 `reverse-engineer-anything`，并配合 HANDOFF 中的真卡报告。
- 重构读卡器分发链、拆分 `CardReader` / `ReaderViewModel`：先 `codebase-design`，再 `tdd`。
- 需要形成可维护的领域术语（卡种、钱包、应用、协议、实验标记）：`domain-modeling`。

### 2.3 文档 / 办公 / 图表（8 个）

| Skill | 用途 | 调用 / 备注 |
| --- | --- | --- |
| `docx` | 创建、读取、编辑 Word `.docx` / `.dotx`，保留样式与模板 | 适合正式说明、交接文档 |
| `pdf` | 读取、提取文本/表格、合并、拆分、旋转、水印、表单、加解密、OCR 相关处理 | 扫描件与表格提取优先用它 |
| `pptx` | 创建、读取、检查、编辑 `.pptx` / `.potx`，支持模板与排版 | 与 Presentations 插件的 `pptx` 是两套入口 |
| `xlsx` | 创建/编辑 `.xlsx`、`.xlsm`、`.xltx`、CSV、TSV，支持公式和格式 | BIN 表、卡种表、测试矩阵优先用它 |
| `convert-documents-to-markdown` | Word / PowerPoint / Excel / OpenDocument / RTF / EPUB / CSV / PDF → GitHub Flavored Markdown | 交接资料统一转 Markdown 时用 |
| `diagram-design` | 品牌化架构图、流程图、时序图、状态机、ER 图、时间线、泳道、象限、雷达、极坐标、循环、嵌套、树、组织图、层叠、轴测、Venn 等 | 偏“设计好看”，不负责可编辑 Draw.io 源文件 |
| `drawio` | 离线 YAML-first 的 Draw.io 创建、编辑、复制、导入、导出；架构、网络、流程、UML、ER、组织图、Mermaid/CSV、主题、图标库 | 需要 `.drawio` / `.spec.yaml` / SVG 可编辑交付时用 |
| `drawio-academic-skills` | 出版级 Draw.io 图：学术检查、风格预设、色盲/灰度/印刷安全、Desktop 导出 | 论文、学位论文、投稿图优先用它而不是基础 `drawio` |

**重叠选择：**

- 只要求“给我一张图/示意图”：`diagram-design`。
- 要求“可编辑的 `.drawio` 文件”或后续还要改：`drawio`。
- 论文/学位论文/期刊投稿图：`drawio-academic-skills`。
- 架构可视化插件里也有一个 `drawio` Skill（`architecture-visualization:drawio`），与用户级 `drawio` 是不同副本；调用时注意命名空间。

### 2.4 视频 / 媒体（8 个）

| Skill | 用途 | 调用 / 备注 |
| --- | --- | --- |
| `ffmpeg` | 视频/音频格式转换、缩放、压缩、提取音频、生成 Remotion 素材 | 底层工具型；不负责剪辑叙事 |
| `remotion-best-practices` | Remotion 总路由：创建、React markup、地图、多媒体、渲染、升级等 | 做 Remotion 项目优先从这里进 |
| `remotion-captions` | 字幕转录、显示与动画 | 需要字幕/逐字动画时用 |
| `remotion-create` | 新建 Remotion 视频项目 | 从零建项目 |
| `remotion-render` | 导出 Remotion 视频与静帧 | 渲染/转码/透明背景等 |
| `video-edit` | 本地 ffmpeg 剪辑：裁剪、拼接、缩放、变速、叠加、提取/替换音频、压缩、格式转换、获取信息 | 简单、确定性的本地操作 |
| `video-editing` | AI 辅助视频剪辑全流程：素材、FFmpeg、Remotion、ElevenLabs、fal.ai、Descript、CapCut | 偏完整创作流程；涉及外部服务时要确认密钥与费用 |
| `video-understand` | 用 ffmpeg 抽帧 + Whisper 转录理解视频，无需 API Key | 适合看素材、提取关键帧、转写 |

**重叠选择：**

- 只裁一段、拼两段、提取音频：`video-edit` 或直接 `ffmpeg`。
- 要做宣传片、动画、片头片尾：`remotion-best-practices` + `remotion-create` / `remotion-render`。
- 要“看懂这个视频讲了什么”：`video-understand`。
- 要完整 AI 剪辑工作流：`video-editing`；涉及第三方服务时不要默认已授权付费。

### 2.5 浏览器 / 地图 / 发现（3 个）

| Skill | 用途 | 调用 / 备注 |
| --- | --- | --- |
| `agent-browser` | 浏览器自动化 CLI：打开网页、填表、点击、截图、抽取数据、测试 Web 应用、登录、自动化操作 | `hidden: true`；普通列表不显示，但仍可调用 |
| `amap-lbs-skill` | 高德地图综合服务：POI 搜索、路径规划、旅游规划、周边搜索、热力图可视化 | 需要高德服务与网络；注意配额 |
| `find-skills` | 发现并安装 Agent Skill；当用户问“有没有能做 X 的 skill”时使用 | 安装第三方 Skill 属于引入外部代码，必须先征得用户确认 |

### 2.6 思维 / 评审（3 个）

| Skill | 用途 | 调用 / 备注 |
| --- | --- | --- |
| `grill-me` | 通过持续访谈打磨计划或设计 | **隐式调用关闭** |
| `grill-with-docs` | 在访谈打磨的同时生成 ADR 与术语表 | **隐式调用关闭**；适合需要留下决策记录的方案 |
| `grilling` | 逐轮提问，压力测试计划、决策或想法 | 用户说“grill / 拷问我 / 压力测试”时触发 |

**重叠选择：**

- 只要口头打磨：`grilling` 或 `grill-me`。
- 要同时产出 ADR/术语表：`grill-with-docs`。
- 不要在一次任务里同时加载三套，否则提问会重复。

### 2.7 本机使用记录（`skill-usage.json`）

以下只统计用户级 Skill 的本地使用次数，不含内置 `sites:*`：

| Skill | 次数 |
| --- | ---: |
| `academic-paper-writing-skill` | 6 |
| `find-skills` | 5 |
| `grilling` | 3 |
| `docx` | 3 |
| `remotion-best-practices` | 3 |
| `drawio-academic-skills` | 2 |
| `scholar-search-skills` | 2 |
| `pdf` | 2 |
| `academic-paper-writing` | 1 |
| `paper-research-assistant` | 1 |
| `nature-reader` | 1 |
| `latex-paper-en` | 1 |
| `drawio` | 1 |
| `ffmpeg` | 1 |
| `remotion-render` | 1 |
| `grill-me` | 1 |
| `reverse-engineer-anything` | 1 |

使用次数只代表本机历史，不代表质量或适用性；交接时按任务选择，不要按次数机械排序。

---

## 3. Qoder Marketplace 插件（7 个已启用 + 1 个隐藏内置）

### 3.1 插件总表

| 插件 | 版本 | 安装日期 | 提供的 Skill | 用途 / 工具面 |
| --- | --- | --- | --- | --- |
| Presentations | 0.1.3 | 2026-10-22 | `pptx` | 生成/编辑 PPTX；带 Presentations MCP 工具 |
| Mobile Use | 0.7.6 | 2026-10-22 | `mobile-use`、`setup-mobile-use` | 通过 Qoder Canvas 操作/验证 Android、HarmonyOS、iOS 应用 |
| Qoder Cloud Agents | 1.3.0 | 2026-10-22 | `qoder-cloud-agents` | QCA 云 Agent、模板、会话、定时任务；带 QCA MCP 工具 |
| Architecture Visualization | 0.1.0 | 2026-10-22 | 13 个架构 Skill | 架构证据建模、C4、流程、依赖、部署、演进、风险、Draw.io/Graphviz |
| Chrome DevTools | 1.9.0 | 2026-10-22 | 7 个浏览器 Skill | 浏览器自动化、调试、性能、LCP、Cookie、可访问性、内存泄漏 |
| Cloudflare | 1.0.0 | 2026-10-22 | 11 个 Cloudflare Skill | Workers、Pages、KV/D1/R2、AI、Agents SDK、Turnstile、Wrangler 等 |
| Excel | 0.1.1 | 2026-10-31 | `excel` | XLSX/CSV 编辑；带 Office Excel MCP 工具 |
| `qoder-context` | 1.0.91.b22f2d0a | 2026-10-22 | 无 | 隐藏内置插件（`userVisible: false`），提供 Qoder 上下文能力，不计入 Marketplace 自装 |

> `settings.json` 中 `enabledPlugins` 与上表一致；`qoder-context@qoderapp-bundler` 是随应用提供的隐藏项。

### 3.2 插件自带 Skill 明细

| 插件 | Skill 列表 |
| --- | --- |
| Architecture Visualization | `architecture-communicator`、`architecture-health`、`c4model`、`dependency-impact-analyzer`、`deployment-topology-analyzer`、`drawio`、`evolution-planner`、`explore`、`flow-visualizer`、`graphviz`、`legacy-system-visualizer`、`risk-quality-reviewer`、`system-modeler` |
| Chrome DevTools | `a11y-debugging`、`chrome-devtools`、`chrome-devtools-cli`、`cookie-debugging`、`debug-optimize-lcp`、`memory-leak-debugging`、`troubleshooting` |
| Cloudflare | `agents-sdk`、`cloudflare`、`cloudflare-email-service`、`cloudflare-one`、`cloudflare-one-migrations`、`durable-objects`、`sandbox-sdk`、`turnstile-spin`、`web-perf`、`workers-best-practices`、`wrangler` |
| Mobile Use | `mobile-use`、`setup-mobile-use` |
| Presentations | `pptx` |
| Excel | `excel` |
| Qoder Cloud Agents | `qoder-cloud-agents` |

### 3.3 本项目相关插件建议

- 官网/镜像站浏览器验收：Chrome DevTools 插件；需要真实点击流程时配合 `agent-browser`。
- 架构图/交接图：Architecture Visualization 的 `system-modeler`、`flow-visualizer`、`deployment-topology-analyzer`、`risk-quality-reviewer`。
- 演示材料：Presentations 插件；表格数据用 Excel 插件。
- 云任务/定时任务：Qoder Cloud Agents 插件；不要在未确认费用与权限时批量运行。
- 手机真机/模拟器操作：Mobile Use 插件；本项目真卡验收仍以用户真机为准，模拟器不能替代 NFC 真卡。

---

## 4. Agent 清单

### 4.1 Qoder 自定义 Agent：0 个

核查结果：

- `manage_app_agent` 的 `list`（`includeArchived: true`）返回 `agents: []`、`nextCursor: null`。
- `<LOCAL_TOOLCHAINS>\.qoder` 下没有全局 `agents` 目录。
- `<PROJECT_ROOT>\.qoder` 不存在，因此没有项目级 Agent。
- Marketplace 插件只提供 Skill 与 MCP 工具，没有独立 Agent 定义目录。

**结论：Qoder 侧没有需要迁移的自定义 Agent 配置；交接时不需要复制 Agent 定义。**

### 4.2 Qoder 内置子 Agent 类型（不是用户自建）

| Agent 类型 | 能力 | 适用场景 |
| --- | --- | --- |
| `Explore` | 只读搜索 Agent；按文件名、符号、关键词查找，回答“在哪里定义/谁引用” | 广域代码检索；不要让它做代码审查或设计审计 |
| `Plan` | 软件架构规划 Agent；输出实现步骤、关键文件、取舍 | 复杂改动前的计划 |
| `general-purpose` | 通用多步 Agent；可调用 Bash、MCP、Web 等 | 开放式调研、跨文件任务 |

这些是 Qoder 运行时内置类型，不是用户创建，也不会出现在 `manage_app_agent` 列表中。主 Agent 仍应优先使用 `SearchWorkspace` 做复杂代码库发现；子 Agent 适合并行独立调研。

### 4.3 Skill 附带 Agent 描述（21 个顶层 Skill）

以下目录带 `agents/openai.yaml`（`drawio` 与 `drawio-academic-skills` 另有 `interface.yaml`）。它们描述 Skill 的显示名、简介、默认提示词和隐式调用策略，**不是可执行 Agent**：

| Skill | 描述文件 | 隐式调用策略 |
| --- | --- | --- |
| `academic-paper-writing` | `openai.yaml` | 允许 |
| `academic-paper-writing-skill` | `openai.yaml` | 允许 |
| `codebase-design` | `openai.yaml` | 未显式限制（默认允许） |
| `codex-autoresearch` | `openai.yaml` | **禁止** |
| `domain-modeling` | `openai.yaml` | 未显式限制（默认允许） |
| `drawio` | `openai.yaml` + `interface.yaml` | 允许 |
| `drawio-academic-skills` | `openai.yaml` + `interface.yaml` | 允许 |
| `grill-me` | `openai.yaml` | **禁止** |
| `grill-with-docs` | `openai.yaml` | **禁止** |
| `grilling` | `openai.yaml` | 未显式限制（默认允许） |
| `improve-codebase-architecture` | `openai.yaml` | **禁止** |
| `latex-paper-en` | `openai.yaml` | 未显式限制（默认允许） |
| `latex-thesis-zh` | `openai.yaml` | 未显式限制（默认允许） |
| `nature-paper2ppt` | `openai.yaml` | 未显式限制（默认允许） |
| `nature-reader` | `openai.yaml` | 未显式限制（默认允许） |
| `nature-shared` | `openai.yaml` | **禁止** |
| `remotion-best-practices` | `openai.yaml` | 未显式限制（默认允许） |
| `remotion-captions` | `openai.yaml` | 未显式限制（默认允许） |
| `remotion-create` | `openai.yaml` | 未显式限制（默认允许） |
| `remotion-render` | `openai.yaml` | 未显式限制（默认允许） |
| `tdd` | `openai.yaml` | 未显式限制（默认允许） |

`remotion-best-practices` 下还有 `remotion-captions`、`remotion-create`、`remotion-docs`、`remotion-interactivity`、`remotion-maps`、`remotion-markup`、`remotion-multimedia`、`remotion-render`、`remotion-saas`、`remotion-studio`、`remotion-upgrade` 等嵌套 Skill，它们各自也有 `agents/openai.yaml`；顶层已安装的同名 `remotion-*` 是可独立调用的副本。

### 4.4 插件 Agent 与团队

- Marketplace 插件没有独立 Agent 定义；只有 Skill 与 MCP 工具。
- Qoder Team / Collaboration 工具可用，但本机没有已保存的团队成员或自定义 Team Agent。
- 不要根据 Skill 内的 `openai.yaml` 推断存在可调用的独立 Agent；需要独立 Agent 时用 `manage_app_agent` 创建，并由用户在配置表单中保存。

---

## 5. CodeArts 用户级 Agent / Skill（另一套工具链，不计入 Qoder）

### 5.1 CodeArts Agent（10 个）

路径：`<USER_HOME>\.codearts\agents\`（`agents` 目录未迁移，实体仍在 C 盘）

| Agent 文件 | 名称 / 用途 |
| --- | --- |
| `595ef34588734f6bb980bcfbac88f26a.md` | 用户行为分析专家：定性 + 定量研究、可用性测试、设计决策验证 |
| `9180d9b94476c5d04d169212fdc06c7f.md` | 漏洞修复工程师：按漏洞报告修复 Java/Python/JS-TS/Go/C-C++/PHP/Ruby 等代码 |
| `architecture-diagram.md` | 架构图绘制专家：调用 `tech-graph`，输出 SVG + 离线交互 HTML，覆盖架构/数据流/时序/UML/ER/网络/时间线/思维导图 |
| `data-analyst.md` | 数据分析专家：Excel/CSV/JSON/Markdown 表格建模、统计、洞察、HTML 可视化报告 |
| `game-developer.md` | 游戏开发专家：调用 `game-maker`，生成 2D/3D 网页小游戏 |
| `poster-designer.md` | 海报生成专家：调用 `poster-generation`，输出零依赖 HTML 并导出 PNG |
| `presentation-expert.md` | 演示文稿生成专家：调用 `ppt-expert`，支持 HTML 预览与 PPTX |
| `skill-engineer.md` | 技能开发专家：Skill 需求分析、设计、创建、静态校验、独立评审、迭代 |
| `web-developer.md` | 网页开发专家：HTML/CSS/JS 与现代前端，提供可预览产物 |
| `workbench-builder.md` | 工作台搭建专家：调用 `workbench-pro`，生成个人每日工作台 |

`agents.local.json` 目前只登记了两个 UUID Agent（用户行为分析、漏洞修复）；其余 8 个是命名 Agent 文件。以目录实际文件为准，不要只读 `agents.local.json`。

### 5.2 CodeArts Skill（10 个顶层 + 1 个嵌套）

路径：`<USER_HOME>\.codearts\skills\`（junction → `<LOCAL_TOOLCHAINS>\toolchains\codearts\skills`）

| Skill | 用途 |
| --- | --- |
| `codeartsagent-doc-guide` | 检索 CodeArts Agent 官方文档，回答使用/配置问题 |
| `connector-diagnose` | MCP 连接器诊断与修复：failed/disconnected、Kernel 错误、配置检查 |
| `design-taste-frontend` | 高级 UI/UX 前端设计规则：组件架构、CSS 硬件加速、设计工程 |
| `game-maker` | 2D/3D 网页小游戏生成：游戏闭环、状态、碰撞、粒子特效 |
| `poster-generation` | 图片海报生成：设计规范、模板、内容生成 |
| `ppt-expert` | 智能 PPT 生成：多行业、多语言、模板/AI 配色 |
| `skill-authoring` | Skill 编写方法论与模板 |
| `skill-review` | Skill 静态校验与独立评审 |
| `tech-graph` | 技术图表：架构/数据流/流程/时序/UML/ER/网络/时间线；SVG/PNG/GIF/离线 HTML |
| `workbench-pro` | 单文件 HTML 个人工作台/Dashboard 模板库 |
| `tech-graph/skills/fireworks-tech-graph` | `tech-graph` 的嵌套子 Skill，不单独计入顶层 |

### 5.3 使用边界

- CodeArts 的 Agent 与 Skill 只在 CodeArts 工具链内生效；Qoder 会话不会自动加载它们。
- 不要把 CodeArts 的 `~/.codearts/...` 路径写进 Qoder 的 Skill 路径或 `settings.json`。
- 如果用户希望把 CodeArts 的某个 Agent 迁移到 Qoder，需要重新用 `manage_app_agent` 创建，而不是复制 UUID 文件。
- CodeArts 的 `agents.local.json` 只登记部分 Agent；盘点时必须同时看目录中的 `.md` 文件。

---

## 6. 其他工具链（简要，避免混淆）

> 下表路径按 C 盘入口书写。`.agents`、`.dsh`、`.codex`、`.codebase-cli` 的 `skills` 已是 junction，实体在 `<LOCAL_TOOLCHAINS>\toolchains\`；`.codeartsdoer\cache`、`.qoder-cn` 与旧备份仍是 C 盘实体。迁移映射见 1.3 节。

| 路径 | 内容 | 是否 Qoder 自装 |
| --- | --- | --- |
| `<USER_HOME>\.agents\skills\hindsight-coding-agent\` | Hindsight 编码 Agent 记忆 Skill；本机 Qoder 也能看到该 Skill 入口 | 否，属于 Hindsight 工具链 |
| `<USER_HOME>\.dsh\skills\find-skills\` | DSH 的 `find-skills` 副本 | 否 |
| `<USER_HOME>\.codex\skills\.system\` | Codex 系统 Skill：`imagegen`、`openai-docs`、`review-agent`、`skill-creator`、`skill-installer` | 否，Codex 内置 |
| `<USER_HOME>\.codeartsdoer\cache\system\skills\` | CodeArtsDoer 系统 Skill（Java UT、构建修复、PRD、Wiki 等大量条目） | 否，CodeArts 内置 |
| `<USER_HOME>\.codeartsdoer\cache\enterprise\skills\` | CodeArtsDoer 企业 Skill（HarmonyOS/ASCF/签名等） | 否，企业配置 |
| `<USER_HOME>\.codebase-cli\<版本>\skills\` | `codebase-crossrepo-pipeline`、`repo-simple-wiki`、`repo-simple-wiki-update` | 否，Codebase CLI 内置 |
| `<USER_HOME>\.qoder-cn\security-resources\security-scan\skills\` | Qoder 安全扫描 Skill | 否，Qoder 内置资源 |
| `<USER_HOME>\.qoder.backup-20261028-191211\` | 旧 Qoder 配置快照 | 否，备份 |
| `<LOCAL_TOOLCHAINS>\.qoder\skills.backup-20261028-190516\` | 旧用户级 Skill 快照 | 否，备份 |

这些目录不参与 Qoder 当前的 37 个用户级 Skill；只有在明确切换工具链时才使用。

---

## 7. 交接时的选择建议

### 7.1 按任务选 Skill

| 任务 | 首选 | 备选 / 说明 |
| --- | --- | --- |
| 读卡协议逆向、APDU 顺序、厂商块结构 | `reverse-engineer-anything` | 结合 HANDOFF 真卡报告；不要用 `agent-browser` 代替真卡 |
| 读卡器重构、模块拆分 | `codebase-design` → `tdd` | 需要长期术语统一时加 `domain-modeling` |
| 修 bug 先写测试 | `tdd` | 测试通过后再改实现 |
| 官网/镜像站 UI 验证 | Chrome DevTools 插件 | 需要脚本化点击/截图时用 `agent-browser` |
| 架构图、部署图、风险图 | Architecture Visualization 插件 | 需要可编辑 `.drawio` 时用用户级 `drawio` |
| 宣传片、片头片尾、字幕 | `remotion-best-practices` + `ffmpeg` | 简单裁剪用 `video-edit` |
| 交接文档、说明、论文 | `docx` / `pdf` / `convert-documents-to-markdown` | 正式论文用 `academic-paper-writing-skill` 或 `latex-*` |
| PPT / Excel | Presentations / Excel 插件 | 需要可编辑源文件时用 `pptx` / `xlsx` |
| 方案压力测试 | `grilling` | 需要留下 ADR 时用 `grill-with-docs` |
| 找/装新 Skill | `find-skills` | 安装第三方代码前必须让用户确认 |

### 7.2 本项目的安全边界（Skill/Agent 同样适用）

- 正式版、预览版、开发版：NFC **只读**；不写卡、不克隆、不模拟、不充值、不破解密钥、不上传卡数据。
- 实验室版是唯一例外：独立包名、用户本人卡、显式开关，允许一次性的空白块写入—校验—恢复测试；不发布、不可分发。
- 不把 lab / 解密 / 写卡能力写进公开仓库、官网、镜像、Release 或 QQ 交付。
- 不打印或提交 GitHub token、代理密码、keystore/base64 密钥。
- 真机/真卡验收由用户完成；模拟器和合成数据不能替代真卡结论。
- 新 Skill/Agent 若涉及浏览器自动化、外部 API、云任务或第三方安装，先确认权限、费用和数据边界。

### 7.3 维护建议

- 新增 Skill 前先查 `find-skills` 或直接看 `<LOCAL_TOOLCHAINS>\.qoder\skills\`，避免重复安装（例如 `drawio` 已存在两份不同来源）。
- 修改或删除用户级 Skill 前先备份整个目录；`skills.backup-20261028-190516` 只是旧快照，不要把它当当前版本。
- 其他工具链的 Skill 实体现位于 `<LOCAL_TOOLCHAINS>\toolchains\`；清理 C 盘时不要把 junction 当普通目录递归删除，也不要在 junction 内做 `git clean` 之类会穿透到 D 盘的操作。
- 自定义 Agent 统一用 `manage_app_agent` 管理；不要手写 `agents.local.json` 或复制 UUID 文件。
- 每次新增/删除 Skill、插件或 Agent 后，更新本文件的“数量”和对应表格。

---

## 8. 复核命令

```bash
# 1. 用户级 Skill 目录
ls -1 "<LOCAL_TOOLCHAINS>/.qoder/skills"

# 2. 所有 SKILL.md 与 agents 描述
find "<LOCAL_TOOLCHAINS>/.qoder/skills" -maxdepth 3 -type f \
  \( -name "SKILL.md" -o -path "*/agents/*.yaml" \) | sort

# 3. 已启用插件
cat "<LOCAL_TOOLCHAINS>/.qoder/settings.json"

# 4. 插件安装清单
cat "<USER_HOME>/.qoder/plugins/installed_plugins_v2.json"

# 5. 自定义 Agent（应返回空）
# 通过 Qoder 的 manage_app_agent，action=list，includeArchived=true

# 6. 项目级 Skill/Agent（应不存在）
ls -la "<PROJECT_ROOT>/.qoder"

# 7. C → D junction（应列出 7 个 skills 链接）
MSYS_NO_PATHCONV=1 cmd /c "dir /AL <USER_HOME>\.codex <USER_HOME>\.codearts <USER_HOME>\.codeartsdoer <USER_HOME>\.agents <USER_HOME>\.dsh <USER_HOME>\.codebase-cli\0.2.48 <USER_HOME>\.codebase-cli\0.2.59"
```

> 注意：`<USER_HOME>\.qoder` 与 `<LOCAL_TOOLCHAINS>\.qoder` 是同一份目录；在任一处分拣文件都会影响另一边。

---

## 9. 交接摘要

- **Qoder 侧：** 37 个用户级 Skill、7 个 Marketplace 插件（另 1 个隐藏内置）、0 个自定义 Agent；21 个 Skill 带 agent 描述文件，但都不是独立 Agent。
- **CodeArts 侧：** 10 个用户级 Agent、10 个用户级 Skill（另 1 个嵌套），独立工具链，不参与 Qoder。
- **存储位置：** Qoder 配置本就在 D 盘；其余 7 个工具链的 `skills` 已迁到 `<LOCAL_TOOLCHAINS>\toolchains\`，C 盘只保留 junction。迁移未改变加载路径、Skill 数量或调用方式。
- **最常用：** `academic-paper-writing-skill`、`find-skills`、`grilling`、`docx`、`remotion-best-practices`；本项目读卡逆向使用过 `reverse-engineer-anything`。
- **最容易混淆：** `drawio` 有两份、`pptx` 有两套、`grill-*` 有三套、`video-edit` / `video-editing` / `ffmpeg` 分工不同；按本文件第 7.1 节选择。
- **下一步接手：** 先读 `HANDOFF.md` 了解卡阅版本与只读边界，再读本文件选择 Skill；不要假设存在自定义 Qoder Agent，也不要直接复用 CodeArts 的 Agent 文件。

---

## 10. DSH 交接（2026-12-08）

> 本节是 2026-12-08 的增补，数量与路径以本节为准；第 0–9 节保留 2026-11-03 的原始盘点。

### 10.1 DSH 配置与指令加载

- 应用：DeepSeek Harness（DSH），Electron 桌面端，安装目录 `<DSH_INSTALL>`。
- 配置根：`<USER_HOME>\.dsh`（即 `$DSH_HOME`）。
  - `skills`：junction → `<LOCAL_SKILLS>`，共 **84 个 Skill**，每个目录都有 `SKILL.md`（2026-12-08 核对）。
  - `dsh-agents`：junction → `<LOCAL_TOOLCHAINS>\toolchains\dsh\dsh-agents`；`ledger.json` 的 `teams` / `runs` 为空，没有保存的自定义 Agent。
  - `profiles/desktop`：Cordis profile，bundles 见 `package.json`（含 `@deepseek-ai/dsh-base`、`dsh-web-app`、experimental bundles 等）。
- 指令加载：DSH 会依次加载 `$DSH_HOME/AGENTS.md` → `~/.agents/AGENTS.md` → 项目根到会话目录的 `AGENTS.md` / `CLAUDE.md`（以及 `AGENTS.local.md` / `CLAUDE.local.md` 覆盖）；项目根以 `.git` 标记。
- 本次已新增两个交接文件：
  - `<USER_HOME>\.dsh\AGENTS.md`：用户级工作准则（中文、证据优先、安全边界、D 盘临时目录等）。
  - `<PROJECT_ROOT>\AGENTS.md`：项目手册（使命、只读边界、版本矩阵、构建/发布、Skill 地图、待办）。

### 10.2 Skill 对齐

- Qoder 用户级 Skill：**42 个**（2026-11-03 盘点为 37 个，之后有新增）。
- DSH Skill：**84 个**；与 Qoder 用户级重叠 **38 个**。
- Qoder 有、DSH 没有的 4 个：
  | Skill | 是否影响卡阅 | 说明 |
  | --- | --- | --- |
  | `chrome-extensions` | 否 | Chrome 扩展开发，与本项目无关 |
  | `flash-4399-compat` | 否 | Flash Gamer 项目专用 |
  | `local-image-gen` | 否 | 依赖 Qoder 侧 `comfyui_image` MCP；DSH 未配置该 MCP |
  | `local-llm-offload` | 否 | 依赖 Qoder 侧 `local_llm` MCP；DSH 未配置该 MCP |
- 卡阅需要的 Skill 在 DSH 已齐：`reverse-engineer-anything`、`tdd`、`codebase-design`、`domain-modeling`、`agent-browser`、`remotion-best-practices`、`ffmpeg`、`video-edit`、`video-understand`、`docx`、`xlsx`、`pptx`、`pdf`、`diagram-design`、`drawio`、`grilling`、`find-skills`。
- 若要补齐 4 个缺口：先在 DSH 配好对应 MCP（ComfyUI / 本地模型），再从 `<LOCAL_TOOLCHAINS>\.qoder\skills\` 复制 Skill 目录；不要在缺 MCP 时只复制 Skill。

### 10.3 Agent 对齐

- Qoder 侧：0 个自定义 Agent；只有内置 Explore、Plan、general-purpose 三类子 Agent。
- CodeArts 的 10 个 Agent 已以 Skill 形式存在于 DSH：`user-behavior-analyst`、`vulnerability-fix-engineer`、`architecture-diagram`、`data-analyst`、`game-developer`、`poster-designer`、`presentation-expert`、`skill-engineer`、`web-developer`、`workbench-builder`。
- DSH 的 Agent 协作是**会话级开关**（root conversation → “Enable agent teamwork”），队友是 subagent，带共享任务板；`dsh-agents/ledger.json` 目前没有已保存的 team/run。
- 结论：没有需要复制的 Agent 定义文件；需要并行拆任务时，在 DSH 会话里开启 agent teamwork 即可。不要把 Qoder 的 `openai.yaml`（Skill 描述）当作独立 Agent。

### 10.4 DSH 能力缺口（哪些环节要回 Qoder）

| 环节 | Qoder 能力 | DSH 现状 | 交接办法 |
| --- | --- | --- | --- |
| Qoder 镜像站发布 | Sites MCP（`prepare_site` → `publish_site`） | 无 | DSH 准备 `dist/qsite` 并跑 `check-qsite.mjs`，发布由用户或 Qoder 会话完成 |
| Qoder 项目 / Issue / Discussion | Collaboration CLI | 无 | 回 Qoder 操作 |
| 浏览器深度调试 | Chrome DevTools MCP | 有 `agent-browser` | 截图、点击、填表用 `agent-browser` |
| 模拟器/真机操作 | Mobile Use 插件 | 无 | 用 `scripts\start-emulator.cmd` + adb，或回 Qoder |
| Office 文件 | Office MCP 插件 | 有 `docx` / `xlsx` / `pptx` Skill（本地库） | 优先用 Skill；需要 MCP 交互时回 Qoder |
| 本地生图 / 本地模型 | ComfyUI / local_llm MCP | 未配置 | 先配 MCP，再复制对应 Skill |

### 10.5 在 DSH 接手卡阅

1. 用 DSH 打开 `<PROJECT_ROOT>`，确认会话首条指令包含项目根 `AGENTS.md`。
2. 按 `AGENTS.md` 第 4 节跑四 flavor 单测（306 项 × 4），确认环境。
3. 任何修改按 `AGENTS.md` 第 5 节四渠道流程走；Qoder 镜像站留给 Qoder 会话或用户。
4. 真卡结论只由用户验证；不要把单元测试或模拟器结果说成真卡通过。
5. 每次新增/删除 Skill 或 Agent，更新本节与 `AGENTS.md` 第 6 节。
