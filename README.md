<p align="center"><img src="docs/icon.svg" width="100" alt="藍環轉發圖示"></p>
<h1 align="center">藍環轉發 · BlueRing Relay</h1>
<p align="center">把 Android 的 NFC 網址通知交給支付寶，支援 Shelter 工作設定檔。</p>
<p align="center"><a href="https://github.com/Chrisyin1019/BlueRingRelay/releases/latest">下載正式版</a> · Android 14 以上 · <a href="LICENSE">GPL-3.0-only</a></p>

## 用途

如果碰到支付寶藍環時，手機只顯示 NFC 網址通知，或者支付寶只裝在工作設定檔，這個工具可以辨識符合規則的連結，交給同一設定檔或已授權互通的工作設定檔內的支付寶。也可以在支付寶所在的設定檔開著本工具，直接讀取 NFC 標籤。

本工具為獨立開源專案，與支付寶、Shelter 和 GrapheneOS 無隸屬關係。它不會替你確認付款、領取優惠或改寫訂單。請在支付寶核對商家、訂單金額及實際抵扣後再決定是否付款。

| 藍環格式 | 轉發方式 | 驗證範圍 |
| --- | --- | --- |
| 一般收款碼 | 保留原始收款碼，開啟支付寶掃碼入口 | 0.2 在 Pixel 9 Pro 上從個人版前景跨到工作設定檔，已看到收銀台 |
| 商家收銀機（實驗） | 使用獨立的 NFC_PAY_APP 入口，保留原始 pageParams | 0.3.0 已用商家通知離線比對格式與參數，尚未驗證現場喚起、訂單或優惠 |

**限制**　僅支援已測過的兩種連結結構。Android 背景啟動限制、手機廠牌的通知格式與支付寶版本均可能影響跳轉。尚未驗證桌面背景自動開啟。系統原本的通知會保留，已開啟收銀台時請勿重複操作。

## 使用方式

從 [Releases](https://github.com/Chrisyin1019/BlueRingRelay/releases) 下載簽章 APK，開啟 NFC 並解鎖螢幕。若已安裝早期測試簽章版，公開版無法直接覆蓋。切換簽章前請留意兩個設定檔都要重新安裝本工具及授權，無須移除支付寶。

### 只用前景讀卡

在支付寶所在的設定檔安裝並開啟「藍環轉發」。看到「前景讀卡已啟動」後碰一下藍環，隨後移開手機。這種方式不需通知存取權或跨設定檔連接。

### 使用通知轉發

1. 在個人設定檔安裝本工具。如果支付寶也在個人設定檔，直接前往第 4 步。
2. 若支付寶只在 Shelter 工作設定檔，用 Shelter 將本工具複製過去。到工作分頁點選「藍環轉發」，勾選 **Allow Cross-Profile Interaction**。保持工作設定檔啟用，並解除凍結這兩個 App。
3. 開啟沒有公事包圖示的個人版「藍環轉發」，點「連接工作設定檔」並確認。若出現管理政策限制，請確認管理員允許兩份工具互通。
4. 個人版中點「管理通知存取權」，選擇「藍環轉發」並允許。工作版不用開啟通知存取。
5. 建議先停在個人版工具畫面，再碰藍環。若沒有跳轉，請檢查 NFC 網址通知是否出現，或改用前景讀卡。

## 隱私與停用

Android 通知存取權可讓應用程式讀取其他通知。程式先檢查使用者、系統套件與 NFC 網址通知頻道，再取出連結。只接受指定的網域、路徑、入口與參數格式。商家連結的格式檢查不能驗證商家身分。

本工具不申請網路權限，不保存連結，不將網址寫入 App 日誌。跨設定檔時只向本工具的工作版傳遞連結，再交給支付寶。系統及支付寶可能另有紀錄。請勿在 Issue 張貼原始通知、付款碼、商家參數或完整日誌。

要停止通知轉發，在個人版「管理通知存取權」關閉本工具即可。也可在系統「連結工作和個人應用程式」解除連接，並取消 Shelter 中的跨設定檔互動。

## 從原始碼建置

使用 Linux、Bash、JDK 17 以上、zip、Android SDK Platform 36 和 Build Tools 36.0.0。使用 ANDROID_SDK_ROOT 或 ANDROID_HOME 指定 SDK。無第三方執行期依賴。

```bash
./build.sh test     # 只跑 Java 格式測試，不使用手機
./build.sh          # 在 build/ 產生未簽章 APK
# 自行簽章時，使用只有一組私鑰且金鑰密碼與庫密碼相同的 PKCS12
BR_KEYSTORE=/path/to/release.p12 BR_PASSWORD_FILE=/path/to/password ./build.sh release
```

正式建置會驗證 APK 簽章與對齊，將安裝包及 SHA256SUMS 放入 dist/。下載後可在同一目錄執行 `sha256sum -c SHA256SUMS` 核對檔案。

## 授權

Copyright © 2026 Chrisyin1019。依 [GNU General Public License 第 3 版](LICENSE)（GPL-3.0-only）發布。
