# CustomLootX

![Release](https://img.shields.io/badge/Release-v3.10.2-orange.svg)
![Version](https://img.shields.io/badge/Minecraft-26.3%2B-brightgreen.svg)
![Platform](https://img.shields.io/badge/Platform-Paper%20%7C%20Purpur-blue.svg)

**CustomLootX** 是專為 **Minecraft 26.3 以上** 伺服器設計的進階戰利品與試煉機制管理插件。

整合 **自訂可疑方塊（可疑沙／可疑礫石）**、**自訂試煉寶庫**、**自訂試煉生怪磚** 與 **自訂箱子**，全程使用視覺化的 **設定精靈 GUI**，不用手動編輯 YML，就能打造副本、解謎、探索與戰鬥獎勵。

> **版本檢查提示**：若伺服器有安裝 [HttpHub](https://github.com/clre20/HttpHub)，本插件自動由 HttpHub 集中處理版本檢查與管理員登入通知，避免各插件自開連線與背景執行緒。

## 功能特性

### 1. 自訂可疑方塊
* **方塊種類**：支援 **可疑沙** 與 **可疑礫石**。
* **刷寶後自動重置**：每個可疑方塊可設定自己的重置時間，刷出戰利品後倒數結束自動恢復，讓玩家重複探索。
* **視覺化獎池機率**：54 格箱子介面擺放獎勵，可點擊加減或在聊天室輸入精確數值（**最小 `0.00001%`**，5 位小數），可設定「無掉落」機率，並有一鍵補齊與平均分配。

### 2. 自訂試煉寶庫
* **自訂解鎖鑰匙**：任何物品都能當鑰匙，可比對材質、顯示名稱、完整說明文字與 CustomModelData / NBT，也能用指令隨時發放專屬鑰匙。
* **三種冷卻模式**：
  * **個人冷卻**：每位玩家各自計算，適合多人副本各自領獎。
  * **全服冷卻**：一人解鎖後全服進入冷卻，適合野外首領寶箱爭奪。
  * **終生一次**：每位玩家只能開一次，適合一次性通關獎勵（記錄在玩家資料檔）。
* **展示與彈出戰利品**：
  * 每次解鎖可抽 1 ~ 64 件戰利品。
  * 保留原版試煉寶庫的內部旋轉預覽與解鎖彈出效果。

### 3. 自訂試煉生怪磚
* **戰鬥與波次**：可設定生成間隔、感應範圍、快捷欄上方即時戰況，以及「**等全滅才下一輪**」開關。
* **中途撤銷規則（3.10.1 新增）**：玩家離開、關服使試煉中途撤銷時，可選「**直接進冷卻**」（預設）或「**擊殺 N 隻以內可撤銷**」，超過 N 隻依冷卻模式進入冷卻，防止只打首領就離開反覆重開；撤銷時未載入區塊中殘留的試煉怪，會在區塊載入時自動清除。
* **波次與出怪順序看板**：
  * 每一輪可以設計不同的出怪數量。
  * 每輪末端有 `[增加格子]` 按鈕擴充隻數；看板末端有 `[新增波次]` 按鈕增加輪次。
  * 可指定生物或「隨機」，未指定的格子用紅色玻璃片標示；**還有紅色格子時無法進入下一步**，避免設定不完整。
  * 全部指定固定生物時不用設機率；有隨機格子時自動均分並可微調機率。
* **MythicMobs 整合**：支援原版生物與 MythicMobs 自訂怪物。
* **籠內模型預覽**：生怪磚內可固定顯示某種生物，或依序輪播。
* **通關獎勵與音效**：設定通關戰利品與機率，勝利音效可自訂音效、音調、音量，並在介面試聽。
* **純左鍵操作**：怪物清單有「刪除模式」，順序看板有「🗑 刪除此怪物格子」按鈕。
* **跨世界防護**：戰鬥中玩家跨世界傳送不會造成錯誤。

### 4. 戰利品數量上限與全服通告
* **全服與個人上限**：稀有物品可設定「全服每日／每月上限」與「個人每日／終生上限」（玩家紀錄存在 `/playerdata/[uuid].yml`，背景寫入並定時釋放快取）。
* **達上限自動剔除**：抽中已達上限的物品時，**自動從獎池剔除並照常抽獎**，玩家不會白抽。
* **使用物品真實名稱廣播**：全服出貨公告使用物品的顯示名稱（不是材質 ID），音效與文字都可設定。
* **查詢與重置**：管理員可用指令查詢全服或指定玩家的出貨紀錄與剩餘額度，並依「每日」「終生」或特定物品重置。

### 5. 設定精靈與草稿保護
* **視覺化操作**：手持樣板物品對空氣右鍵即可進入設定精靈，儲存前會列出所有參數讓你確認。
* **草稿自動暫存（`/clx create`）**：建立途中按 `ESC`、關閉介面或斷線時自動存成草稿，草稿物品無法放到地上；手持右鍵空氣即可接續。
* **不留草稿的編輯（`/clx edit`）**：直接讀取現有配置，離開時不留暫存檔，放棄即還原，儲存才覆寫。

### 6. 即時同步
* 儲存設定後，線上玩家手上與背包裡同一配置的樣板方塊，說明文字會自動更新。
* 世界上已放置的生怪磚與寶庫即時讀取最新設定，**修改後不用拆掉重放**。

### 7. 文字與介面
* 所有聊天訊息、介面標題、物品名稱與說明、日誌格式、物品與生物的中文名稱都在 `messages.yml`，可自行修改。從舊版升級時，`config.yml` 裡的文字會在第一次啟動時自動搬過去。
* 所有設定介面只用左鍵操作：出貨上限輸入 `0` 代表無限制；要移除掉落物時，左鍵點擊物品進入機率介面再按「移除」。
* 有新版本時，具備 `customlootx.version` 權限的玩家登入 3 秒後收到提醒；`config.yml` 的 `update-checker` 可關閉。

### 8. 資料夾分類（大量配置）
* `/data/suspicious`、`/data/vault`、`/data/spawner`、`/data/chest` 內可用子資料夾分類，最多 5 層（例如 `data/spawner/dungeon1/floor2/boss.yml`）。資料夾名稱只能用英文字母、數字、底線與減號。
* 配置名稱（檔名）在同一類型內仍是唯一識別，資料夾只負責整理：直接在後台把檔案搬進資料夾後 `/clx reload` 即可，世界上已放置的方塊與手上的物品不受影響。
* 指令在名稱前多一個資料夾欄位，例如 `/clx give spawner dungeon1 boss`；放在根目錄的配置不用填資料夾。也接受 `dungeon1/boss` 寫法，或只打名稱。
* 精靈輸入名稱時可寫 `資料夾/名稱` 放進資料夾、`/名稱` 放回根目錄；只寫名稱則維持原本位置。
* 同名檔案出現在不同資料夾時，保留較淺層的那一個並在後台警告。

### 9. 自訂箱子（3.10.0 新增）
* **容器**：箱子、陷阱箱、木桶、儲物礦車（3.10.2 新增）、銅箱（四種氧化階段與上蠟版本）、界伏盒（17 色）。箱子、陷阱箱與銅箱可選大箱子（54 格），放下時自動在旁邊補上另一半。
* **儲物礦車**：手持對鐵軌右鍵放下，礦車固定不動（推不走、動力鐵軌也拉不動），規則和方塊箱子相同。
* **分配方式**：**每人一份**（每位玩家打開看到自己的內容，互不搶）或 **全服共用**（只有一份，先拿先得）。
* **戰利品擺放**：**隨機抽獎**（依機率抽 N～M 件放在隨機格子）或 **固定擺放**（照你擺的格子放，每格各自設出現機率）。
* **補貨方式**：個人冷卻、全服冷卻、定時重置、不自動重置；任何模式都可用 `/clx chestreset` 強制補貨，也能只重置某位玩家的那一份。
* **可選保護**（每個配置各自開關）：禁止玩家破壞（爆炸、凋零也打不掉）、禁止漏斗／礦車／投擲器／銅傀儡搬運、需要鑰匙（只在產生新一輪戰利品時扣 1 個）、關閉時清空未拿走的物品、是否允許玩家放入物品。
* **鑰匙製作**（3.10.2 起和試煉寶庫相同）：任意物品當基底、自訂名稱與多行說明，製作出的鑰匙帶有該箱子的防偽戳印，同名物品、寶庫鑰匙或其他箱子的鑰匙都打不開。
* **管理員拆除**：不管開過沒，裡面的戰利品都不會噴出來，大箱子兩格一起拆，掉回一個原配置的自訂箱子，可以直接拿去放。
* 一般玩家在允許破壞時只掉普通方塊；出貨上限、全服通告、資料夾分類、草稿保護與改名後舊物品仍可用，和其他類型一致。

### 10. 運行資料儲存（3.10.0 新增）
* 冷卻、出貨紀錄、玩家資料、每人一份的箱子內容可存成 **YAML**、**SQLite**（預設）或 **MySQL**（`config.yml` 的 `storage`）。
* 配置檔永遠是 `data/` 資料夾裡的 YAML，照樣可以直接修改後 `/clx reload`。
* 第一次改用 SQLite／MySQL 時，舊的 YAML 運行資料自動匯入，原檔搬到 `data/legacy-backup/` 保留。
* 多台伺服器共用同一個 MySQL 時，玩家個人資料共用，方塊冷卻與全服上限依 `storage.server-id` 分開。

## 指令與權限

主指令為 `/clx`（別名 `/customlootx`）。

| 指令 | 說明 | 執行端 | 權限節點 | 預設 |
| :--- | :--- | :--- | :--- | :--- |
| `/clx create <suspicious\|vault\|spawner\|chest> [ominous\|normal]` | 建立新的樣板物品（手持對空氣右鍵進入精靈） | 玩家 | `customlootx.admin` | OP 2 級以上 |
| `/clx give <suspicious\|vault\|spawner\|chest> [資料夾] <名稱> [玩家] [數量]` | 給予已設定好的樣板方塊（控制台必須填玩家） | 玩家／控制台 | `customlootx.admin` | OP 2 級以上 |
| `/clx key [chest] [資料夾] <名稱> [玩家] [數量]` | 發放寶庫或自訂箱子的鑰匙 | 玩家／控制台 | `customlootx.admin` | OP 2 級以上 |
| `/clx edit <suspicious\|vault\|spawner\|chest> [資料夾] <名稱>` | 開啟現有配置的精靈修改（不留草稿） | 玩家 | `customlootx.admin` | OP 2 級以上 |
| `/clx list [suspicious\|vault\|spawner\|chest] [資料夾]` | 不帶參數顯示各類型數量與資料夾；指定類型（與資料夾）時列出該層內容 | 玩家／控制台 | `customlootx.admin` | OP 2 級以上 |
| `/clx delete <suspicious\|vault\|spawner\|chest> [資料夾] <名稱>` | 刪除配置並清除相關草稿 | 玩家／控制台 | `customlootx.admin` | OP 2 級以上 |
| `/clx checklimit [玩家\|all]` | 查詢今日與終生的出貨累計 | 玩家／控制台 | `customlootx.admin` | OP 2 級以上 |
| `/clx resetlimit <玩家\|all> [daily\|total\|all] [物品關鍵字]` | 重設出貨額度（`daily` 每日、`total` 終生、`all` 全部，可用關鍵字篩選物品） | 玩家／控制台 | `customlootx.admin` | OP 2 級以上 |
| `/clx chestreset [資料夾] <箱子名稱> [玩家]` | 強制自訂箱子補貨；指定玩家時只重置他的那一份 | 玩家／控制台 | `customlootx.admin` | OP 2 級以上 |
| `/clx reload` | 重新載入 `config.yml`、`messages.yml` 與所有配置（在背景平行讀取） | 玩家／控制台 | `customlootx.admin` | OP 2 級以上 |
| `/clx version` | 查看版本並檢查 GitHub 更新 | 玩家／控制台 | `customlootx.version` | OP |
| `/clx help` | 顯示完整的指令清單與用法 | 玩家／控制台 | `customlootx.admin` | OP 2 級以上 |

> - `customlootx.admin` 在 plugin.yml 預設不給任何人，OP 等級 2 以上的玩家不需要這個權限也能使用；一般玩家需要用權限插件給予
> - 有 `customlootx.version` 的玩家登入 3 秒後，若有新版本會收到提醒

## 設定檔

`config.yml` 主要項目：

| 項目 | 說明 |
| :--- | :--- |
| `update-checker.check-on-startup`、`update-checker.notify-on-join` | 版本檢查 |
| `storage.type` | 運行資料儲存：`yaml`／`sqlite`（預設）／`mysql`（只在啟動時套用） |
| `storage.sqlite-file`、`storage.mysql.*` | SQLite 檔案位置與 MySQL 連線 |
| `storage.server-id`、`storage.table-prefix` | 多台伺服器共用資料庫時的伺服器名稱與資料表前綴 |
| `sound.*` | 點擊、成功、錯誤、儲存、方塊重置的音效 |
| `performance.async-console-log` | 後台日誌改由背景執行緒輸出 |
| `performance.verbose-limit-logs` | 出貨上限的詳細計數日誌（除錯用） |
| `performance.player-daily-retention-days` | 個人每日出貨紀錄保留天數 |
| `performance.runtime-save-interval-seconds` | 寶庫／生怪磚／箱子／重置資料的自動存檔間隔 |
| `performance.template-load-threads` | 讀取配置檔的平行執行緒數 |
| `performance.chunk-sync-per-tick` | 區塊載入時每 tick 最多同步幾個方塊 |
| `settings.spawner.victory-sound.*` | 試煉完成音效 |
| `settings.draft.expire-days` | 草稿保留天數 |
| `broadcast.enabled`、`broadcast.sound` | 全服獲獎通告開關與音效 |

所有文字都在 `messages.yml`，缺少的項目會在啟動與 `/clx reload` 時自動補上。

## 系統環境與相依性

* **支援核心**：Paper / Purpur 26.3 或更新版本（3.10.0 起不再支援 1.21.x）
* **Java 版本**：Java 25 以上
* **相容插件**：
  * [MythicMobs](https://mythiccraft.io/)：試煉生怪磚可召喚 MythicMobs 生物，並自動取得展示用的基底模型

---

# CustomLootX

![Release](https://img.shields.io/badge/Release-v3.10.2-orange.svg)
![Version](https://img.shields.io/badge/Minecraft-26.3%2B-brightgreen.svg)
![Platform](https://img.shields.io/badge/Platform-Paper%20%7C%20Purpur-blue.svg)

**CustomLootX** is an advanced loot and trial mechanics plugin for **Minecraft 26.3+** servers.

It brings together **Custom Suspicious Blocks** (suspicious sand / gravel), **Custom Trial Vaults**, **Custom Trial Spawners** and **Custom Loot Chests**, all set up through a visual **Setup Wizard GUI**, so you can build dungeons, puzzles, exploration rewards and combat encounters without editing YAML by hand.

> **Update Checker**: When [HttpHub](https://github.com/clre20/HttpHub) is installed, update checks and admin join notices are handled centrally by HttpHub, so each plugin doesn't open its own connections and background threads.

## Features

### 1. Custom Suspicious Blocks
* **Block types**: **Suspicious Sand** and **Suspicious Gravel**.
* **Auto-reset after brushing**: each block has its own reset timer and comes back after the countdown, so players can explore it again.
* **Visual loot table**: place rewards in a 54-slot chest GUI, adjust chances by clicking or by typing exact values in chat (**down to `0.00001%`**, 5 decimal places), set an "empty drop" chance, and use one-click auto-fill and balancing.

### 2. Custom Trial Vaults
* **Custom keys**: any item can be the key, matched by material, display name, full lore and CustomModelData / NBT; keys can also be handed out by command.
* **Three cooldown modes**:
  * **Per player**: each player has their own cooldown — good for multiplayer dungeons where everyone claims their own loot.
  * **Server-wide**: one unlock puts the whole server on cooldown — good for open-world boss chests.
  * **Once per player**: each player can open it only once — good for one-time clear rewards (stored in the player data file).
* **Display and ejection**:
  * Each unlock can roll 1 ~ 64 items.
  * Keeps the vanilla trial vault spinning preview and ejection effect.

### 3. Custom Trial Spawners
* **Battle & waves**: spawn interval, detection range, a live status line above the hotbar, and a "**wait until the wave is cleared**" toggle.
* **Abandon rule (new in 3.10.1)**: when a trial is cancelled midway (players leave or the server stops), choose "**go on cooldown**" (default) or "**free cancel within N kills**"; beyond N kills the spawner follows its cooldown mode, stopping players from killing only the boss and restarting. Leftover trial mobs in unloaded chunks are removed when those chunks load.
* **Wave & sequence board**:
  * Each wave can have its own monster count.
  * An `[Add Slot]` button at the end of each wave adds monsters; an `[Add Wave]` button adds waves.
  * Pick a specific mob or "random"; unassigned slots are red glass panes, and **you can't continue while red slots remain**, so the setup is always complete.
  * All-fixed setups need no chances; random slots are balanced automatically and can be fine-tuned.
* **MythicMobs integration**: vanilla mobs and MythicMobs custom mobs.
* **Preview model in the cage**: show one fixed mob or cycle through them.
* **Victory rewards & sound**: a completion loot table with chances, and a victory sound with sound, pitch and volume you can preview in the GUI.
* **Left-click only**: the mob list has a "delete mode" and the sequence board has a "🗑 Remove this slot" button.
* **Cross-world safety**: players teleporting to another world during a battle don't cause errors.

### 4. Loot Limits & Server-Wide Broadcasts
* **Server and per-player caps**: rare items can have server-wide daily/monthly caps and per-player daily/lifetime caps (player records live in `/playerdata/[uuid].yml`, written in the background with cache cleanup).
* **Capped items are skipped**: when a roll hits an item that reached its cap, **it is removed from the pool and the roll continues**, so players never lose a roll.
* **Real item names in broadcasts**: server-wide announcements use the item's display name (not the material ID), with configurable sound and text.
* **Check & reset**: admins can check server or player records and remaining quotas, and reset them by daily, lifetime or a specific item.

### 5. Setup Wizard & Draft Protection
* **Visual setup**: right-click the air while holding a template item to open the setup wizard; every setting is listed for confirmation before saving.
* **Automatic drafts (`/clx create`)**: pressing `ESC`, closing the GUI or disconnecting saves a draft; draft items can't be placed. Right-click the air to continue.
* **Clean editing (`/clx edit`)**: loads the existing template directly, leaves no temp files, restores on cancel and only overwrites on save.

### 6. Live Sync
* After saving, matching template items in online players' hands and inventories update their lore automatically.
* Placed spawners and vaults read the latest settings live — **no need to break and replace them after changes**.

### 7. Text & GUI
* Every chat message, GUI title, item name and lore, log format, and the item and mob names are in `messages.yml` and can be edited. When upgrading from an older version, text in `config.yml` is moved there automatically on the first start.
* All setup GUIs are left-click only: enter `0` as a limit for no limit; to remove a drop, left-click it to open the chance menu and press "Remove".
* Players with `customlootx.version` get a notice 3 seconds after joining when a new version is out; turn it off under `update-checker` in `config.yml`.

### 8. Folder Organization (Large Setups)
* Templates under `/data/suspicious`, `/data/vault`, `/data/spawner` and `/data/chest` can be grouped into sub-folders, up to 5 levels deep (e.g. `data/spawner/dungeon1/floor2/boss.yml`). Folder names may use letters, digits, `_` and `-`.
* The template name (file name) stays the unique ID within its type; folders are only for organizing. Move files into folders and run `/clx reload` — placed blocks and items keep working.
* Commands take an optional folder before the name, e.g. `/clx give spawner dungeon1 boss`; templates in the root need no folder. `dungeon1/boss` or just the name also work.
* In the wizard, type `folder/name` to save into a folder, `/name` to move back to the root, or just the name to keep the current folder.
* If the same name exists in two folders, the shallower one is kept and a warning is logged.

### 9. Custom Loot Chests (new in 3.10.0)
* **Containers**: chest, trapped chest, barrel, chest minecart (new in 3.10.2), copper chests (all oxidation stages and waxed) and shulker boxes (17 colors). Chests, trapped chests and copper chests can be large (54 slots); the second half is placed automatically.
* **Chest minecarts**: right-click a rail to place; the cart is locked in place (cannot be pushed or pulled by powered rails) and follows the same rules as chest blocks.
* **Distribution**: **per player** (everyone sees their own loot) or **shared** (one copy, first come first served).
* **Loot layout**: **random** (roll N–M items by chance into random slots) or **fixed** (items in the slots you choose, each slot with its own chance).
* **Refill**: per-player cooldown, server-wide cooldown, timed reset or no automatic refill; `/clx chestreset` forces a refill for everyone or for one player.
* **Optional protections** (per template): unbreakable by players (and explosions / withers), block hoppers / minecarts / droppers / copper golems, require a key (consumed only when a new round of loot is rolled), clear leftovers on close, allow or deny putting items in.
* **Key crafting** (same flow as trial vaults since 3.10.2): any item as the base, custom name and multi-line lore; crafted keys carry an anti-forgery tag for that chest, so look-alike items, vault keys or other chests' keys will not work.
* **Admin removal**: opened or not, the loot inside never spills out; large chests are removed as a whole and drop one copy of the template item, ready to place again.
* For regular players, breakable chests drop only a plain block. Loot limits, broadcasts, folders, drafts and rename handling work like the other types.

### 10. Runtime Data Storage (new in 3.10.0)
* Cooldowns, loot records, player data and per-player chest contents can be stored in **YAML**, **SQLite** (default) or **MySQL** (`storage` in `config.yml`).
* Templates are always YAML files under `data/`; edit them and run `/clx reload` as before.
* When switching to SQLite / MySQL for the first time, existing YAML runtime data is imported and the old files are moved to `data/legacy-backup/`.
* With several servers on one MySQL database, player data is shared while block cooldowns and server-wide limits are separated by `storage.server-id`.

## Commands & Permissions

Main command: `/clx` (alias `/customlootx`).

| Command | Description | Executor | Permission Node | Default |
| :--- | :--- | :--- | :--- | :--- |
| `/clx create <suspicious\|vault\|spawner\|chest> [ominous\|normal]` | Create a new template item (right-click air while holding it to open the wizard) | Player | `customlootx.admin` | OP level 2+ |
| `/clx give <suspicious\|vault\|spawner\|chest> [folder] <name> [player] [amount]` | Give a configured template block (the console must name a player) | Player / Console | `customlootx.admin` | OP level 2+ |
| `/clx key [chest] [folder] <name> [player] [amount]` | Give the key for a vault or loot chest | Player / Console | `customlootx.admin` | OP level 2+ |
| `/clx edit <suspicious\|vault\|spawner\|chest> [folder] <name>` | Open the wizard for an existing template (no draft) | Player | `customlootx.admin` | OP level 2+ |
| `/clx list [suspicious\|vault\|spawner\|chest] [folder]` | Without arguments: counts and folders per type; with a type (and folder): what's at that level | Player / Console | `customlootx.admin` | OP level 2+ |
| `/clx delete <suspicious\|vault\|spawner\|chest> [folder] <name>` | Delete a template and its drafts | Player / Console | `customlootx.admin` | OP level 2+ |
| `/clx checklimit [player\|all]` | Show today's and lifetime claim counts | Player / Console | `customlootx.admin` | OP level 2+ |
| `/clx resetlimit <player\|all> [daily\|total\|all] [item_keyword]` | Reset quotas (`daily`, `total` lifetime or `all`, optionally filtered by item keyword) | Player / Console | `customlootx.admin` | OP level 2+ |
| `/clx chestreset [folder] <chest_name> [player]` | Force a loot chest refill; with a player, only that player's copy is reset | Player / Console | `customlootx.admin` | OP level 2+ |
| `/clx reload` | Reload `config.yml`, `messages.yml` and all templates (read in parallel in the background) | Player / Console | `customlootx.admin` | OP level 2+ |
| `/clx version` | Show the version and check GitHub for updates | Player / Console | `customlootx.version` | OP |
| `/clx help` | Show the full command list and usage | Player / Console | `customlootx.admin` | OP level 2+ |

> - `customlootx.admin` is given to nobody in plugin.yml; operators of level 2 or higher can use the commands without it, other players need it from a permission plugin
> - Players with `customlootx.version` get a notice 3 seconds after joining when a new version is out

## Configuration

Main `config.yml` options:

| Option | Description |
| :--- | :--- |
| `update-checker.check-on-startup`, `update-checker.notify-on-join` | Update checks |
| `storage.type` | Runtime data storage: `yaml` / `sqlite` (default) / `mysql` (applied on startup only) |
| `storage.sqlite-file`, `storage.mysql.*` | SQLite file and MySQL connection |
| `storage.server-id`, `storage.table-prefix` | Server name and table prefix when several servers share a database |
| `sound.*` | Sounds for click, success, error, save and block reset |
| `performance.async-console-log` | Print console logs from a background thread |
| `performance.verbose-limit-logs` | Detailed loot limit logs (for debugging) |
| `performance.player-daily-retention-days` | Days to keep per-player daily records |
| `performance.runtime-save-interval-seconds` | Auto-save interval for vault / spawner / chest / reset data |
| `performance.template-load-threads` | Threads used to read template files |
| `performance.chunk-sync-per-tick` | Max blocks synced per tick when chunks load |
| `settings.spawner.victory-sound.*` | Trial completion sound |
| `settings.draft.expire-days` | Days to keep drafts |
| `broadcast.enabled`, `broadcast.sound` | Server-wide broadcast on/off and sound |

All text is in `messages.yml`; missing keys are added on startup and `/clx reload`.

## Environment & Dependencies

* **Supported platforms**: Paper / Purpur 26.3 or newer (1.21.x is no longer supported since 3.10.0)
* **Java**: Java 25+
* **Optional**:
  * [MythicMobs](https://mythiccraft.io/): trial spawners can summon MythicMobs mobs and use their base models for the preview
